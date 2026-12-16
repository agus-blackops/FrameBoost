//! A small animated world to drive the engine with.
//!
//! Chosen to give the controller something to react to, not just something to
//! look at: a slow orbit (easy), spinning and bouncing objects (per-object
//! motion vectors), a row of thin posts (depth complexity), a fast whip pan,
//! and a hard cut the renderer does *not* announce.

use std::sync::Arc;

use crate::math::{vec3, Mat4};
use crate::mesh::Mesh;
use crate::scene::{Camera, Material, Object, Scene};

/// Seconds of simulated time per rendered frame.
pub const DT: f32 = 1.0 / 60.0;

/// The demo world.
pub struct DemoWorld {
    /// The scene the engine renders.
    pub scene: Scene,
    t: f32,
    frame: u32,
    /// Frame at which the camera jumps to another shot.
    pub cut_frame: u32,
    /// Frames `whip.0..whip.1` turn the camera fast.
    pub whip: (u32, u32),
}

const SPINNERS: usize = 3;
const SPHERE: usize = SPINNERS + 1; // index of the sphere in `objects`

impl DemoWorld {
    /// Build the world.
    pub fn new() -> Self {
        let cube = Arc::new(Mesh::cube());
        let sphere = Arc::new(Mesh::sphere(16, 24));
        let floor = Arc::new(Mesh::plane(60.0));

        let mut objects = vec![Object::new(
            floor,
            Mat4::IDENTITY,
            Material::checker(vec3(0.75, 0.75, 0.72), vec3(0.18, 0.20, 0.24), 30.0)
                .with_reflectivity(0.15),
        )];
        let colors = [
            vec3(0.85, 0.20, 0.15),
            vec3(0.15, 0.55, 0.85),
            vec3(0.95, 0.75, 0.15),
        ];
        for c in colors {
            objects.push(Object::new(
                cube.clone(),
                Mat4::IDENTITY,
                Material::glossy(c, 0.4, 32.0).with_reflectivity(0.1),
            ));
        }
        objects.push(Object::new(
            sphere,
            Mat4::IDENTITY,
            // Under FTX this is a mirror ball.
            Material::glossy(vec3(0.9, 0.9, 0.95), 0.8, 64.0).with_reflectivity(0.75),
        ));
        // A fence of thin posts: hard for any upscaler.
        for i in 0..14 {
            let x = -6.5 + i as f32;
            objects.push(Object::new(
                cube.clone(),
                Mat4::translation(vec3(x, 0.9, -4.5)) * Mat4::scale(vec3(0.06, 1.8, 0.06)),
                Material::diffuse(vec3(0.35, 0.25, 0.18)),
            ));
        }

        let mut w = DemoWorld {
            scene: Scene {
                objects,
                ..Scene::default()
            },
            t: 0.0,
            frame: 0,
            cut_frame: 240,
            whip: (150, 170),
        };
        w.animate();
        w.scene.settle();
        w
    }

    /// Simulated seconds elapsed.
    pub fn time(&self) -> f32 {
        self.t
    }

    /// Advance one rendered frame.
    pub fn step(&mut self) {
        self.frame += 1;
        self.t += DT;
        self.animate();
    }

    fn animate(&mut self) {
        let t = self.t;
        for i in 0..SPINNERS {
            let a = i as f32 * std::f32::consts::TAU / SPINNERS as f32 + t * 0.4;
            let pos = vec3(a.cos() * 2.2, 0.5, a.sin() * 2.2);
            let m = Mat4::translation(pos)
                * Mat4::rotation_y(t * (1.0 + i as f32 * 0.5))
                * Mat4::rotation_x(t * 0.7);
            self.scene.objects[1 + i].set_transform(m);
        }
        let bounce = (t * 3.0).sin().abs() * 1.5;
        self.scene.objects[SPHERE].set_transform(
            Mat4::translation(vec3(0.0, 0.6 + bounce, 0.0)) * Mat4::scale(vec3(1.2, 1.2, 1.2)),
        );

        let cam = if self.frame >= self.cut_frame {
            // Second shot: low, close, looking across the fence.
            let a = (t - self.cut_frame as f32 * DT) * 0.15;
            Camera {
                eye: vec3(-3.0 + a, 0.8, -8.0),
                target: vec3(0.0, 0.8, 0.0),
                ..Camera::default()
            }
        } else {
            // Orbit, with a whip pan in the middle.
            let (w0, w1) = self.whip;
            let mut a = t * 0.25;
            if self.frame >= w0 {
                let k = ((self.frame.min(w1) - w0) as f32) / (w1 - w0) as f32;
                a += k * std::f32::consts::PI * 0.8;
            }
            Camera {
                eye: vec3(a.cos() * 8.0, 3.0, a.sin() * 8.0),
                target: vec3(0.0, 0.8, 0.0),
                ..Camera::default()
            }
        };
        self.scene.set_camera(cam);
    }
}

impl Default for DemoWorld {
    fn default() -> Self {
        Self::new()
    }
}
