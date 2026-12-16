//! Getting pixels out: tone mapping, sRGB encoding, BMP and PPM files.
//!
//! Both formats are simple enough to write with nothing beyond `std`. BMP is
//! the default because every operating system opens it out of the box; PPM
//! is kept because image tools on Linux read it natively.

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

/// Write a 24-bit uncompressed BMP.
///
/// Rows are stored bottom-up, as BGR, each padded to a multiple of 4 bytes.
pub fn write_bmp<W: Write>(mut w: W, img: &ImageBuffer) -> io::Result<()> {
    let (width, height) = (img.width(), img.height());
    let row = (width * 3 + 3) & !3;
    let data_size = row * height;
    let file_size = 54 + data_size;

    let mut h = Vec::with_capacity(54);
    h.extend_from_slice(b"BM");
    h.extend_from_slice(&file_size.to_le_bytes());
    h.extend_from_slice(&0u32.to_le_bytes()); // reserved
    h.extend_from_slice(&54u32.to_le_bytes()); // pixel data offset
    h.extend_from_slice(&40u32.to_le_bytes()); // BITMAPINFOHEADER size
    h.extend_from_slice(&(width as i32).to_le_bytes());
    h.extend_from_slice(&(height as i32).to_le_bytes());
    h.extend_from_slice(&1u16.to_le_bytes()); // planes
    h.extend_from_slice(&24u16.to_le_bytes()); // bits per pixel
    h.extend_from_slice(&0u32.to_le_bytes()); // no compression
    h.extend_from_slice(&data_size.to_le_bytes());
    h.extend_from_slice(&2835i32.to_le_bytes()); // 72 dpi
    h.extend_from_slice(&2835i32.to_le_bytes());
    h.extend_from_slice(&0u32.to_le_bytes()); // palette size
    h.extend_from_slice(&0u32.to_le_bytes()); // important colors
    w.write_all(&h)?;

    let pad = (row - width * 3) as usize;
    let mut line = Vec::with_capacity(row as usize);
    for y in (0..height).rev() {
        line.clear();
        for x in 0..width {
            let c = img.at(x, y);
            line.extend_from_slice(&[encode(c[2]), encode(c[1]), encode(c[0])]);
        }
        line.extend(std::iter::repeat(0u8).take(pad));
        w.write_all(&line)?;
    }
    Ok(())
}

/// Save to a file, choosing the format from the extension: `.ppm` writes
/// PPM, anything else BMP.
pub fn save_image(path: impl AsRef<Path>, img: &ImageBuffer) -> io::Result<()> {
    let path = path.as_ref();
    let f = io::BufWriter::new(std::fs::File::create(path)?);
    match path.extension().and_then(|e| e.to_str()) {
        Some(e) if e.eq_ignore_ascii_case("ppm") => write_ppm(f, img),
        _ => write_bmp(f, img),
    }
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

    #[test]
    fn bmp_layout() {
        // 3x2 forces row padding: 9 bytes of pixels, padded to 12.
        let mut img = ImageBuffer::zeroed(3, 2);
        img.set(0, 1, [0.0, 0.0, 1.0, 1.0]); // bottom-left pixel, pure blue
        let mut out = Vec::new();
        write_bmp(&mut out, &img).unwrap();
        assert_eq!(&out[..2], b"BM");
        assert_eq!(out.len(), 54 + 12 * 2);
        assert_eq!(
            u32::from_le_bytes(out[2..6].try_into().unwrap()) as usize,
            out.len()
        );
        // First stored row is the bottom one; BGR order puts blue first.
        assert!(out[54] > 230 && out[55] == 0 && out[56] == 0);
    }
}
