//! The interactive world: a free-flying camera and objects you can grab.
//!
//! Every object is a [`Body`]: a position, an orientation and a size, from
//! which its transform is rebuilt each frame. The engine's `set_transform`
//! remembers the previous one, so whatever moves an object — the animation,
//! or the user dragging it — produces correct motion vectors for FrameBoost
//! without anything special being done here.

use std::sync::Arc;

use frameboost_engine::ftx::Bvh;
use frameboost_engine::{vec3, Camera, Mat4, Material, Mesh, Object, Ray, Scene, Vec3};

/// A movable object. Scene object index is the body index plus one: object 0
/// is the floor, which is not a body.
#[derive(Clone, Debug)]
pub struct Body {
    /// Name shown in the HUD.
    pub name: &'static str,
    /// Position of the base of the object.
    pub pos: Vec3,
    /// Rotation about Y, radians.
    pub yaw: f32,
    /// Rotation about X, radians.
    pub pitch: f32,
    /// Size along each axis.
    pub size: Vec3,
    /// Spin rates while animating: (pitch, yaw) radians per second.
    pub spin: (f32, f32),
    /// Bounces while animating.
    pub bounce: bool,
    /// The object's own glow, restored when it stops being selected.
    pub emissive: Vec3,
}

/// A first-person camera.
#[derive(Clone, Copy, Debug)]
pub struct FlyCam {
    /// Eye position.
    pub pos: Vec3,
    /// Heading, radians.
    pub yaw: f32,
    /// Elevation, radians.
    pub pitch: f32,
}

impl FlyCam {
    /// Unit view direction.
    pub fn forward(&self) -> Vec3 {
        vec3(
            self.pitch.cos() * self.yaw.cos(),
            self.pitch.sin(),
            self.pitch.cos() * self.yaw.sin(),
        )
    }

    /// Unit vector to the right, kept horizontal.
    pub fn right(&self) -> Vec3 {
        self.forward().cross(Vec3::UP).normalize()
    }

    fn camera(&self) -> Camera {
        Camera {
            eye: self.pos,
            target: self.pos + self.forward(),
            ..Camera::default()
        }
    }
}

/// What a click landed on.
#[derive(Clone, Copy, Debug, PartialEq)]
pub enum Pick {
    /// A body, and the world point that was hit.
    Body(usize, Vec3),
    /// The floor.
    Floor(Vec3),
    /// Nothing but sky.
    Sky,
}

/// Scene plus the state that drives it.
pub struct World {
    /// What the engine renders.
    pub scene: Scene,
    /// Movable objects.
    pub bodies: Vec<Body>,
    /// The camera.
    pub cam: FlyCam,
    /// Whether objects spin and bounce.
    pub animate: bool,
    /// Selected body.
    pub selected: Option<usize>,
    time: f32,
    cube: Arc<Mesh>,
    spawned: u32,
}

const HIGHLIGHT: Vec3 = vec3(0.30, 0.25, 0.05);

impl World {
    /// The starting layout: three cubes, a mirror ball and a fence of posts
    /// on a reflective checkerboard.
    pub fn new() -> Self {
        let cube = Arc::new(Mesh::cube());
        let sphere = Arc::new(Mesh::sphere(16, 24));
        let floor = Object::new(
            Arc::new(Mesh::plane(60.0)),
            Mat4::IDENTITY,
            Material::checker(vec3(0.75, 0.75, 0.72), vec3(0.18, 0.20, 0.24), 30.0)
                .with_reflectivity(0.15),
        );

        let mut objects = vec![floor];
        let mut bodies = Vec::new();
        let mut add = |name, mesh: &Arc<Mesh>, material: Material, body: Body| {
            objects.push(Object::new(mesh.clone(), Mat4::IDENTITY, material));
            bodies.push(Body { name, ..body });
        };
        let base = Body {
            name: "",
            pos: Vec3::ZERO,
            yaw: 0.0,
            pitch: 0.0,
            size: vec3(1.0, 1.0, 1.0),
            spin: (0.0, 0.0),
            bounce: false,
            emissive: Vec3::ZERO,
        };
        let cubes = [
            ("CUBO ROJO", vec3(0.85, 0.20, 0.15), vec3(-2.2, 0.0, 0.8)),
            ("CUBO AZUL", vec3(0.15, 0.55, 0.85), vec3(2.2, 0.0, 0.8)),
            (
                "CUBO AMARILLO",
                vec3(0.95, 0.75, 0.15),
                vec3(0.0, 0.0, -2.0),
            ),
        ];
        for (i, (name, color, pos)) in cubes.into_iter().enumerate() {
            add(
                name,
                &cube,
                Material::glossy(color, 0.4, 32.0).with_reflectivity(0.1),
                Body {
                    pos,
                    spin: (0.5, 0.8 + 0.4 * i as f32),
                    ..base.clone()
                },
            );
        }
        add(
            "ESFERA ESPEJO",
            &sphere,
            Material::glossy(vec3(0.9, 0.9, 0.95), 0.8, 64.0).with_reflectivity(0.75),
            Body {
                pos: vec3(0.0, 0.0, 0.8),
                size: vec3(1.2, 1.2, 1.2),
                bounce: true,
                ..base.clone()
            },
        );
        for i in 0..14 {
            add(
                "POSTE",
                &cube,
                Material::diffuse(vec3(0.35, 0.25, 0.18)),
                Body {
                    pos: vec3(-6.5 + i as f32, 0.0, -4.5),
                    size: vec3(0.06, 1.8, 0.06),
                    ..base.clone()
                },
            );
        }

        let eye = vec3(0.0, 3.0, 8.0);
        let look = (vec3(0.0, 0.8, 0.0) - eye).normalize();
        let mut w = World {
            scene: Scene {
                objects,
                ..Scene::default()
            },
            bodies,
            cam: FlyCam {
                pos: eye,
                yaw: look.z.atan2(look.x),
                pitch: look.y.asin(),
            },
            animate: true,
            selected: None,
            time: 0.0,
            cube,
            spawned: 0,
        };
        w.update(0.0);
        w.scene.settle();
        w
    }

    /// Advance animation by `dt` seconds and rebuild every transform.
    pub fn update(&mut self, dt: f32) {
        if self.animate {
            self.time += dt;
            for (i, b) in self.bodies.iter_mut().enumerate() {
                if Some(i) != self.selected {
                    b.pitch += b.spin.0 * dt;
                    b.yaw += b.spin.1 * dt;
                }
            }
        }
        for (i, b) in self.bodies.iter().enumerate() {
            let hop = if b.bounce && self.animate && Some(i) != self.selected {
                (self.time * 3.0).sin().abs() * 1.5
            } else {
                0.0
            };
            // Rotate about the object's center, then lift it so `pos` is the
            // base: objects rest on the floor at pos.y == 0.
            let center = b.pos + vec3(0.0, b.size.y * 0.5 + hop, 0.0);
            let m = Mat4::translation(center)
                * Mat4::rotation_y(b.yaw)
                * Mat4::rotation_x(b.pitch)
                * Mat4::scale(b.size);
            let obj = &mut self.scene.objects[i + 1];
            obj.set_transform(m);
            obj.material.emissive = if Some(i) == self.selected {
                HIGHLIGHT
            } else {
                b.emissive
            };
        }
        self.scene.set_camera(self.cam.camera());
    }

    /// Cast a ray from the camera through a point on screen.
    pub fn pick(&self, ndc_x: f32, ndc_y: f32, aspect: f32) -> Pick {
        let ray = self.scene.camera.ray_through(ndc_x, ndc_y, aspect);
        let bvh = Bvh::build(&self.scene);
        match bvh.intersect(&ray, f32::INFINITY) {
            Some(hit) => {
                let s = bvh.surface(&hit);
                if s.object == 0 {
                    Pick::Floor(s.world)
                } else {
                    Pick::Body(s.object as usize - 1, s.world)
                }
            }
            None => Pick::Sky,
        }
    }

    /// Where a screen ray meets the horizontal plane at height `y`.
    pub fn ray_on_plane(&self, ndc_x: f32, ndc_y: f32, aspect: f32, y: f32) -> Option<Vec3> {
        let r: Ray = self.scene.camera.ray_through(ndc_x, ndc_y, aspect);
        if r.dir.y.abs() < 1e-4 {
            return None;
        }
        let t = (y - r.origin.y) / r.dir.y;
        // Cap the distance so dragging near the horizon cannot fling an
        // object kilometres away.
        (t > 0.0 && t < 60.0).then(|| r.at(t))
    }

    /// Drop a new cube a few units in front of the camera, and select it.
    pub fn spawn_cube(&mut self) {
        let f = self.cam.forward();
        let ahead = vec3(f.x, 0.0, f.z).normalize();
        let pos = vec3(self.cam.pos.x, 0.0, self.cam.pos.z) + ahead * 4.0;
        let palette = [
            vec3(0.30, 0.80, 0.35),
            vec3(0.80, 0.35, 0.80),
            vec3(0.95, 0.50, 0.15),
            vec3(0.90, 0.90, 0.90),
        ];
        let color = palette[self.spawned as usize % palette.len()];
        self.spawned += 1;
        self.scene.objects.push(Object::new(
            self.cube.clone(),
            Mat4::IDENTITY,
            Material::glossy(color, 0.4, 32.0).with_reflectivity(0.1),
        ));
        self.bodies.push(Body {
            name: "CUBO NUEVO",
            pos,
            yaw: 0.0,
            pitch: 0.0,
            size: vec3(0.8, 0.8, 0.8),
            spin: (0.0, 0.0),
            bounce: false,
            emissive: Vec3::ZERO,
        });
        self.selected = Some(self.bodies.len() - 1);
        // A new object has no previous frame: start it settled so its first
        // motion vectors are zero rather than measured from the origin.
        self.update(0.0);
        let o = self.scene.objects.last_mut().expect("just pushed");
        o.prev_transform = o.transform;
    }

    /// Remove the selected body.
    pub fn delete_selected(&mut self) {
        if let Some(i) = self.selected.take() {
            self.bodies.remove(i);
            self.scene.objects.remove(i + 1);
        }
    }
}

impl Default for World {
    fn default() -> Self {
        Self::new()
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn clicking_the_screen_center_picks_what_the_camera_looks_at() {
        let mut w = World::new();
        w.animate = false;
        // Look straight down at the red cube from above.
        w.cam = FlyCam {
            pos: vec3(-2.2, 6.0, 0.8),
            yaw: 0.0,
            pitch: -std::f32::consts::FRAC_PI_2 + 1e-3,
        };
        w.update(0.0);
        match w.pick(0.0, 0.0, 16.0 / 9.0) {
            Pick::Body(i, p) => {
                assert_eq!(w.bodies[i].name, "CUBO ROJO");
                assert!((p.y - 1.0).abs() < 1e-3, "hit the top face: {p:?}");
            }
            other => panic!("expected the red cube, got {other:?}"),
        }
        // Far to the side: floor.
        w.cam.pos = vec3(20.0, 6.0, 20.0);
        w.update(0.0);
        assert!(matches!(w.pick(0.0, 0.0, 16.0 / 9.0), Pick::Floor(_)));
    }

    #[test]
    fn moving_a_body_produces_motion_vectors() {
        let mut w = World::new();
        w.animate = false;
        w.update(0.0);
        w.update(0.0);
        let o = &w.scene.objects[1];
        assert_eq!(o.transform, o.prev_transform, "still objects must not move");
        w.bodies[0].pos.x += 1.0;
        w.update(0.0);
        let o = &w.scene.objects[1];
        assert_ne!(o.transform, o.prev_transform);
    }

    #[test]
    fn spawn_and_delete_keep_bodies_and_objects_in_step() {
        let mut w = World::new();
        let n = w.bodies.len();
        w.spawn_cube();
        assert_eq!(w.bodies.len(), n + 1);
        assert_eq!(w.scene.objects.len(), w.bodies.len() + 1);
        assert_eq!(w.selected, Some(n));
        let o = w.scene.objects.last().unwrap();
        assert_eq!(o.transform, o.prev_transform, "new cube must not streak");
        w.selected = Some(0);
        w.delete_selected();
        assert_eq!(w.bodies.len(), n);
        assert_eq!(w.scene.objects.len(), w.bodies.len() + 1);
        assert_eq!(w.bodies[0].name, "CUBO AZUL");
    }

    #[test]
    fn drag_plane_hits_below_the_horizon_only() {
        let w = World::new();
        assert!(w.ray_on_plane(0.0, -0.5, 1.7, 0.0).is_some());
        assert!(w.ray_on_plane(0.0, 0.9, 1.7, 0.0).is_none());
    }
}
