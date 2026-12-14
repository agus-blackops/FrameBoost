//! Triangle meshes and a few procedural primitives.
//!
//! Winding is counter-clockwise when viewed from outside. The rasterizer culls
//! back faces, so a primitive with inverted winding disappears rather than
//! rendering inside-out — which is a much easier bug to spot.

use crate::math::{vec3, Vec3};

/// One vertex.
#[derive(Clone, Copy, Debug, PartialEq)]
pub struct Vertex {
    /// Object-space position.
    pub position: Vec3,
    /// Object-space unit normal.
    pub normal: Vec3,
    /// Surface parameterization, used by procedural materials.
    pub uv: [f32; 2],
}

/// An indexed triangle list.
#[derive(Clone, Debug, Default)]
pub struct Mesh {
    /// Vertices.
    pub vertices: Vec<Vertex>,
    /// Three indices per triangle.
    pub indices: Vec<u32>,
}

impl Mesh {
    /// Number of triangles.
    pub fn triangle_count(&self) -> usize {
        self.indices.len() / 3
    }

    fn push_quad(&mut self, corners: [Vec3; 4], normal: Vec3) {
        let base = self.vertices.len() as u32;
        let uvs = [[0.0, 0.0], [1.0, 0.0], [1.0, 1.0], [0.0, 1.0]];
        for (p, uv) in corners.iter().zip(uvs) {
            self.vertices.push(Vertex {
                position: *p,
                normal,
                uv,
            });
        }
        self.indices
            .extend_from_slice(&[base, base + 1, base + 2, base, base + 2, base + 3]);
    }

    /// Axis-aligned cube of side 1 centered on the origin, flat-shaded.
    pub fn cube() -> Mesh {
        let mut m = Mesh::default();
        let h = 0.5;
        // For each face: normal, and two in-plane axes (u, v) with u x v = n,
        // so corners walked -u-v, +u-v, +u+v, -u+v are counter-clockwise.
        let faces = [
            (
                vec3(1.0, 0.0, 0.0),
                vec3(0.0, 0.0, -1.0),
                vec3(0.0, 1.0, 0.0),
            ),
            (
                vec3(-1.0, 0.0, 0.0),
                vec3(0.0, 0.0, 1.0),
                vec3(0.0, 1.0, 0.0),
            ),
            (
                vec3(0.0, 1.0, 0.0),
                vec3(1.0, 0.0, 0.0),
                vec3(0.0, 0.0, -1.0),
            ),
            (
                vec3(0.0, -1.0, 0.0),
                vec3(1.0, 0.0, 0.0),
                vec3(0.0, 0.0, 1.0),
            ),
            (
                vec3(0.0, 0.0, 1.0),
                vec3(1.0, 0.0, 0.0),
                vec3(0.0, 1.0, 0.0),
            ),
            (
                vec3(0.0, 0.0, -1.0),
                vec3(-1.0, 0.0, 0.0),
                vec3(0.0, 1.0, 0.0),
            ),
        ];
        for (n, u, v) in faces {
            let c = n * h;
            m.push_quad(
                [
                    c - u * h - v * h,
                    c + u * h - v * h,
                    c + u * h + v * h,
                    c - u * h + v * h,
                ],
                n,
            );
        }
        m
    }

    /// Flat square in the XZ plane, facing +Y, of side `size`.
    pub fn plane(size: f32) -> Mesh {
        let mut m = Mesh::default();
        let h = size * 0.5;
        m.push_quad(
            [
                vec3(-h, 0.0, h),
                vec3(h, 0.0, h),
                vec3(h, 0.0, -h),
                vec3(-h, 0.0, -h),
            ],
            Vec3::UP,
        );
        m
    }

    /// UV sphere of radius 0.5, smooth-shaded.
    pub fn sphere(rings: u32, segments: u32) -> Mesh {
        let rings = rings.max(2);
        let segments = segments.max(3);
        let mut m = Mesh::default();
        for r in 0..=rings {
            let v = r as f32 / rings as f32;
            let theta = v * std::f32::consts::PI;
            // sin(PI) is ~-8.7e-8 in f32, not 0. Snap the poles so the
            // degenerate triangles there are exactly degenerate.
            let sin_theta = if r == 0 || r == rings {
                0.0
            } else {
                theta.sin()
            };
            for s in 0..=segments {
                let u = s as f32 / segments as f32;
                let phi = u * std::f32::consts::TAU;
                let n = vec3(sin_theta * phi.cos(), theta.cos(), -sin_theta * phi.sin());
                m.vertices.push(Vertex {
                    position: n * 0.5,
                    normal: n,
                    uv: [u, v],
                });
            }
        }
        let stride = segments + 1;
        for r in 0..rings {
            for s in 0..segments {
                let a = r * stride + s;
                let b = a + stride;
                // a is above b; walking a, b, b+1 is CCW from outside. At
                // the poles one of the two triangles is degenerate, which
                // the rasterizer drops for free.
                m.indices.extend_from_slice(&[a, b, b + 1, a, b + 1, a + 1]);
            }
        }
        m
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    /// Every triangle's geometric normal must agree with its vertex normals,
    /// or back-face culling throws away the outside of the mesh.
    fn assert_outward(m: &Mesh) {
        for t in m.indices.chunks(3) {
            let [a, b, c] = [t[0], t[1], t[2]].map(|i| m.vertices[i as usize]);
            let g = (b.position - a.position).cross(c.position - a.position);
            if g.length() < 1e-9 {
                continue; // degenerate pole triangle
            }
            assert!(
                g.dot(a.normal + b.normal + c.normal) > 0.0,
                "inward triangle {t:?}"
            );
        }
    }

    #[test]
    fn cube_is_closed_and_outward() {
        let c = Mesh::cube();
        assert_eq!(c.triangle_count(), 12);
        assert_outward(&c);
    }

    #[test]
    fn sphere_and_plane_are_outward() {
        assert_outward(&Mesh::sphere(8, 12));
        assert_outward(&Mesh::plane(4.0));
    }
}
