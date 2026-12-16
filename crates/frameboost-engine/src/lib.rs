//! A small 3-D engine with its own software rasterizer, built to drive
//! FrameBoost.
//!
//! `frameboost-core` takes G-buffers and produces frames, but deliberately
//! stops short of a renderer. This crate is the renderer: no GPU, no graphics
//! API, no dependencies beyond `frameboost-core` — every stage from vertex
//! transform to pixel is written here.
//!
//! # The technology
//!
//! - [`math`] — vectors and matrices; right-handed, column-major.
//! - [`mesh`] — indexed triangle meshes and procedural primitives.
//! - [`scene`] — camera, materials, lights, objects, each with its
//!   previous-frame state.
//! - [`raster`] — near-plane clipping, 24.8 fixed-point edge functions with
//!   the top-left fill rule, back-face culling, perspective-correct
//!   interpolation, a linear depth buffer, Blinn–Phong shading, fog, and
//!   **per-pixel motion vectors** for camera and object motion.
//! - [`ftx`] — **FTX**, basic ray tracing: a per-frame BVH, hard shadows
//!   and mirror reflections, layered on the rasterizer (hybrid rendering).
//! - [`pipeline`] — the frame loop: the FrameBoost controller picks a rung,
//!   the rasterizer draws at that rung's resolution, the signals are
//!   measured, and the frame is upscaled and, when trusted, frame-generated.
//! - [`image`] — tone mapping, sRGB, PPM output.
//! - [`demo`] — an animated test world.
//!
//! # Example
//!
//! ```
//! use frameboost_engine::demo::DemoWorld;
//! use frameboost_engine::pipeline::{Engine, EngineConfig, FrameClock};
//!
//! let mut world = DemoWorld::new();
//! let mut engine = Engine::new(EngineConfig {
//!     output_width: 64,
//!     output_height: 36,
//!     clock: FrameClock::Modelled { native_frame_ns: 40_000_000 },
//!     ..EngineConfig::default()
//! });
//! for _ in 0..10 {
//!     let report = engine.frame(&world.scene);
//!     assert!(!report.presented.is_empty());
//!     world.step();
//! }
//! ```

#![forbid(unsafe_code)]
#![warn(missing_docs)]

pub mod demo;
pub mod ftx;
pub mod image;
pub mod math;
pub mod mesh;
pub mod pipeline;
pub mod raster;
pub mod scene;

pub use ftx::{Bvh, FtxConfig, Ray};
pub use math::{vec3, Mat4, Vec3, Vec4};
pub use mesh::{Mesh, Vertex};
pub use pipeline::{Engine, EngineConfig, FrameClock, FrameReport, Judgement, PresentedFrame};
pub use raster::{render, render_with, RenderStats};
pub use scene::{Camera, Lighting, Material, Object, Scene};
