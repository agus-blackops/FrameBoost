//! Just enough linear algebra for a rasterizer.
//!
//! Conventions, fixed once so nothing downstream has to guess:
//!
//! - **Right-handed**, camera looks down `-Z`, `+Y` is up.
//! - Matrices are **column-major** and act on **column vectors**: `m * v`.
//!   `a * b` applies `b` first.
//! - Clip space after [`Mat4::perspective`] has `w = -z_view`, i.e. `w` is the
//!   linear view depth. The rasterizer relies on that: it writes `w` straight
//!   into the depth buffer, which is what `frameboost-core` wants (linear
//!   view-space depth, not `1/w`).

use std::ops::{Add, Mul, Neg, Sub};

/// A 3-component vector.
#[derive(Clone, Copy, Debug, Default, PartialEq)]
pub struct Vec3 {
    /// X.
    pub x: f32,
    /// Y.
    pub y: f32,
    /// Z.
    pub z: f32,
}

/// Shorthand constructor.
#[inline]
pub const fn vec3(x: f32, y: f32, z: f32) -> Vec3 {
    Vec3 { x, y, z }
}

impl Vec3 {
    /// All zeros.
    pub const ZERO: Vec3 = vec3(0.0, 0.0, 0.0);
    /// World up.
    pub const UP: Vec3 = vec3(0.0, 1.0, 0.0);

    /// Dot product.
    #[inline]
    pub fn dot(self, o: Vec3) -> f32 {
        self.x * o.x + self.y * o.y + self.z * o.z
    }

    /// Cross product.
    #[inline]
    pub fn cross(self, o: Vec3) -> Vec3 {
        vec3(
            self.y * o.z - self.z * o.y,
            self.z * o.x - self.x * o.z,
            self.x * o.y - self.y * o.x,
        )
    }

    /// Euclidean length.
    #[inline]
    pub fn length(self) -> f32 {
        self.dot(self).sqrt()
    }

    /// Unit vector in the same direction; zero stays zero.
    #[inline]
    pub fn normalize(self) -> Vec3 {
        let l = self.length();
        if l > 0.0 {
            self * (1.0 / l)
        } else {
            self
        }
    }

    /// Component-wise product.
    #[inline]
    pub fn mul_elem(self, o: Vec3) -> Vec3 {
        vec3(self.x * o.x, self.y * o.y, self.z * o.z)
    }

    /// Linear interpolation.
    #[inline]
    pub fn lerp(self, o: Vec3, t: f32) -> Vec3 {
        self + (o - self) * t
    }
}

impl Add for Vec3 {
    type Output = Vec3;
    #[inline]
    fn add(self, o: Vec3) -> Vec3 {
        vec3(self.x + o.x, self.y + o.y, self.z + o.z)
    }
}

impl Sub for Vec3 {
    type Output = Vec3;
    #[inline]
    fn sub(self, o: Vec3) -> Vec3 {
        vec3(self.x - o.x, self.y - o.y, self.z - o.z)
    }
}

impl Mul<f32> for Vec3 {
    type Output = Vec3;
    #[inline]
    fn mul(self, k: f32) -> Vec3 {
        vec3(self.x * k, self.y * k, self.z * k)
    }
}

impl Neg for Vec3 {
    type Output = Vec3;
    #[inline]
    fn neg(self) -> Vec3 {
        vec3(-self.x, -self.y, -self.z)
    }
}

/// A homogeneous 4-component vector.
#[derive(Clone, Copy, Debug, Default, PartialEq)]
pub struct Vec4 {
    /// X.
    pub x: f32,
    /// Y.
    pub y: f32,
    /// Z.
    pub z: f32,
    /// W.
    pub w: f32,
}

impl Vec4 {
    /// Construct.
    #[inline]
    pub const fn new(x: f32, y: f32, z: f32, w: f32) -> Self {
        Vec4 { x, y, z, w }
    }

    /// A point (`w = 1`).
    #[inline]
    pub const fn point(p: Vec3) -> Self {
        Vec4::new(p.x, p.y, p.z, 1.0)
    }

    /// A direction (`w = 0`).
    #[inline]
    pub const fn dir(d: Vec3) -> Self {
        Vec4::new(d.x, d.y, d.z, 0.0)
    }

    /// Drop `w`.
    #[inline]
    pub fn xyz(self) -> Vec3 {
        vec3(self.x, self.y, self.z)
    }

    /// Linear interpolation, used by the clipper.
    #[inline]
    pub fn lerp(self, o: Vec4, t: f32) -> Vec4 {
        Vec4::new(
            self.x + (o.x - self.x) * t,
            self.y + (o.y - self.y) * t,
            self.z + (o.z - self.z) * t,
            self.w + (o.w - self.w) * t,
        )
    }
}

/// A 4x4 matrix, column-major.
#[derive(Clone, Copy, Debug, PartialEq)]
pub struct Mat4 {
    /// `cols[c][r]`.
    pub cols: [[f32; 4]; 4],
}

impl Default for Mat4 {
    fn default() -> Self {
        Mat4::IDENTITY
    }
}

impl Mat4 {
    /// The identity.
    pub const IDENTITY: Mat4 = Mat4 {
        cols: [
            [1.0, 0.0, 0.0, 0.0],
            [0.0, 1.0, 0.0, 0.0],
            [0.0, 0.0, 1.0, 0.0],
            [0.0, 0.0, 0.0, 1.0],
        ],
    };

    /// Translation.
    pub fn translation(t: Vec3) -> Mat4 {
        let mut m = Mat4::IDENTITY;
        m.cols[3] = [t.x, t.y, t.z, 1.0];
        m
    }

    /// Non-uniform scale.
    pub fn scale(s: Vec3) -> Mat4 {
        let mut m = Mat4::IDENTITY;
        m.cols[0][0] = s.x;
        m.cols[1][1] = s.y;
        m.cols[2][2] = s.z;
        m
    }

    /// Rotation about +Y, radians, counter-clockwise looking down -Y.
    pub fn rotation_y(a: f32) -> Mat4 {
        let (s, c) = a.sin_cos();
        let mut m = Mat4::IDENTITY;
        m.cols[0] = [c, 0.0, -s, 0.0];
        m.cols[2] = [s, 0.0, c, 0.0];
        m
    }

    /// Rotation about +X, radians.
    pub fn rotation_x(a: f32) -> Mat4 {
        let (s, c) = a.sin_cos();
        let mut m = Mat4::IDENTITY;
        m.cols[1] = [0.0, c, s, 0.0];
        m.cols[2] = [0.0, -s, c, 0.0];
        m
    }

    /// Right-handed view matrix looking from `eye` toward `target`.
    pub fn look_at(eye: Vec3, target: Vec3, up: Vec3) -> Mat4 {
        let f = (target - eye).normalize();
        let s = f.cross(up).normalize();
        let u = s.cross(f);
        Mat4 {
            cols: [
                [s.x, u.x, -f.x, 0.0],
                [s.y, u.y, -f.y, 0.0],
                [s.z, u.z, -f.z, 0.0],
                [-s.dot(eye), -u.dot(eye), f.dot(eye), 1.0],
            ],
        }
    }

    /// Right-handed perspective projection, OpenGL-style `-1..1` clip depth.
    ///
    /// `fov_y` in radians. The resulting clip `w` is `-z_view`.
    pub fn perspective(fov_y: f32, aspect: f32, near: f32, far: f32) -> Mat4 {
        let f = 1.0 / (fov_y * 0.5).tan();
        let nf = 1.0 / (near - far);
        Mat4 {
            cols: [
                [f / aspect, 0.0, 0.0, 0.0],
                [0.0, f, 0.0, 0.0],
                [0.0, 0.0, (far + near) * nf, -1.0],
                [0.0, 0.0, 2.0 * far * near * nf, 0.0],
            ],
        }
    }

    /// `self * v`.
    #[inline]
    pub fn transform(&self, v: Vec4) -> Vec4 {
        let c = &self.cols;
        Vec4::new(
            c[0][0] * v.x + c[1][0] * v.y + c[2][0] * v.z + c[3][0] * v.w,
            c[0][1] * v.x + c[1][1] * v.y + c[2][1] * v.z + c[3][1] * v.w,
            c[0][2] * v.x + c[1][2] * v.y + c[2][2] * v.z + c[3][2] * v.w,
            c[0][3] * v.x + c[1][3] * v.y + c[2][3] * v.z + c[3][3] * v.w,
        )
    }

    /// Transform a point.
    #[inline]
    pub fn transform_point(&self, p: Vec3) -> Vec3 {
        self.transform(Vec4::point(p)).xyz()
    }

    /// Transform a direction (ignores translation).
    ///
    /// For normals this is only correct under rotation and uniform scale,
    /// which is all the engine's transforms ever produce.
    #[inline]
    pub fn transform_dir(&self, d: Vec3) -> Vec3 {
        self.transform(Vec4::dir(d)).xyz()
    }
}

impl Mul for Mat4 {
    type Output = Mat4;
    fn mul(self, o: Mat4) -> Mat4 {
        let mut out = [[0.0f32; 4]; 4];
        for (c, col) in out.iter_mut().enumerate() {
            let v = self.transform(Vec4::new(
                o.cols[c][0],
                o.cols[c][1],
                o.cols[c][2],
                o.cols[c][3],
            ));
            *col = [v.x, v.y, v.z, v.w];
        }
        Mat4 { cols: out }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn close(a: Vec3, b: Vec3) -> bool {
        (a - b).length() < 1e-4
    }

    #[test]
    fn composition_applies_right_operand_first() {
        let m = Mat4::translation(vec3(1.0, 0.0, 0.0)) * Mat4::scale(vec3(2.0, 2.0, 2.0));
        assert!(close(
            m.transform_point(vec3(1.0, 1.0, 1.0)),
            vec3(3.0, 2.0, 2.0)
        ));
    }

    #[test]
    fn look_at_puts_target_on_minus_z() {
        let v = Mat4::look_at(vec3(3.0, 2.0, 5.0), vec3(0.0, 0.0, 0.0), Vec3::UP);
        let p = v.transform_point(Vec3::ZERO);
        assert!(p.x.abs() < 1e-4 && p.y.abs() < 1e-4 && p.z < 0.0, "{p:?}");
        assert!((p.z + vec3(3.0, 2.0, 5.0).length()).abs() < 1e-4);
    }

    #[test]
    fn perspective_w_is_linear_view_depth() {
        let p = Mat4::perspective(1.0, 1.5, 0.1, 100.0);
        for z in [0.5f32, 3.0, 40.0] {
            let c = p.transform(Vec4::point(vec3(0.3, -0.2, -z)));
            assert!((c.w - z).abs() < 1e-4);
        }
        // Near and far map to -1 and +1.
        let n = p.transform(Vec4::point(vec3(0.0, 0.0, -0.1)));
        let f = p.transform(Vec4::point(vec3(0.0, 0.0, -100.0)));
        assert!((n.z / n.w + 1.0).abs() < 1e-3);
        assert!((f.z / f.w - 1.0).abs() < 1e-3);
    }

    #[test]
    fn rotation_y_quarter_turn() {
        let r = Mat4::rotation_y(std::f32::consts::FRAC_PI_2);
        assert!(close(
            r.transform_point(vec3(1.0, 0.0, 0.0)),
            vec3(0.0, 0.0, -1.0)
        ));
    }
}
