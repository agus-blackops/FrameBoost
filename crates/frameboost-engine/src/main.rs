//! `frameboost-engine`: render the demo world through the FrameBoost loop.
//!
//! ```text
//! cargo run --release -p frameboost-engine -- [options]
//!
//!   --frames N        rendered frames to simulate          (default 360)
//!   --size WxH        output resolution                    (default 320x180)
//!   --fps F           target refresh rate                  (default 60)
//!   --native-ms MS    model frame time instead of measuring it; MS is the
//!                     cost of one native frame             (default: measure)
//!   --out DIR         write presented frames as BMP images into DIR
//!   --ppm             with --out, write PPM instead of BMP
//!   --every K         with --out, keep every Kth presented frame (default 10)
//!   --no-ftx          rasterize only, no FTX ray tracing
//!   --bounces N       FTX reflection depth                 (default 2)
//! ```

use std::process::ExitCode;

use frameboost_engine::demo::DemoWorld;
use frameboost_engine::ftx::FtxConfig;
use frameboost_engine::image::save_image;
use frameboost_engine::pipeline::{Engine, EngineConfig, FrameClock, Judgement};

const USAGE: &str = "usage: frameboost-engine [options]

  --frames N        rendered frames to simulate          (default 360)
  --size WxH        output resolution                    (default 320x180)
  --fps F           target refresh rate                  (default 60)
  --native-ms MS    model frame time instead of measuring it; MS is the
                    cost of one native frame             (default: measure)
  --out DIR         write presented frames as BMP images into DIR
  --ppm             with --out, write PPM instead of BMP
  --every K         with --out, keep every Kth presented frame (default 10)
  --no-ftx          rasterize only, no FTX ray tracing
  --bounces N       FTX reflection depth                 (default 2)";

struct Args {
    frames: u32,
    width: u32,
    height: u32,
    fps: f32,
    native_ms: Option<f64>,
    out: Option<String>,
    every: u32,
    format: String,
    ftx: bool,
    bounces: u32,
}

fn parse() -> Result<Args, String> {
    let mut a = Args {
        frames: 360,
        width: 320,
        height: 180,
        fps: 60.0,
        native_ms: None,
        out: None,
        every: 10,
        format: "bmp".into(),
        ftx: true,
        bounces: 2,
    };
    let mut it = std::env::args().skip(1);
    while let Some(flag) = it.next() {
        let mut val = || it.next().ok_or(format!("{flag} needs a value"));
        let bad = |e: &dyn std::fmt::Display| format!("bad value for {flag}: {e}");
        match flag.as_str() {
            "--frames" => a.frames = val()?.parse().map_err(|e| bad(&e))?,
            "--fps" => a.fps = val()?.parse().map_err(|e| bad(&e))?,
            "--native-ms" => a.native_ms = Some(val()?.parse().map_err(|e| bad(&e))?),
            "--out" => a.out = Some(val()?),
            "--no-ftx" => a.ftx = false,
            "--ppm" => a.format = "ppm".into(),
            "--bounces" => a.bounces = val()?.parse().map_err(|e| bad(&e))?,
            "--every" => a.every = val()?.parse::<u32>().map_err(|e| bad(&e))?.max(1),
            "--size" => {
                let v = val()?;
                let (w, h) = v
                    .split_once('x')
                    .ok_or(format!("--size wants WxH, got {v}"))?;
                a.width = w.parse().map_err(|e| bad(&e))?;
                a.height = h.parse().map_err(|e| bad(&e))?;
                if a.width < 8 || a.height < 8 {
                    return Err("--size must be at least 8x8".into());
                }
            }
            "-h" | "--help" => {
                println!("{USAGE}");
                std::process::exit(0);
            }
            other => return Err(format!("unknown option {other}")),
        }
    }
    Ok(a)
}

fn main() -> ExitCode {
    let args = match parse() {
        Ok(a) => a,
        Err(e) => {
            eprintln!("error: {e}");
            return ExitCode::FAILURE;
        }
    };
    if let Some(dir) = &args.out {
        if let Err(e) = std::fs::create_dir_all(dir) {
            eprintln!("error: cannot create {dir}: {e}");
            return ExitCode::FAILURE;
        }
    }

    let clock = match args.native_ms {
        Some(ms) => FrameClock::Modelled {
            native_frame_ns: (ms * 1e6) as u64,
        },
        None => FrameClock::Measured,
    };
    let mut engine = Engine::new(EngineConfig {
        output_width: args.width,
        output_height: args.height,
        target_fps: args.fps,
        clock,
        ftx: args.ftx.then_some(FtxConfig {
            max_bounces: args.bounces,
            ..FtxConfig::default()
        }),
        ..EngineConfig::default()
    });
    let mut world = DemoWorld::new();

    let mut ladder = String::new();
    let mut marks = String::new();
    let mut presented_total = 0u32;
    let mut generated_total = 0u32;
    let mut saved = 0u32;
    let mut elapsed_ns = 0u128;
    let mut triangles = 0u64;
    let mut fragments = 0u64;
    let mut rays = 0u64;

    for _ in 0..args.frames {
        let r = engine.frame(&world.scene);
        elapsed_ns += r.frame_ns as u128;
        triangles += r.stats.triangles_rasterized as u64;
        fragments += r.stats.fragments_shaded;
        rays += r.stats.rays;

        if r.index % 6 == 0 {
            ladder.push(char::from(b'0' + r.level));
        }
        marks.push(match r.judgement {
            Judgement::Discarded if r.scene_cut => 'C',
            Judgement::Discarded | Judgement::Degraded => '!',
            _ => '.',
        });

        for f in &r.presented {
            presented_total += 1;
            generated_total += f.generated as u32;
            if let Some(dir) = &args.out {
                if presented_total % args.every == 0 {
                    let tag = if f.generated { "gen" } else { "ren" };
                    let path = format!(
                        "{dir}/frame_{presented_total:05}_{tag}_{}.{}",
                        r.rung, args.format
                    );
                    if let Err(e) = save_image(&path, &f.image) {
                        eprintln!("error: writing {path}: {e}");
                        return ExitCode::FAILURE;
                    }
                    saved += 1;
                }
            }
        }

        if r.judgement == Judgement::Discarded || r.judgement == Judgement::Degraded {
            println!(
                "frame {:>4}  {:<22} {:?}{} (confidence {:.2}, dominant {:?})",
                r.index,
                r.rung,
                r.judgement,
                if r.scene_cut { " — scene cut" } else { "" },
                r.confidence,
                r.dominant,
            );
        }
        world.step();
    }

    // Collapse the per-frame rejection marks to the same 1-in-6 resolution
    // as the ladder strip.
    let strip: String = marks
        .as_bytes()
        .chunks(6)
        .map(|c| {
            if c.contains(&b'C') {
                'C'
            } else if c.contains(&b'!') {
                '!'
            } else {
                '·'
            }
        })
        .collect();

    let secs = elapsed_ns as f64 / 1e9;
    println!();
    println!(
        "ladder (one digit per 6 frames; cut at frame {}, whip {}..{}):",
        world.cut_frame, world.whip.0, world.whip.1
    );
    println!("  {ladder}");
    println!("  {strip}");
    println!();
    println!("rendered frames     {}", args.frames);
    println!("presented frames    {presented_total} ({generated_total} generated)");
    println!("triangles drawn     {triangles}");
    println!("fragments shaded    {fragments}");
    if args.ftx {
        println!(
            "FTX rays traced     {rays} ({:.1} per rendered frame, k)",
            rays as f64 / args.frames as f64 / 1e3
        );
    } else {
        println!("FTX                 off");
    }
    println!(
        "frame time ({})  {:.2} ms mean",
        if args.native_ms.is_some() {
            "model"
        } else {
            "real "
        },
        secs * 1e3 / args.frames as f64
    );
    println!(
        "delivered           {:.1} fps",
        presented_total as f64 / secs
    );
    println!("{}", engine.controller().telemetry().summary());
    if let Some(dir) = &args.out {
        println!("wrote {saved} images to {dir}");
    }
    ExitCode::SUCCESS
}
