//! What gets drawn: camera, lights, materials, objects.
//!
//! Every moving thing keeps its previous-frame state next to its current one.
//! That is not bookkeeping for its own sake — it is how the rasterizer produces
//! motion vectors, and motion vectors are what every temporal pass in
//! `frameboost-core` runs on. A renderer that cannot say where each pixel was
//! last frame cannot be frame-generated at all.

use std::sync::Arc;

use crate::math::{vec3, Mat4, Vec3};
use crate::mesh::Mesh;

/// A pinhole camera.
#[derive(Clone, Copy, Debug)]
pub struct Camera {
    /// Position.
    pub eye: Vec3,
    /// Point looked at.
    pub target: Vec3,
    /// Vertical field of view, radians.
    pub fov_y: f32,
    /// Near clip distance.
    pub near: f32,
    /// Far clip distance. Also the depth written for sky pixels.
    pub far: f32,
}

impl Default for Camera {
    fn default() -> Self {
        Camera {
            eye: vec3(0.0, 2.0, 6.0),
            target: Vec3::ZERO,
            fov_y: 60f32.to_radians(),
            near: 0.1,
            far: 100.0,
        }
    }
}

impl Camera {
    /// World-to-view.
    pub fn view(&self) -> Mat4 {
        Mat4::look_at(self.eye, self.target, Vec3::UP)
    }

    /// View-to-clip for a given aspect ratio.
    pub fn projection(&self, aspect: f32) -> Mat4 {
        Mat4::perspective(self.fov_y, aspect, self.near, self.far)
    }

    /// World-space ray from the eye through a point on screen, given in
    /// normalized device coordinates (`-1..1`, `+y` up).
    pub fn ray_through(&self, ndc_x: f32, ndc_y: f32, aspect: f32) -> crate::ftx::Ray {
        let (r, u, f) = self.basis();
        let t = (self.fov_y * 0.5).tan();
        crate::ftx::Ray {
            origin: self.eye,
            dir: (f + r * (ndc_x * t * aspect) + u * (ndc_y * t)).normalize(),
        }
    }

    /// Orthonormal basis: (right, up, forward).
    pub fn basis(&self) -> (Vec3, Vec3, Vec3) {
        let f = (self.target - self.eye).normalize();
        let r = f.cross(Vec3::UP).normalize();
        (r, r.cross(f), f)
    }
}

/// How a surface responds to light.
#[derive(Clone, Copy, Debug)]
pub struct Material {
    /// Base color, linear.
    pub albedo: Vec3,
    /// Optional second color for a procedural checkerboard over the UVs,
    /// with the number of squares per UV unit.
    pub checker: Option<(Vec3, f32)>,
    /// Specular strength, `0..=1`.
    pub specular: f32,
    /// Blinn-Phong exponent.
    pub shininess: f32,
    /// Light emitted regardless of lighting.
    pub emissive: Vec3,
    /// Mirror reflectance at normal incidence, `0..=1`. Only used by FTX
    /// ray tracing ([`crate::ftx`]); without it the surface is not reflective.
    pub reflectivity: f32,
}

impl Material {
    /// A plain diffuse surface.
    pub fn diffuse(albedo: Vec3) -> Self {
        Material {
            albedo,
            checker: None,
            specular: 0.0,
            shininess: 16.0,
            emissive: Vec3::ZERO,
            reflectivity: 0.0,
        }
    }

    /// The same material, reflective under FTX.
    pub fn with_reflectivity(mut self, r: f32) -> Self {
        self.reflectivity = r.clamp(0.0, 1.0);
        self
    }

    /// A glossy surface.
    pub fn glossy(albedo: Vec3, specular: f32, shininess: f32) -> Self {
        Material {
            specular,
            shininess,
            ..Material::diffuse(albedo)
        }
    }

    /// A checkerboard.
    pub fn checker(a: Vec3, b: Vec3, squares: f32) -> Self {
        Material {
            checker: Some((b, squares)),
            ..Material::diffuse(a)
        }
    }

    /// Base color at a UV coordinate.
    pub fn base_color(&self, uv: [f32; 2]) -> Vec3 {
        match self.checker {
            Some((other, n)) => {
                let cx = (uv[0] * n).floor() as i64;
                let cy = (uv[1] * n).floor() as i64;
                if (cx + cy).rem_euclid(2) == 0 {
                    self.albedo
                } else {
                    other
                }
            }
            None => self.albedo,
        }
    }
}

/// An instance of a mesh in the world.
#[derive(Clone, Debug)]
pub struct Object {
    /// Shared geometry.
    pub mesh: Arc<Mesh>,
    /// Object-to-world this frame.
    pub transform: Mat4,
    /// Object-to-world last frame. Drives per-object motion vectors.
    pub prev_transform: Mat4,
    /// Surface.
    pub material: Material,
}

impl Object {
    /// A stationary object.
    pub fn new(mesh: Arc<Mesh>, transform: Mat4, material: Material) -> Self {
        Object {
            mesh,
            transform,
            prev_transform: transform,
            material,
        }
    }

    /// Move the object, remembering where it was.
    pub fn set_transform(&mut self, t: Mat4) {
        self.prev_transform = self.transform;
        self.transform = t;
    }
}

/// A directional light plus ambient sky.
#[derive(Clone, Copy, Debug)]
pub struct Lighting {
    /// Direction *toward* the light, unit length.
    pub sun_dir: Vec3,
    /// Sun radiance.
    pub sun_color: Vec3,
    /// Sky color overhead, also used for hemispheric ambient.
    pub sky_top: Vec3,
    /// Sky color at the horizon.
    pub sky_horizon: Vec3,
    /// Ground bounce color, for ambient from below.
    pub ground: Vec3,
    /// Exponential distance fog density; `0` disables it.
    pub fog_density: f32,
}

impl Default for Lighting {
    fn default() -> Self {
        Lighting {
            sun_dir: vec3(0.5, 0.8, 0.35).normalize(),
            sun_color: vec3(1.0, 0.95, 0.85),
            sky_top: vec3(0.20, 0.35, 0.70),
            sky_horizon: vec3(0.70, 0.80, 0.90),
            ground: vec3(0.25, 0.22, 0.20),
            fog_density: 0.02,
        }
    }
}

impl Lighting {
    /// Sky radiance seen along a world-space direction.
    pub fn sky(&self, dir: Vec3) -> Vec3 {
        let t = dir.y.clamp(0.0, 1.0).powf(0.6);
        let base = self.sky_horizon.lerp(self.sky_top, t);
        // A soft sun disc, so camera rotation has something to track.
        let sun = dir.dot(self.sun_dir).max(0.0).powf(400.0) * 4.0;
        base + self.sun_color * sun
    }
}

/// Everything the renderer draws.
#[derive(Clone, Debug, Default)]
pub struct Scene {
    /// Camera this frame.
    pub camera: Camera,
    /// Camera last frame. Drives camera motion vectors.
    pub prev_camera: Camera,
    /// Objects.
    pub objects: Vec<Object>,
    /// Lights.
    pub lighting: Lighting,
}

impl Scene {
    /// Move the camera, remembering where it was.
    pub fn set_camera(&mut self, c: Camera) {
        self.prev_camera = self.camera;
        self.camera = c;
    }

    /// Forget all motion: this frame's state becomes last frame's too.
    ///
    /// Call after a teleport or a cut if the renderer *knows* it is one. The
    /// controller has its own cut detector, so not calling this is also fine —
    /// it is how the demo exercises that detector.
    pub fn settle(&mut self) {
        self.prev_camera = self.camera;
        for o in &mut self.objects {
            o.prev_transform = o.transform;
        }
    }
}
