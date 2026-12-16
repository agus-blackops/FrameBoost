//! The frame loop: render, measure, judge, reconstruct, present.
//!
//! This is the piece `frameboost-core` deliberately leaves out — the engine
//! integration. One call to [`Engine::frame`] per simulated frame:
//!
//! 1. Ask the [`BoostController`] for a plan: which rung, at what resolution.
//! 2. Rasterize the scene at that resolution, G-buffer and all.
//! 3. Measure the signals against the previous rendered frame.
//! 4. Let the controller judge them.
//! 5. Reconstruct: generate the in-between frame if the rung is temporal *and*
//!    the controller accepted it, then upscale everything to output size.
//! 6. Hand back the frames to present, in display order.
//!
//! Frame time comes from a [`FrameClock`]. Measured wall-clock is the honest
//! choice for a real run; the modelled clock uses the ladder's cost model, the
//! same way `frameboost-sim` does, and makes runs reproducible.

use std::time::Instant;

use frameboost_core::recon::{
    easu, interpolate_midpoint, rcas, reproject, EasuConfig, InterpolateConfig, ReprojectConfig,
};
use frameboost_core::signals::measure_pair;
use frameboost_core::{
    BoostController, ControllerConfig, DiscardReason, FramePacer, GBuffer, ImageBuffer, SignalKind,
    Signals, Verdict,
};

use crate::ftx::FtxConfig;
use crate::raster::{render_with, RenderStats};
use crate::scene::Scene;

/// Where frame time comes from.
#[derive(Clone, Copy, Debug, PartialEq)]
pub enum FrameClock {
    /// Wall-clock time of render plus reconstruction.
    Measured,
    /// `native_frame_ns * rung.relative_cost()`. Deterministic.
    Modelled {
        /// What a frame would cost at native resolution with no boost.
        native_frame_ns: u64,
    },
}

/// Engine settings.
#[derive(Clone, Copy, Debug)]
pub struct EngineConfig {
    /// Output (display) width.
    pub output_width: u32,
    /// Output (display) height.
    pub output_height: u32,
    /// Refresh rate the controller targets.
    pub target_fps: f32,
    /// Frame-time source.
    pub clock: FrameClock,
    /// RCAS sharpening after upscaling, `0..=1`.
    pub sharpness: f32,
    /// FTX ray tracing; `None` renders with rasterization only.
    pub ftx: Option<FtxConfig>,
}

impl Default for EngineConfig {
    fn default() -> Self {
        EngineConfig {
            output_width: 320,
            output_height: 180,
            target_fps: 60.0,
            clock: FrameClock::Measured,
            sharpness: 0.5,
            ftx: Some(FtxConfig::default()),
        }
    }
}

/// What the controller decided about one rendered frame.
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum Judgement {
    /// Reconstruction accepted.
    Presented,
    /// The generated frame was thrown away; only the real one is shown.
    Discarded,
    /// The real frame is shown, but the rung lost the controller's trust.
    Degraded,
    /// No comparable history (first frame, or render size just changed).
    NotJudged,
}

/// One frame handed to the display.
#[derive(Clone, Debug)]
pub struct PresentedFrame {
    /// Output-resolution linear color.
    pub image: ImageBuffer,
    /// Whether no renderer drew this frame.
    pub generated: bool,
}

/// Everything that happened during one [`Engine::frame`] call.
#[derive(Clone, Debug)]
pub struct FrameReport {
    /// Rendered-frame index.
    pub index: u64,
    /// Rung in use.
    pub level: u8,
    /// Rung name.
    pub rung: &'static str,
    /// Resolution actually rasterized.
    pub render_size: (u32, u32),
    /// Controller's decision.
    pub judgement: Judgement,
    /// Signal behind a rejection.
    pub dominant: Option<SignalKind>,
    /// Whether the cut detector fired.
    pub scene_cut: bool,
    /// Confidence score (1.0 when not judged).
    pub confidence: f32,
    /// Measured signals.
    pub signals: Signals,
    /// Rasterizer counters.
    pub stats: RenderStats,
    /// Frame time fed back to the controller, nanoseconds.
    pub frame_ns: u64,
    /// Frames to show, in display order.
    pub presented: Vec<PresentedFrame>,
}

/// The engine: a rasterizer with a FrameBoost controller in its frame loop.
pub struct Engine {
    cfg: EngineConfig,
    ctl: BoostController,
    pacer: FramePacer,
    prev: Option<GBuffer>,
    frame_ns: u64,
    clock_ns: u64,
    last_level: Option<u8>,
    index: u64,
}

impl Engine {
    /// Build an engine.
    pub fn new(cfg: EngineConfig) -> Self {
        let budget = (1e9 / cfg.target_fps as f64) as u64;
        Engine {
            ctl: BoostController::new(ControllerConfig::for_target_fps(
                cfg.output_width,
                cfg.output_height,
                cfg.target_fps,
            )),
            pacer: FramePacer::for_target_fps(cfg.target_fps),
            prev: None,
            frame_ns: budget,
            clock_ns: 0,
            last_level: None,
            index: 0,
            cfg,
        }
    }

    /// Settings.
    pub fn config(&self) -> &EngineConfig {
        &self.cfg
    }

    /// Turn FTX ray tracing on or off from the next frame on.
    ///
    /// The controller is not reset. It does not need to be: a change in
    /// frame cost is exactly what the perf governor exists to react to.
    pub fn set_ftx(&mut self, ftx: Option<FtxConfig>) {
        self.cfg.ftx = ftx;
    }

    /// The controller, for telemetry.
    pub fn controller(&self) -> &BoostController {
        &self.ctl
    }

    /// Render, judge and reconstruct one frame of `scene`.
    pub fn frame(&mut self, scene: &Scene) -> FrameReport {
        let started = Instant::now();
        let (ow, oh) = (self.cfg.output_width, self.cfg.output_height);

        let plan = self.ctl.plan(self.frame_ns);
        if self.last_level != Some(plan.level) {
            // A rung change changes the render interval on purpose; that is not
            // jitter, and must not be reported as pacing instability.
            self.pacer.reset();
            self.last_level = Some(plan.level);
        }

        let (cur, stats) = render_with(scene, plan.render_width, plan.render_height, self.cfg.ftx);

        let prev = self
            .prev
            .take()
            .filter(|p| p.width() == cur.width() && p.height() == cur.height());

        let mut signals = Signals::default();
        let mut generated = None;
        if let Some(p) = &prev {
            signals = measure_pair(p, &cur, cur.width() as f32 * 0.10);
            signals.pacing_instability = self.pacer.instability();
            if plan.rung.is_temporal() {
                let mid = interpolate_midpoint(p, &cur, 0.5, InterpolateConfig::default());
                signals.disocclusion = mid.disocclusion;
                generated = Some(mid.color);
            } else {
                signals.disocclusion = reproject(p, &cur, ReprojectConfig::default()).disocclusion;
            }
        }

        let (judgement, dominant, scene_cut, confidence) = if prev.is_some() {
            let outcome = self.ctl.resolve(&signals);
            let c = outcome.verdict.confidence();
            match outcome.verdict {
                Verdict::Present { .. } => (Judgement::Presented, None, false, c),
                Verdict::Discard { reason, .. } => (
                    Judgement::Discarded,
                    Some(reason_signal(reason)),
                    matches!(reason, DiscardReason::SceneCut),
                    c,
                ),
                Verdict::Degrade { reason, .. } => {
                    (Judgement::Degraded, Some(reason_signal(reason)), false, c)
                }
            }
        } else {
            (Judgement::NotJudged, None, false, 1.0)
        };

        let upscale = |img: &ImageBuffer| -> ImageBuffer {
            if img.width() == ow && img.height() == oh {
                img.clone()
            } else {
                rcas(
                    &easu(img, ow, oh, EasuConfig::default()),
                    self.cfg.sharpness,
                )
            }
        };

        let mut presented = Vec::with_capacity(2);
        if judgement == Judgement::Presented {
            if let Some(mid) = &generated {
                presented.push(PresentedFrame {
                    image: upscale(mid),
                    generated: true,
                });
            }
        }
        presented.push(PresentedFrame {
            image: upscale(&cur.color),
            generated: false,
        });

        self.frame_ns = match self.cfg.clock {
            FrameClock::Measured => started.elapsed().as_nanos().max(1) as u64,
            FrameClock::Modelled { native_frame_ns } => {
                (native_frame_ns as f64 * plan.rung.relative_cost() as f64) as u64
            }
        };
        self.clock_ns += self.frame_ns;
        self.pacer.on_rendered(self.clock_ns);
        self.prev = Some(cur);

        let report = FrameReport {
            index: self.index,
            level: plan.level,
            rung: plan.rung.name,
            render_size: (plan.render_width, plan.render_height),
            judgement,
            dominant,
            scene_cut,
            confidence,
            signals,
            stats,
            frame_ns: self.frame_ns,
            presented,
        };
        self.index += 1;
        report
    }
}

fn reason_signal(reason: DiscardReason) -> SignalKind {
    match reason {
        DiscardReason::LowConfidence(k) => k,
        DiscardReason::SceneCut => SignalKind::MotionResidual,
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::demo::DemoWorld;

    fn engine(native_ms: u64) -> Engine {
        Engine::new(EngineConfig {
            output_width: 96,
            output_height: 54,
            clock: FrameClock::Modelled {
                native_frame_ns: native_ms * 1_000_000,
            },
            ..EngineConfig::default()
        })
    }

    #[test]
    fn heavy_load_climbs_the_ladder_and_output_stays_sane() {
        let mut world = DemoWorld::new();
        world.whip = (10_000, 10_001);
        world.cut_frame = 10_000;
        let mut e = engine(90);
        let mut max_level = 0;
        let mut generated = 0;
        for _ in 0..300 {
            let r = e.frame(&world.scene);
            max_level = max_level.max(r.level);
            for f in &r.presented {
                assert_eq!((f.image.width(), f.image.height()), (96, 54));
                assert!(f
                    .image
                    .as_slice()
                    .iter()
                    .all(|c| c.iter().all(|v| v.is_finite())));
                generated += f.generated as u32;
            }
            world.step();
        }
        assert!(
            max_level >= 5,
            "never reached frame generation: {max_level}"
        );
        assert!(generated > 0, "no frame was ever generated");
    }

    #[test]
    fn light_load_stays_native() {
        let mut world = DemoWorld::new();
        let mut e = engine(5);
        for _ in 0..120 {
            let r = e.frame(&world.scene);
            assert_eq!(r.level, 0);
            assert_eq!(r.render_size, (96, 54));
            world.step();
        }
    }

    #[test]
    fn unannounced_cut_discards_the_generated_frame() {
        let mut world = DemoWorld::new();
        world.whip = (10_000, 10_001);
        world.cut_frame = 10_000;
        let mut e = engine(90);
        let mut frame = 0;
        loop {
            let r = e.frame(&world.scene);
            world.step();
            frame += 1;
            // Wait until generation is on and has a judged history.
            if r.level >= 5 && r.judgement == Judgement::Presented && r.presented.len() == 2 {
                break;
            }
            assert!(frame < 600, "never settled on a temporal rung");
        }
        // The renderer teleports the camera without calling `settle`: the
        // motion vectors now describe nonsense, and the controller must notice.
        world.cut_frame = frame;
        world.step();
        let r = e.frame(&world.scene);
        assert_eq!(r.judgement, Judgement::Discarded, "{r:?}");
        assert_eq!(r.presented.len(), 1);
        assert!(!r.presented[0].generated);
    }
}
