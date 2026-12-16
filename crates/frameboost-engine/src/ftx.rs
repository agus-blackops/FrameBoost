//! **FTX**: basic ray tracing for the engine.
//!
//! The design is hybrid, the way real-time ray tracing is done in games:
//! the rasterizer still decides what the camera sees (it is far cheaper at
//! that), and rays are spent only on what rasterization cannot answer — "can
//! this point see the sun?" and "what does this surface reflect?".
//!
//! Three parts, all written here:
//!
//! - [`Bvh`] — a bounding volume hierarchy over every triangle in the world,
//!   rebuilt each frame (objects move). Median split on the longest axis of
//!   the centroid bounds; leaves of up to [`LEAF_SIZE`] triangles. Turns
//!   "test every triangle" into roughly `log n` box tests per ray.
//! - Intersection — slab test for boxes, Möller–Trumbore for triangles.
//! - [`Tracer`] — **hard shadows** (one ray toward the sun per shaded point)
//!   and **mirror reflections** (recursive, up to
//!   [`FtxConfig::max_bounces`]), with Schlick's Fresnel approximation.
//!
//! # What FTX means for FrameBoost
//!
//! Reflections are the textbook case of content motion vectors do not
//! describe: a reflection slides across a surface that itself is not moving,
//! so the rasterizer reports zero motion for a pixel whose color changed.
//! Frame generation then smears it. `frameboost-core` notices through the
//! photo-consistency signal (motion residual), not through geometry — which is
//! the reason that signal exists.

use std::borrow::Cow;

use crate::math::{vec3, Vec3};
use crate::scene::Scene;

/// Most triangles kept in one BVH leaf.
pub const LEAF_SIZE: usize = 4;

/// Distance a secondary ray starts off its surface, to avoid hitting it again
/// ("shadow acne").
const RAY_EPSILON: f32 = 1e-3;

/// What FTX traces.
#[derive(Clone, Copy, Debug, PartialEq)]
pub struct FtxConfig {
    /// Trace a shadow ray toward the sun from every lit point.
    pub shadows: bool,
    /// Trace reflection rays from reflective materials.
    pub reflections: bool,
    /// Reflection depth: 1 is a mirror, 2 a mirror that sees mirrors.
    pub max_bounces: u32,
}

impl Default for FtxConfig {
    fn default() -> Self {
        FtxConfig {
            shadows: true,
            reflections: true,
            max_bounces: 2,
        }
    }
}

/// A ray. `dir` is unit length.
#[derive(Clone, Copy, Debug)]
pub struct Ray {
    /// Origin.
    pub origin: Vec3,
    /// Unit direction.
    pub dir: Vec3,
}

impl Ray {
    /// Point at distance `t`.
    pub fn at(&self, t: f32) -> Vec3 {
        self.origin + self.dir * t
    }
}

/// The nearest intersection along a ray.
#[derive(Clone, Copy, Debug, PartialEq)]
pub struct Hit {
    /// Distance along the ray.
    pub t: f32,
    /// Index into the BVH's triangle list.
    pub tri: u32,
    /// Barycentric weight of vertex 1.
    pub u: f32,
    /// Barycentric weight of vertex 2.
    pub v: f32,
}

/// A point on a surface, as shading needs it. Produced by the rasterizer for
/// primary visibility and by [`Tracer`] for secondary rays.
#[derive(Clone, Copy, Debug)]
pub struct Surface {
    /// World position.
    pub world: Vec3,
    /// Unit shading normal.
    pub normal: Vec3,
    /// Texture coordinate.
    pub uv: [f32; 2],
    /// Index into `Scene::objects`.
    pub object: u32,
}

/// A world-space triangle.
#[derive(Clone, Copy, Debug)]
struct Tri {
    p: [Vec3; 3],
    n: [Vec3; 3],
    uv: [[f32; 2]; 3],
    object: u32,
}

impl Tri {
    fn centroid(&self) -> Vec3 {
        (self.p[0] + self.p[1] + self.p[2]) * (1.0 / 3.0)
    }
}

/// An axis-aligned box.
#[derive(Clone, Copy, Debug)]
struct Aabb {
    min: Vec3,
    max: Vec3,
}

impl Aabb {
    const EMPTY: Aabb = Aabb {
        min: vec3(f32::INFINITY, f32::INFINITY, f32::INFINITY),
        max: vec3(f32::NEG_INFINITY, f32::NEG_INFINITY, f32::NEG_INFINITY),
    };

    fn grow(&mut self, p: Vec3) {
        self.min = vec3(
            self.min.x.min(p.x),
            self.min.y.min(p.y),
            self.min.z.min(p.z),
        );
        self.max = vec3(
            self.max.x.max(p.x),
            self.max.y.max(p.y),
            self.max.z.max(p.z),
        );
    }

    /// Slab test: entry distance if the ray hits the box before `t_max`.
    #[inline]
    fn hit(&self, o: Vec3, inv_d: Vec3, t_max: f32) -> Option<f32> {
        let tx1 = (self.min.x - o.x) * inv_d.x;
        let tx2 = (self.max.x - o.x) * inv_d.x;
        let ty1 = (self.min.y - o.y) * inv_d.y;
        let ty2 = (self.max.y - o.y) * inv_d.y;
        let tz1 = (self.min.z - o.z) * inv_d.z;
        let tz2 = (self.max.z - o.z) * inv_d.z;
        let t_near = tx1.min(tx2).max(ty1.min(ty2)).max(tz1.min(tz2)).max(0.0);
        let t_far = tx1.max(tx2).min(ty1.max(ty2)).min(tz1.max(tz2)).min(t_max);
        (t_near <= t_far).then_some(t_near)
    }
}

/// One BVH node. A leaf when `count > 0`: triangles `first..first + count`.
/// Otherwise an interior node whose children are `first` and `first + 1`.
#[derive(Clone, Copy, Debug)]
struct Node {
    bounds: Aabb,
    first: u32,
    count: u32,
}

/// Bounding volume hierarchy over a scene's triangles.
#[derive(Clone, Debug)]
pub struct Bvh {
    nodes: Vec<Node>,
    tris: Vec<Tri>,
}

impl Bvh {
    /// Gather every triangle of `scene` in world space and build the tree.
    pub fn build(scene: &Scene) -> Bvh {
        let mut tris = Vec::new();
        for (oi, obj) in scene.objects.iter().enumerate() {
            let m = obj.transform;
            let wp: Vec<Vec3> = obj
                .mesh
                .vertices
                .iter()
                .map(|v| m.transform_point(v.position))
                .collect();
            let wn: Vec<Vec3> = obj
                .mesh
                .vertices
                .iter()
                .map(|v| m.transform_dir(v.normal).normalize())
                .collect();
            for t in obj.mesh.indices.chunks_exact(3) {
                let i = [t[0] as usize, t[1] as usize, t[2] as usize];
                let tri = Tri {
                    p: i.map(|k| wp[k]),
                    n: i.map(|k| wn[k]),
                    uv: i.map(|k| obj.mesh.vertices[k].uv),
                    object: oi as u32,
                };
                // Degenerate triangles (sphere poles) can never be hit.
                if (tri.p[1] - tri.p[0]).cross(tri.p[2] - tri.p[0]).length() > 1e-12 {
                    tris.push(tri);
                }
            }
        }
        let mut bvh = Bvh {
            nodes: Vec::with_capacity(tris.len().max(1) * 2),
            tris,
        };
        let n = bvh.tris.len() as u32;
        bvh.nodes.push(Node {
            bounds: Aabb::EMPTY,
            first: 0,
            count: n,
        });
        if n > 0 {
            bvh.subdivide(0);
        }
        bvh
    }

    /// Triangles in the tree.
    pub fn triangle_count(&self) -> usize {
        self.tris.len()
    }

    /// Nodes in the tree.
    pub fn node_count(&self) -> usize {
        self.nodes.len()
    }

    fn subdivide(&mut self, idx: usize) {
        let (first, count) = (
            self.nodes[idx].first as usize,
            self.nodes[idx].count as usize,
        );
        let range = first..first + count;

        let mut bounds = Aabb::EMPTY;
        let mut cb = Aabb::EMPTY;
        for t in &self.tris[range.clone()] {
            for p in t.p {
                bounds.grow(p);
            }
            cb.grow(t.centroid());
        }
        self.nodes[idx].bounds = bounds;
        if count <= LEAF_SIZE {
            return;
        }

        // Split at the median centroid along the longest axis.
        let ext = cb.max - cb.min;
        let axis = if ext.x >= ext.y && ext.x >= ext.z {
            0
        } else if ext.y >= ext.z {
            1
        } else {
            2
        };
        let key = |t: &Tri| {
            let c = t.centroid();
            [c.x, c.y, c.z][axis]
        };
        let mid = count / 2;
        self.tris[range].select_nth_unstable_by(mid, |a, b| key(a).total_cmp(&key(b)));

        let left = self.nodes.len() as u32;
        self.nodes.push(Node {
            bounds: Aabb::EMPTY,
            first: first as u32,
            count: mid as u32,
        });
        self.nodes.push(Node {
            bounds: Aabb::EMPTY,
            first: (first + mid) as u32,
            count: (count - mid) as u32,
        });
        self.nodes[idx].first = left;
        self.nodes[idx].count = 0;
        self.subdivide(left as usize);
        self.subdivide(left as usize + 1);
    }

    /// Möller–Trumbore. Two-sided: secondary rays can hit back faces.
    #[inline]
    fn hit_tri(t: &Tri, r: &Ray, t_max: f32) -> Option<(f32, f32, f32)> {
        let e1 = t.p[1] - t.p[0];
        let e2 = t.p[2] - t.p[0];
        let pv = r.dir.cross(e2);
        let det = e1.dot(pv);
        if det.abs() < 1e-12 {
            return None;
        }
        let inv = 1.0 / det;
        let tv = r.origin - t.p[0];
        let u = tv.dot(pv) * inv;
        if !(0.0..=1.0).contains(&u) {
            return None;
        }
        let qv = tv.cross(e1);
        let v = r.dir.dot(qv) * inv;
        if v < 0.0 || u + v > 1.0 {
            return None;
        }
        let d = e2.dot(qv) * inv;
        (d > 0.0 && d < t_max).then_some((d, u, v))
    }

    /// Walk the tree. With `any`, stop at the first hit (shadow rays only
    /// need to know whether *something* is in the way).
    fn traverse(&self, r: &Ray, mut t_max: f32, any: bool) -> Option<Hit> {
        if self.tris.is_empty() {
            return None;
        }
        let inv_d = vec3(1.0 / r.dir.x, 1.0 / r.dir.y, 1.0 / r.dir.z);
        let mut best = None;
        let mut stack = [0u32; 64];
        let mut sp = 1;
        while sp > 0 {
            sp -= 1;
            let node = &self.nodes[stack[sp] as usize];
            if node.bounds.hit(r.origin, inv_d, t_max).is_none() {
                continue;
            }
            if node.count > 0 {
                let s = node.first as usize;
                for (i, tri) in self.tris[s..s + node.count as usize].iter().enumerate() {
                    if let Some((t, u, v)) = Self::hit_tri(tri, r, t_max) {
                        t_max = t;
                        best = Some(Hit {
                            t,
                            tri: (s + i) as u32,
                            u,
                            v,
                        });
                        if any {
                            return best;
                        }
                    }
                }
            } else {
                // Visit the nearer child first so `t_max` shrinks sooner.
                let (a, b) = (node.first, node.first + 1);
                let da = self.nodes[a as usize].bounds.hit(r.origin, inv_d, t_max);
                let db = self.nodes[b as usize].bounds.hit(r.origin, inv_d, t_max);
                let (near, far) = match (da, db) {
                    (Some(x), Some(y)) if y < x => (b, Some(a)),
                    (Some(_), Some(_)) => (a, Some(b)),
                    (Some(_), None) => (a, None),
                    (None, Some(_)) => (b, None),
                    (None, None) => continue,
                };
                if let Some(f) = far {
                    stack[sp] = f;
                    sp += 1;
                }
                stack[sp] = near;
                sp += 1;
            }
        }
        best
    }

    /// Nearest hit closer than `t_max`.
    pub fn intersect(&self, r: &Ray, t_max: f32) -> Option<Hit> {
        self.traverse(r, t_max, false)
    }

    /// Whether anything lies along the ray closer than `t_max`.
    pub fn occluded(&self, r: &Ray, t_max: f32) -> bool {
        self.traverse(r, t_max, true).is_some()
    }

    /// Reference: test every triangle. For checking the tree, not for use.
    pub fn intersect_brute_force(&self, r: &Ray, t_max: f32) -> Option<Hit> {
        let mut best: Option<Hit> = None;
        let mut t_max = t_max;
        for (i, tri) in self.tris.iter().enumerate() {
            if let Some((t, u, v)) = Self::hit_tri(tri, r, t_max) {
                t_max = t;
                best = Some(Hit {
                    t,
                    tri: i as u32,
                    u,
                    v,
                });
            }
        }
        best
    }

    /// Reconstruct the surface at a hit.
    pub fn surface(&self, hit: &Hit) -> Surface {
        let t = &self.tris[hit.tri as usize];
        let w = [1.0 - hit.u - hit.v, hit.u, hit.v];
        Surface {
            world: t.p[0] * w[0] + t.p[1] * w[1] + t.p[2] * w[2],
            normal: (t.n[0] * w[0] + t.n[1] * w[1] + t.n[2] * w[2]).normalize(),
            uv: [
                t.uv[0][0] * w[0] + t.uv[1][0] * w[1] + t.uv[2][0] * w[2],
                t.uv[0][1] * w[0] + t.uv[1][1] * w[1] + t.uv[2][1] * w[2],
            ],
            object: t.object,
        }
    }
}

/// Shades surfaces, tracing rays when FTX is on.
pub struct Tracer<'a> {
    scene: &'a Scene,
    bvh: Option<Cow<'a, Bvh>>,
    cfg: FtxConfig,
    rays: u64,
}

impl<'a> Tracer<'a> {
    /// Whether `cfg` traces any rays at all, and so needs a [`Bvh`].
    pub fn needs_bvh(cfg: Option<FtxConfig>) -> bool {
        cfg.is_some_and(|c| c.shadows || (c.reflections && c.max_bounces > 0))
    }

    /// A tracer for `scene` that builds its own BVH. With `cfg` of `None`,
    /// nothing is traced and shading is plain rasterizer lighting.
    pub fn new(scene: &'a Scene, cfg: Option<FtxConfig>) -> Self {
        let bvh = Self::needs_bvh(cfg).then(|| Cow::Owned(Bvh::build(scene)));
        Self::from_parts(scene, bvh, cfg)
    }

    /// A tracer sharing an already-built BVH. This is how several threads
    /// shade one frame: one tree, one tracer each.
    pub fn with_bvh(scene: &'a Scene, bvh: Option<&'a Bvh>, cfg: Option<FtxConfig>) -> Self {
        let bvh = Self::needs_bvh(cfg)
            .then_some(bvh)
            .flatten()
            .map(Cow::Borrowed);
        Self::from_parts(scene, bvh, cfg)
    }

    fn from_parts(scene: &'a Scene, bvh: Option<Cow<'a, Bvh>>, cfg: Option<FtxConfig>) -> Self {
        Tracer {
            scene,
            bvh,
            cfg: cfg.unwrap_or(FtxConfig {
                shadows: false,
                reflections: false,
                max_bounces: 0,
            }),
            rays: 0,
        }
    }

    /// Rays traced so far.
    pub fn rays(&self) -> u64 {
        self.rays
    }

    /// Radiance arriving along `ray`: the shaded surface it hits, or sky.
    pub fn trace(&mut self, ray: &Ray, bounce: u32) -> Vec3 {
        let hit = match &self.bvh {
            Some(b) => {
                self.rays += 1;
                b.intersect(ray, f32::INFINITY)
            }
            None => None,
        };
        match hit {
            Some(h) => {
                let s = self.bvh.as_ref().expect("hit implies bvh").surface(&h);
                self.shade(&s, ray.origin, h.t, bounce)
            }
            None => self.scene.lighting.sky(ray.dir),
        }
    }

    /// Blinn–Phong with hemispheric ambient, fog, and — with FTX — a shadow
    /// ray and a reflection ray.
    ///
    /// `from` is where the surface is seen from, `dist` the distance used
    /// for fog, `bounce` how many reflections deep this point already is.
    pub fn shade(&mut self, s: &Surface, from: Vec3, dist: f32, bounce: u32) -> Vec3 {
        let l = &self.scene.lighting;
        let m = self.scene.objects[s.object as usize].material;
        let view = (from - s.world).normalize();
        // Secondary rays can arrive from behind a surface; light the side seen.
        let normal = if s.normal.dot(view) < 0.0 {
            -s.normal
        } else {
            s.normal
        };

        let base = m.base_color(s.uv);
        let mut ndl = normal.dot(l.sun_dir).max(0.0);
        if ndl > 0.0 && self.cfg.shadows {
            if let Some(b) = &self.bvh {
                self.rays += 1;
                let shadow = Ray {
                    origin: s.world + normal * RAY_EPSILON,
                    dir: l.sun_dir,
                };
                if b.occluded(&shadow, f32::INFINITY) {
                    ndl = 0.0;
                }
            }
        }
        let ambient = l.ground.lerp(l.sky_top, normal.y * 0.5 + 0.5) * 0.45;
        let spec = if ndl > 0.0 && m.specular > 0.0 {
            let h = (l.sun_dir + view).normalize();
            normal.dot(h).max(0.0).powf(m.shininess) * m.specular
        } else {
            0.0
        };
        let mut lit = base.mul_elem(ambient + l.sun_color * ndl) + l.sun_color * spec + m.emissive;

        if self.cfg.reflections && m.reflectivity > 0.0 && bounce < self.cfg.max_bounces {
            let cos = normal.dot(view).clamp(0.0, 1.0);
            // Schlick: surfaces reflect more at grazing angles.
            let f0 = m.reflectivity;
            let fresnel = f0 + (1.0 - f0) * (1.0 - cos).powi(5) * f0;
            let dir = (normal * (2.0 * normal.dot(view)) - view).normalize();
            let r = Ray {
                origin: s.world + normal * RAY_EPSILON,
                dir,
            };
            let reflected = self.trace(&r, bounce + 1);
            lit = lit.lerp(reflected, fresnel.clamp(0.0, 1.0));
        }

        if l.fog_density > 0.0 {
            let f = (-l.fog_density * dist).exp();
            l.sky_horizon.lerp(lit, f)
        } else {
            lit
        }
    }
}

#[cfg(test)]
mod tests {
    use std::sync::Arc;

    use super::*;
    use crate::demo::DemoWorld;
    use crate::math::Mat4;
    use crate::mesh::Mesh;
    use crate::scene::{Material, Object};

    /// Tiny deterministic generator, so the test needs no dependencies.
    fn lcg(s: &mut u32) -> f32 {
        *s = s.wrapping_mul(1_664_525).wrapping_add(1_013_904_223);
        (*s >> 8) as f32 / (1u32 << 24) as f32
    }

    #[test]
    fn bvh_agrees_with_brute_force() {
        let world = DemoWorld::new();
        let bvh = Bvh::build(&world.scene);
        assert!(bvh.triangle_count() > 500);
        let mut seed = 7;
        let mut hits = 0;
        for _ in 0..2000 {
            let o = vec3(
                lcg(&mut seed) * 16.0 - 8.0,
                lcg(&mut seed) * 4.0,
                lcg(&mut seed) * 16.0 - 8.0,
            );
            let d = vec3(
                lcg(&mut seed) - 0.5,
                lcg(&mut seed) - 0.5,
                lcg(&mut seed) - 0.5,
            )
            .normalize();
            let r = Ray { origin: o, dir: d };
            let a = bvh.intersect(&r, f32::INFINITY);
            let b = bvh.intersect_brute_force(&r, f32::INFINITY);
            match (a, b) {
                (Some(a), Some(b)) => {
                    assert!((a.t - b.t).abs() < 1e-4, "{a:?} vs {b:?}");
                    hits += 1;
                }
                (None, None) => {}
                _ => panic!("tree and brute force disagree: {a:?} vs {b:?}"),
            }
            assert_eq!(bvh.occluded(&r, f32::INFINITY), b.is_some());
        }
        assert!(hits > 500, "test rays mostly missed: {hits}");
    }

    #[test]
    fn hit_reconstructs_the_surface() {
        let mut scene = Scene::default();
        scene.objects.push(Object::new(
            Arc::new(Mesh::plane(4.0)),
            Mat4::IDENTITY,
            Material::diffuse(vec3(1.0, 1.0, 1.0)),
        ));
        let bvh = Bvh::build(&scene);
        let r = Ray {
            origin: vec3(0.5, 2.0, 0.25),
            dir: vec3(0.0, -1.0, 0.0),
        };
        let h = bvh
            .intersect(&r, f32::INFINITY)
            .expect("straight down hits the floor");
        assert!((h.t - 2.0).abs() < 1e-5);
        let s = bvh.surface(&h);
        assert!((s.world - vec3(0.5, 0.0, 0.25)).length() < 1e-5);
        assert!((s.normal - Vec3::UP).length() < 1e-5);
    }

    fn floor_and_block(reflectivity: f32) -> Scene {
        let mut scene = Scene::default();
        scene.lighting.fog_density = 0.0;
        scene.lighting.sun_dir = Vec3::UP;
        let mut floor = Material::diffuse(vec3(0.5, 0.5, 0.5));
        floor.reflectivity = reflectivity;
        scene.objects.push(Object::new(
            Arc::new(Mesh::plane(20.0)),
            Mat4::IDENTITY,
            floor,
        ));
        scene.objects.push(Object::new(
            Arc::new(Mesh::cube()),
            Mat4::translation(vec3(0.0, 1.5, 0.0)),
            Material::diffuse(vec3(1.0, 0.0, 0.0)),
        ));
        scene
    }

    fn floor_point(x: f32) -> Surface {
        Surface {
            world: vec3(x, 0.0, 0.0),
            normal: Vec3::UP,
            uv: [0.5, 0.5],
            object: 0,
        }
    }

    #[test]
    fn shadow_rays_darken_occluded_points_only() {
        let scene = floor_and_block(0.0);
        let eye = vec3(0.0, 5.0, 5.0);
        let mut off = Tracer::new(&scene, None);
        let mut on = Tracer::new(&scene, Some(FtxConfig::default()));
        let under = floor_point(0.0);
        let open = floor_point(4.0);
        let lum = |c: Vec3| c.x + c.y + c.z;
        assert!(lum(on.shade(&under, eye, 5.0, 0)) < 0.6 * lum(off.shade(&under, eye, 5.0, 0)));
        let (a, b) = (on.shade(&open, eye, 5.0, 0), off.shade(&open, eye, 5.0, 0));
        assert!(
            (a - b).length() < 1e-5,
            "unshadowed point changed: {a:?} vs {b:?}"
        );
        assert!(on.rays() > 0);
        assert_eq!(off.rays(), 0);
    }

    #[test]
    fn mirror_floor_reflects_the_red_block() {
        let scene = floor_and_block(0.9);
        let mut on = Tracer::new(&scene, Some(FtxConfig::default()));
        // Seen from straight above, the floor under the block mirrors its
        // red underside... which is in shadow, but still red-dominant.
        let c = on.shade(&floor_point(0.0), vec3(0.0, 0.9, 0.0), 0.9, 0);
        assert!(c.x > 2.0 * c.y && c.x > 2.0 * c.z, "{c:?}");
        // With reflections off, nothing red reaches the floor: it keeps the
        // bluish tint of sky ambient.
        let mut off = Tracer::new(
            &scene,
            Some(FtxConfig {
                reflections: false,
                ..FtxConfig::default()
            }),
        );
        let g = off.shade(&floor_point(0.0), vec3(0.0, 0.9, 0.0), 0.9, 0);
        assert!(g.x < g.z, "{g:?}");
    }

    #[test]
    fn reflection_depth_is_bounded() {
        // Two parallel mirrors facing each other: without the bounce limit
        // this would recurse forever.
        let mut scene = floor_and_block(1.0);
        let mut top = Material::diffuse(vec3(0.5, 0.5, 0.5));
        top.reflectivity = 1.0;
        scene.objects[1] = Object::new(
            Arc::new(Mesh::plane(20.0)),
            Mat4::translation(vec3(0.0, 1.0, 0.0)) * Mat4::rotation_x(std::f32::consts::PI),
            top,
        );
        let mut t = Tracer::new(
            &scene,
            Some(FtxConfig {
                max_bounces: 3,
                ..FtxConfig::default()
            }),
        );
        let c = t.shade(&floor_point(0.0), vec3(0.0, 0.5, 0.0), 0.5, 0);
        assert!(c.x.is_finite());
        // 3 reflection rays, plus at most one shadow ray per shaded point.
        assert!(t.rays() <= 3 + 4, "{}", t.rays());
    }
}
