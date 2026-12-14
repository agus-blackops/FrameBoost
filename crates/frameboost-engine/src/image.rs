//! Getting pixels out: tone mapping, sRGB encoding, PPM files.
//!
//! PPM because it is the simplest image format that every viewer opens, and
//! writing it needs nothing beyond `std`.

use std::io::{self, Write};
use std::path::Path;

use frameboost_core::ImageBuffer;

/// Linear to sRGB transfer function.
#[inline]
pub fn linear_to_srgb(v: f32) -> f32 {
    let v = v.clamp(0.0, 1.0);
    if v <= 0.003_130_8 {
        v * 12.92
    } else {
        1.055 * v.powf(1.0 / 2.4) - 0.055
    }
}

/// Tone map (soft shoulder above 0.8) and encode one channel to 8 bits.
#[inline]
pub fn encode(v: f32) -> u8 {
    let v = if v.is_finite() { v.max(0.0) } else { 0.0 };
    // Linear below 0.8, then a Reinhard-style shoulder up to 1.0.
    let mapped = if v <= 0.8 {
        v
    } else {
        let x = v - 0.8;
        0.8 + 0.2 * x / (x + 0.2)
    };
    (linear_to_srgb(mapped) * 255.0 + 0.5) as u8
}

/// Encode a linear buffer as packed 8-bit sRGB, row-major.
pub fn to_rgb8(img: &ImageBuffer) -> Vec<u8> {
    let mut out = Vec::with_capacity(img.len() * 3);
    for c in img.as_slice() {
        out.extend_from_slice(&[encode(c[0]), encode(c[1]), encode(c[2])]);
    }
    out
}

/// Write a binary PPM (P6).
pub fn write_ppm<W: Write>(mut w: W, img: &ImageBuffer) -> io::Result<()> {
    write!(w, "P6\n{} {}\n255\n", img.width(), img.height())?;
    w.write_all(&to_rgb8(img))
}

/// Write a binary PPM to a file.
pub fn save_ppm(path: impl AsRef<Path>, img: &ImageBuffer) -> io::Result<()> {
    let f = std::fs::File::create(path)?;
    write_ppm(io::BufWriter::new(f), img)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn ppm_layout() {
        let mut img = ImageBuffer::zeroed(2, 1);
        img.set(1, 0, [1.0, 0.0, 0.5, 1.0]);
        let mut out = Vec::new();
        write_ppm(&mut out, &img).unwrap();
        let header = b"P6\n2 1\n255\n";
        assert_eq!(&out[..header.len()], header);
        assert_eq!(out.len(), header.len() + 6);
        assert_eq!(&out[header.len()..header.len() + 3], &[0, 0, 0]);
        assert!(out[header.len() + 3] > 230);
    }

    #[test]
    fn encoding_is_monotonic_and_safe() {
        let mut last = 0u8;
        for i in 0..=400 {
            let e = encode(i as f32 / 100.0);
            assert!(e >= last);
            last = e;
        }
        assert_eq!(encode(f32::NAN), 0);
        assert_eq!(encode(-3.0), 0);
    }
}
