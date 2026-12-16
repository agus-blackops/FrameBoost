//! The rasterizer: triangles in, a `frameboost-core` G-buffer out.
//!
//! Pipeline, per triangle:
//!
//! 1. **Vertex stage.** Object → world → clip, twice: once with this frame's
//!    matrices and once with last frame's. The second position is carried as
//!    an ordinary attribute and becomes the motion vector.
//! 2. **Clip** against the near plane (Sutherland–Hodgman on `z >= -w`).
//!    Only the near plane is clipped: it is the one where perspective divide
//!    breaks. Everything else is handled by the screen-space bounding box.
//! 3. **Snap** to 24.8 fixed point and **cull back faces**.
//! 4. **Scan** the bounding box with integer edge functions and the
//!    **top-left fill rule**, so two triangles that share an edge cover every
//!    pixel along it exactly once. Integers make that exact; with floats a
//!    shared edge evaluates to slightly different values from either side and
//!    leaks the odd pixel — a crack in a mesh, or a pixel drawn twice.
//! 5. **Perspective-correct interpolation** of every attribute (`attr / w`,
//!    then divide by interpolated `1 / w`). Affine interpolation is what made
//!    early-console textures swim.
//! 6. **Depth test** on linear view depth, then write depth, motion and the
//!    *surface* (position, normal, UV, object) — not a color.
//! 7. **Shade**, once per pixel, after every triangle is in. This is a
//!    deferred renderer: a fragment that a nearer one later covers is never
//!    lit. That matters little for plain lighting and a great deal for FTX,
//!    where shading a pixel means tracing rays ([`crate::ftx`]).

use frameboost_core::{DepthBuffer, GBuffer, ImageBuffer, MotionBuffer};

use crate::ftx::{Bvh, FtxConfig, Surface, Tracer};
use crate::math::{vec3, Mat4, Vec3, Vec4};
use crate::scene::Scene;

/// Sub-pixel precision: 8 bits, so positions snap to 1/256 pixel.
const SUBPIXEL_BITS: u32 = 8;
const SUBPIXEL: i64 = 1 << SUBPIXEL_BITS;
const HALF_PIXEL: i64 = SUBPIXEL / 2;

/// What one frame cost the rasterizer.
#[derive(Clone, Copy, Debug, Default, PartialEq, Eq)]
pub struct RenderStats {
    /// Triangles submitted.
    pub triangles_submitted: u32,
    /// Triangles that reached the scan stage after clipping and culling.
    pub triangles_rasterized: u32,
    /// Fragments that passed the depth test when they were drawn.
    pub fragments_shaded: u64,
    /// Pixels lit in the deferred pass (sky excluded).
    pub pixels_lit: u64,
    /// Rays traced by FTX; zero with FTX off.
    pub rays: u64,
}

/// A vertex after the vertex stage, in clip space.
#[derive(Clone, Copy, Debug)]
struct ClipVertex {
    clip: Vec4,
    prev_clip: Vec4,
    world: Vec3,
    normal: Vec3,
    uv: [f32; 2],
}

impl ClipVertex {
    fn lerp(&self, o: &ClipVertex, t: f32) -> ClipVertex {
        ClipVertex {
            clip: self.clip.lerp(o.clip, t),
            prev_clip: self.prev_clip.lerp(o.prev_clip, t),
            world: self.world.lerp(o.world, t),
            normal: self.normal.lerp(o.normal, t),
            uv: [
                self.uv[0] + (o.uv[0] - self.uv[0]) * t,
                self.uv[1] + (o.uv[1] - self.uv[1]) * t,
            ],
        }
    }
}

/// A vertex after perspective divide and snapping.
#[derive(Clone, Copy, Debug)]
struct ScreenVertex {
    /// Fixed-point screen position.
    x: i64,
    y: i64,
    inv_w: f32,
    v: ClipVertex,
}

/// Render-target planes.
struct Targets {
    width: u32,
    height: u32,
    color: ImageBuffer,
    depth: DepthBuffer,
    motion: MotionBuffer,
    /// What each pixel sees; `None` is sky.
    surface: Vec<Option<Surface>>,
}

/// Render `scene` into a fresh G-buffer of `width` x `height`.
///
/// Color is linear RGB, depth is linear view depth (sky at the far plane),
/// and motion follows `frameboost-core`'s convention: for each pixel, the
/// offset in pixels to where that surface was in the previous frame.
///
/// # Panics
/// If either dimension is zero.
pub fn render(scene: &Scene, width: u32, height: u32) -> (GBuffer, RenderStats) {
    render_with(scene, width, height, None)
}

/// [`render`], with FTX ray tracing when `ftx` is given.
///
/// Motion vectors and depth are identical either way: rays change what a
/// pixel looks like, never which surface it shows.
///
/// # Panics
/// If either dimension is zero.
pub fn render_with(
    scene: &Scene,
    width: u32,
    height: u32,
    ftx: Option<FtxConfig>,
) -> (GBuffer, RenderStats) {
    assert!(width > 0 && height > 0, "render target must be non-empty");
    let aspect = width as f32 / height as f32;
    let cam = &scene.camera;
    let prev = &scene.prev_camera;
    let view_proj = cam.projection(aspect) * cam.view();
    let prev_view_proj = prev.projection(aspect) * prev.view();

    let mut t = Targets {
        width,
        height,
        surface: vec![None; (width as usize) * (height as usize)],
        color: ImageBuffer::zeroed(width, height),
        depth: DepthBuffer::new(width, height, cam.far),
        motion: MotionBuffer::zeroed(width, height),
    };
    draw_sky(scene, &prev_view_proj, &mut t);

    let mut stats = RenderStats::default();

    for (oi, obj) in scene.objects.iter().enumerate() {
        let model = obj.transform;
        let prev_mvp = prev_view_proj * obj.prev_transform;
        let verts: Vec<ClipVertex> = obj
            .mesh
            .vertices
            .iter()
            .map(|v| {
                let world = model.transform_point(v.position);
                ClipVertex {
                    clip: view_proj.transform(Vec4::point(world)),
                    prev_clip: prev_mvp.transform(Vec4::point(v.position)),
                    world,
                    normal: model.transform_dir(v.normal).normalize(),
                    uv: v.uv,
                }
            })
            .collect();

        for tri in obj.mesh.indices.chunks_exact(3) {
            stats.triangles_submitted += 1;
            let tri = [tri[0], tri[1], tri[2]].map(|i| verts[i as usize]);
            if outside_frustum(&tri) {
                continue;
            }
            let poly = clip_near(&tri);
            for i in 1..poly.len().saturating_sub(1) {
                let drawn = raster_triangle([&poly[0], &poly[i], &poly[i + 1]], oi as u32, &mut t);
                if let Some(n) = drawn {
                    stats.triangles_rasterized += 1;
                    stats.fragments_shaded += n;
                }
            }
        }
    }

    // Deferred lighting: one shade per visible pixel, split into bands of
    // rows across every core. Pixels are independent, so the only shared
    // state is read-only: the surface buffer, depth, and one BVH.
    let bvh = Tracer::needs_bvh(ftx).then(|| Bvh::build(scene));
    let threads = std::thread::available_parallelism()
        .map_or(1, |n| n.get())
        .min(height as usize)
        .max(1);
    let rows_per = (height as usize).div_ceil(threads);
    let (surface, depth) = (&t.surface, &t.depth);
    let w = width as usize;
    let eye = cam.eye;
    let totals: Vec<(u64, u64)> = std::thread::scope(|sc| {
        let handles: Vec<_> = t
            .color
            .as_mut_slice()
            .chunks_mut(rows_per * w)
            .enumerate()
            .map(|(band, color)| {
                let bvh = bvh.as_ref();
                sc.spawn(move || {
                    let mut tracer = Tracer::with_bvh(scene, bvh, ftx);
                    let mut lit = 0u64;
                    for (i, px) in color.iter_mut().enumerate() {
                        let idx = band * rows_per * w + i;
                        if let Some(s) = &surface[idx] {
                            let (x, y) = ((idx % w) as u32, (idx / w) as u32);
                            let c = tracer.shade(s, eye, depth.at(x, y), 0);
                            *px = [c.x, c.y, c.z, 1.0];
                            lit += 1;
                        }
                    }
                    (lit, tracer.rays())
                })
            })
            .collect();
        handles
            .into_iter()
            .map(|h| h.join().expect("shading thread panicked"))
            .collect()
    });
    for (lit, rays) in totals {
        stats.pixels_lit += lit;
        stats.rays += rays;
    }

    (GBuffer::new(t.color, t.depth, t.motion), stats)
}

/// Fill every pixel with sky, and give the sky honest motion vectors.
///
/// The sky is at infinity, so it moves only with camera *rotation*. That is
/// exactly what transforming a direction (`w = 0`) by last frame's
/// view-projection gives: translation drops out.
fn draw_sky(scene: &Scene, prev_view_proj: &Mat4, t: &mut Targets) {
    let (w, h) = (t.color.width(), t.color.height());
    let cam = &scene.camera;
    let (right, up, fwd) = cam.basis();
    let tan_half = (cam.fov_y * 0.5).tan();
    let aspect = w as f32 / h as f32;
    for y in 0..h {
        let ndc_y = 1.0 - 2.0 * (y as f32 + 0.5) / h as f32;
        for x in 0..w {
            let ndc_x = 2.0 * (x as f32 + 0.5) / w as f32 - 1.0;
            let dir =
                (fwd + right * (ndc_x * tan_half * aspect) + up * (ndc_y * tan_half)).normalize();
            let c = scene.lighting.sky(dir);
            t.color.set(x, y, [c.x, c.y, c.z, 1.0]);
            let p = prev_view_proj.transform(Vec4::dir(dir));
            if p.w > 1e-6 {
                let (px, py) = ndc_to_screen(p.x / p.w, p.y / p.w, w, h);
                t.motion
                    .set(x, y, [px - (x as f32 + 0.5), py - (y as f32 + 0.5)]);
            }
        }
    }
}

#[inline]
fn ndc_to_screen(x: f32, y: f32, w: u32, h: u32) -> (f32, f32) {
    ((x * 0.5 + 0.5) * w as f32, (0.5 - y * 0.5) * h as f32)
}

/// Trivially reject a triangle entirely outside one frustum plane.
fn outside_frustum(t: &[ClipVertex; 3]) -> bool {
    let all = |f: &dyn Fn(&Vec4) -> bool| t.iter().all(|v| f(&v.clip));
    all(&|c| c.x > c.w)
        || all(&|c| c.x < -c.w)
        || all(&|c| c.y > c.w)
        || all(&|c| c.y < -c.w)
        || all(&|c| c.z > c.w)
        || all(&|c| c.z < -c.w)
}

/// Clip a triangle against the near plane `z >= -w`. Returns 0, 3 or 4
/// vertices, in order.
fn clip_near(t: &[ClipVertex; 3]) -> Vec<ClipVertex> {
    let d = |v: &ClipVertex| v.clip.z + v.clip.w;
    let mut out = Vec::with_capacity(4);
    for i in 0..3 {
        let a = &t[i];
        let b = &t[(i + 1) % 3];
        let (da, db) = (d(a), d(b));
        if da >= 0.0 {
            out.push(*a);
        }
        if (da >= 0.0) != (db >= 0.0) {
            out.push(a.lerp(b, da / (da - db)));
        }
    }
    out
}

/// Twice the signed area of `(a, b, p)`, exact in fixed point.
#[inline]
fn edge(ax: i64, ay: i64, bx: i64, by: i64, px: i64, py: i64) -> i64 {
    (bx - ax) * (py - ay) - (by - ay) * (px - ax)
}

/// Top-left rule, for the winding the scan loop normalizes to. Pixels exactly
/// on a top or left edge belong to the triangle; on any other edge they belong
/// to the neighbour.
#[inline]
fn fill_bias(ax: i64, ay: i64, bx: i64, by: i64) -> i64 {
    let (ex, ey) = (bx - ax, by - ay);
    if ey < 0 || (ey == 0 && ex > 0) {
        0
    } else {
        -1
    }
}

/// Smallest pixel index whose center is at or right of fixed-point `v`.
#[inline]
fn first_pixel(v: i64) -> i64 {
    -((HALF_PIXEL - v).div_euclid(SUBPIXEL))
}

/// Largest pixel index whose center is at or left of fixed-point `v`.
#[inline]
fn last_pixel(v: i64) -> i64 {
    (v - HALF_PIXEL).div_euclid(SUBPIXEL)
}

fn to_screen(v: &ClipVertex, w: u32, h: u32) -> ScreenVertex {
    let inv_w = 1.0 / v.clip.w;
    let (sx, sy) = ndc_to_screen(v.clip.x * inv_w, v.clip.y * inv_w, w, h);
    ScreenVertex {
        x: (sx as f64 * SUBPIXEL as f64).round() as i64,
        y: (sy as f64 * SUBPIXEL as f64).round() as i64,
        inv_w,
        v: *v,
    }
}

/// Scan-convert one clipped triangle. Returns the number of fragments shaded,
/// or `None` if it was culled.
fn raster_triangle(tri: [&ClipVertex; 3], object: u32, t: &mut Targets) -> Option<u64> {
    let (width, height) = (t.width, t.height);
    let mut s = tri.map(|v| to_screen(v, width, height));

    // Counter-clockwise in NDC (y up) is clockwise on screen (y down), which
    // makes the edge-function area *negative*. Positive area is a back face.
    let area = edge(s[0].x, s[0].y, s[1].x, s[1].y, s[2].x, s[2].y);
    if area >= 0 {
        return None;
    }
    s.swap(1, 2);
    let area = -area;
    let inv_area = 1.0 / area as f32;

    let minx = s.iter().map(|v| v.x).min()?;
    let maxx = s.iter().map(|v| v.x).max()?;
    let miny = s.iter().map(|v| v.y).min()?;
    let maxy = s.iter().map(|v| v.y).max()?;
    let x0 = first_pixel(minx).max(0);
    let x1 = last_pixel(maxx).min(width as i64 - 1);
    let y0 = first_pixel(miny).max(0);
    let y1 = last_pixel(maxy).min(height as i64 - 1);
    if x0 > x1 || y0 > y1 {
        return Some(0);
    }

    let [a, b, c] = s;
    let bias0 = fill_bias(b.x, b.y, c.x, c.y);
    let bias1 = fill_bias(c.x, c.y, a.x, a.y);
    let bias2 = fill_bias(a.x, a.y, b.x, b.y);

    let mut shaded = 0u64;
    for py in y0..=y1 {
        let cy = py * SUBPIXEL + HALF_PIXEL;
        for px in x0..=x1 {
            let cx = px * SUBPIXEL + HALF_PIXEL;
            let w0 = edge(b.x, b.y, c.x, c.y, cx, cy);
            let w1 = edge(c.x, c.y, a.x, a.y, cx, cy);
            let w2 = edge(a.x, a.y, b.x, b.y, cx, cy);
            if (w0 + bias0) < 0 || (w1 + bias1) < 0 || (w2 + bias2) < 0 {
                continue;
            }

            // Screen-space barycentrics, then perspective-correct weights.
            let q0 = w0 as f32 * inv_area * a.inv_w;
            let q1 = w1 as f32 * inv_area * b.inv_w;
            let q2 = w2 as f32 * inv_area * c.inv_w;
            let sum = q0 + q1 + q2;
            if sum <= 0.0 {
                continue;
            }
            let depth = 1.0 / sum;
            let (ux, uy) = (px as u32, py as u32);
            if depth >= t.depth.at(ux, uy) {
                continue;
            }
            let (b0, b1, b2) = (q0 * depth, q1 * depth, q2 * depth);
            let mix3 = |f: fn(&ClipVertex) -> Vec3| f(&a.v) * b0 + f(&b.v) * b1 + f(&c.v) * b2;

            let world = mix3(|v| v.world);
            let normal = mix3(|v| v.normal).normalize();
            let uv = [
                a.v.uv[0] * b0 + b.v.uv[0] * b1 + c.v.uv[0] * b2,
                a.v.uv[1] * b0 + b.v.uv[1] * b1 + c.v.uv[1] * b2,
            ];

            let pc = Vec4::new(
                a.v.prev_clip.x * b0 + b.v.prev_clip.x * b1 + c.v.prev_clip.x * b2,
                a.v.prev_clip.y * b0 + b.v.prev_clip.y * b1 + c.v.prev_clip.y * b2,
                0.0,
                a.v.prev_clip.w * b0 + b.v.prev_clip.w * b1 + c.v.prev_clip.w * b2,
            );
            let mv = if pc.w > 1e-6 {
                let (qx, qy) = ndc_to_screen(pc.x / pc.w, pc.y / pc.w, width, height);
                [qx - (px as f32 + 0.5), qy - (py as f32 + 0.5)]
            } else {
                // Behind last frame's camera: no meaningful history. A large
                // vector sends reprojection off-screen, which is the honest
                // answer — this pixel is a disocclusion.
                [width as f32 * 4.0, 0.0]
            };

            t.surface[(uy * width + ux) as usize] = Some(Surface {
                world,
                normal,
                uv,
                object,
            });
            t.depth.set(ux, uy, depth);
            t.motion.set(ux, uy, mv);
            shaded += 1;
        }
    }
    Some(shaded)
}

/// Mean color of a buffer; handy for tests and for spotting a black frame.
pub fn mean_color(img: &ImageBuffer) -> Vec3 {
    let n = img.len() as f32;
    let s = img
        .as_slice()
        .iter()
        .fold(Vec3::ZERO, |acc, c| acc + vec3(c[0], c[1], c[2]));
    s * (1.0 / n)
}

#[cfg(test)]
mod tests {
    use std::sync::Arc;

    use super::*;
    use crate::mesh::Mesh;
    use crate::scene::{Camera, Material, Object};

    fn flat_scene() -> Scene {
        let mut s = Scene::default();
        s.lighting.fog_density = 0.0;
        s.camera = Camera {
            eye: vec3(0.0, 0.0, 3.0),
            target: Vec3::ZERO,
            ..Camera::default()
        };
        s.prev_camera = s.camera;
        s
    }

    fn quad_facing_camera() -> Object {
        // A plane rotated to face +Z, filling much of the view.
        Object::new(
            Arc::new(Mesh::plane(2.0)),
            Mat4::rotation_x(std::f32::consts::FRAC_PI_2),
            Material::diffuse(vec3(1.0, 0.0, 0.0)),
        )
    }

    #[test]
    fn shared_edges_are_watertight() {
        // Two triangles sharing a diagonal. The top-left rule must cover every
        // pixel inside the quad exactly once: count fragments, compare to the
        // pixels whose depth changed.
        let mut s = flat_scene();
        s.objects.push(quad_facing_camera());
        let (g, stats) = render(&s, 64, 48);
        let covered = g
            .depth
            .as_slice()
            .iter()
            .filter(|d| **d < s.camera.far)
            .count();
        assert!(covered > 300, "quad barely drew: {covered}");
        assert_eq!(
            stats.fragments_shaded as usize, covered,
            "a pixel was drawn twice"
        );
        assert_eq!(stats.triangles_rasterized, 2);
        // And no holes: every row of the covered region is a single run.
        for y in 0..48 {
            let row: Vec<bool> = (0..64).map(|x| g.depth.at(x, y) < s.camera.far).collect();
            let runs = row.windows(2).filter(|w| w[0] != w[1]).count();
            assert!(runs <= 2, "row {y} has a crack: {row:?}");
        }
    }

    #[test]
    fn back_faces_are_culled() {
        let mut s = flat_scene();
        let mut q = quad_facing_camera();
        q.transform = Mat4::rotation_x(-std::f32::consts::FRAC_PI_2);
        q.prev_transform = q.transform;
        s.objects.push(q);
        let (_, stats) = render(&s, 32, 32);
        assert_eq!(stats.triangles_rasterized, 0);
    }

    #[test]
    fn depth_is_linear_view_distance() {
        let mut s = flat_scene();
        s.objects.push(quad_facing_camera());
        let (g, _) = render(&s, 33, 33);
        // Center pixel looks straight at the quad, 3 units away.
        assert!(
            (g.depth.at(16, 16) - 3.0).abs() < 1e-3,
            "{}",
            g.depth.at(16, 16)
        );
    }

    #[test]
    fn nearer_surface_wins() {
        let mut s = flat_scene();
        let mut near = quad_facing_camera();
        near.transform = Mat4::translation(vec3(0.0, 0.0, 1.0)) * near.transform;
        near.prev_transform = near.transform;
        near.material = Material::diffuse(vec3(0.0, 1.0, 0.0));
        // Draw the far one second: the depth test, not draw order, decides.
        s.objects.push(near);
        s.objects.push(quad_facing_camera());
        let (g, _) = render(&s, 33, 33);
        let c = g.color.at(16, 16);
        assert!(c[1] > c[0], "far quad overwrote near quad: {c:?}");
        assert!((g.depth.at(16, 16) - 2.0).abs() < 1e-3);
    }

    #[test]
    fn motion_vectors_track_object_motion() {
        // Object moved +0.2 world units in x since last frame; at depth 3 with
        // a 60 degree FOV that is a known number of pixels.
        let mut s = flat_scene();
        let mut q = quad_facing_camera();
        q.set_transform(Mat4::translation(vec3(0.2, 0.0, 0.0)) * q.transform);
        s.objects.push(q);
        let (w, h) = (96u32, 96u32);
        let (g, _) = render(&s, w, h);
        let px_per_unit = h as f32 / (2.0 * 3.0 * (30f32.to_radians()).tan());
        let mv = g.motion.at(w / 2, h / 2);
        assert!((mv[0] + 0.2 * px_per_unit).abs() < 0.05, "{mv:?}");
        assert!(mv[1].abs() < 0.05, "{mv:?}");
    }

    #[test]
    fn static_scene_has_zero_motion() {
        let mut s = flat_scene();
        s.objects.push(quad_facing_camera());
        let (g, _) = render(&s, 40, 30);
        assert!(g
            .motion
            .as_slice()
            .iter()
            .all(|m| m[0].abs() < 1e-3 && m[1].abs() < 1e-3));
    }

    #[test]
    fn camera_rotation_moves_the_sky() {
        let mut s = flat_scene();
        s.prev_camera = s.camera;
        s.camera.target = vec3(0.3, 0.0, 0.0);
        let (g, _) = render(&s, 64, 48);
        let mv = g.motion.at(32, 24);
        // Turning right: the sky now at the center was right of center in the
        // previous frame, so its motion vector points right.
        assert!(mv[0] > 1.0, "{mv:?}");
    }

    #[test]
    fn geometry_behind_the_camera_is_clipped_not_mirrored() {
        // A floor running from in front of the camera to far behind it.
        let mut s = flat_scene();
        s.camera.eye = vec3(0.0, 1.0, 0.0);
        s.camera.target = vec3(0.0, 0.5, -1.0);
        s.prev_camera = s.camera;
        s.objects.push(Object::new(
            Arc::new(Mesh::plane(40.0)),
            Mat4::IDENTITY,
            Material::diffuse(vec3(0.5, 0.5, 0.5)),
        ));
        let (g, _) = render(&s, 64, 48);
        // Bottom rows see floor, top rows see sky. A missing near clip would
        // smear an inverted floor across the top.
        assert!(g.depth.at(32, 47) < s.camera.far);
        assert_eq!(g.depth.at(32, 0), s.camera.far);
        assert!(g.depth.as_slice().iter().all(|d| d.is_finite() && *d > 0.0));
    }

    #[test]
    fn ftx_changes_color_but_never_depth_or_motion() {
        // FrameBoost reconstructs from depth and motion. If ray tracing moved
        // either, every temporal pass would be working from the wrong
        // geometry.
        let mut world = crate::demo::DemoWorld::new();
        world.step();
        let (plain, a) = render(&world.scene, 64, 36);
        let (traced, b) = render_with(&world.scene, 64, 36, Some(FtxConfig::default()));
        assert_eq!(plain.depth, traced.depth);
        assert_eq!(plain.motion, traced.motion);
        assert_ne!(plain.color, traced.color);
        assert_eq!(a.rays, 0);
        assert!(b.rays >= b.pixels_lit, "fewer rays than lit pixels");
    }
}
