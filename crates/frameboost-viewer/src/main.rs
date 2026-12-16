#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]
//! `frameboost-viewer`: the engine in a window.
//!
//! Fly around the demo world, grab objects and move them, toggle FTX ray
//! tracing, and watch the FrameBoost controller react in real time: the HUD
//! shows the rung it picked, the resolution actually rendered, every frame it
//! threw away, and which frames on screen were generated rather than drawn.
//!
//! ```text
//! cargo run --release -p frameboost-viewer -- [--size WxH] [--scale 1|2|4] [--fps F] [--no-ftx]
//! ```

mod font;
mod world;

use std::cell::RefCell;
use std::collections::{HashSet, VecDeque};
use std::rc::Rc;
use std::time::{Duration, Instant};

use frameboost_engine::image::encode;
use frameboost_engine::{Engine, EngineConfig, FrameReport, FtxConfig, Judgement};
use minifb::{InputCallback, Key, MouseButton, MouseMode, Scale, Window, WindowOptions};

use font::{text_width, Canvas, CELL_H};
use world::{Pick, World};

const HELP: [&str; 7] = [
    "WASD MOVERSE  Q/E BAJAR/SUBIR  SHIFT RAPIDO",
    "FLECHAS O CLIC DERECHO + ARRASTRAR: MIRAR",
    "CLIC IZQUIERDO: ELEGIR OBJETO Y ARRASTRARLO",
    "R/F GIRAR  T/G INCLINAR  Z/X BAJAR/SUBIR  +/- O RUEDA: TAMANO",
    "TAB SIGUIENTE OBJETO  N CUBO NUEVO  SUPR BORRAR",
    "1 FTX  2 ANIMACION  3 FPS OBJETIVO  H AYUDA  ESC SALIR",
    "",
];

const TARGETS: [f32; 3] = [30.0, 60.0, 120.0];

struct Args {
    width: usize,
    height: usize,
    scale: Scale,
    fps_index: usize,
    ftx: bool,
}

fn parse() -> Result<Args, String> {
    let mut a = Args {
        width: 480,
        height: 270,
        scale: Scale::X2,
        fps_index: 1,
        ftx: true,
    };
    let mut it = std::env::args().skip(1);
    while let Some(flag) = it.next() {
        let mut val = || it.next().ok_or(format!("{flag} necesita un valor"));
        match flag.as_str() {
            "--size" => {
                let v = val()?;
                let (w, h) = v
                    .split_once('x')
                    .ok_or(format!("--size espera ANCHOxALTO, no {v}"))?;
                a.width = w.parse().map_err(|_| format!("ancho invalido: {w}"))?;
                a.height = h.parse().map_err(|_| format!("alto invalido: {h}"))?;
                if a.width < 160 || a.height < 90 {
                    return Err("--size minimo 160x90".into());
                }
            }
            "--scale" => {
                a.scale = match val()?.as_str() {
                    "1" => Scale::X1,
                    "2" => Scale::X2,
                    "4" => Scale::X4,
                    v => return Err(format!("--scale acepta 1, 2 o 4, no {v}")),
                }
            }
            "--fps" => {
                let f: f32 = val()?.parse().map_err(|_| "fps invalido".to_string())?;
                a.fps_index = TARGETS
                    .iter()
                    .enumerate()
                    .min_by(|x, y| (x.1 - f).abs().total_cmp(&(y.1 - f).abs()))
                    .map(|(i, _)| i)
                    .unwrap_or(1);
            }
            "--no-ftx" => a.ftx = false,
            "-h" | "--help" => {
                println!(
                    "uso: frameboost-viewer [--size 480x270] [--scale 1|2|4] [--fps 30|60|120] [--no-ftx]\n"
                );
                for l in HELP {
                    println!("  {l}");
                }
                std::process::exit(0);
            }
            other => return Err(format!("opcion desconocida: {other}")),
        }
    }
    Ok(a)
}

fn engine(w: usize, h: usize, fps: f32, ftx: bool) -> Engine {
    Engine::new(EngineConfig {
        output_width: w as u32,
        output_height: h as u32,
        target_fps: fps,
        ftx: ftx.then(FtxConfig::default),
        ..EngineConfig::default()
    })
}

/// Linear-to-display lookup, so converting a frame is a table read per
/// channel rather than a `powf`.
struct Lut([u8; 4096]);

impl Lut {
    const MAX: f32 = 2.0;
    fn new() -> Self {
        let mut t = [0u8; 4096];
        for (i, v) in t.iter_mut().enumerate() {
            *v = encode(i as f32 / 4095.0 * Self::MAX);
        }
        Lut(t)
    }
    #[inline]
    fn get(&self, v: f32) -> u32 {
        let i = (v.clamp(0.0, Self::MAX) * (4095.0 / Self::MAX)) as usize;
        self.0[i] as u32
    }
}

/// Queues every key press as it happens.
///
/// Polling "was this key pressed since the last frame" loses a quick tap
/// when the frame rate is low — press and release both land between two
/// polls, and the key reads as never pressed. Toggles are exactly that kind
/// of input, and FrameBoost exists because frame rates get low, so taps are
/// taken from the event callback instead. Held keys (movement) still poll.
struct Taps {
    queue: Rc<RefCell<Vec<Key>>>,
    held: HashSet<Key>,
}

impl InputCallback for Taps {
    fn add_char(&mut self, _: u32) {}

    fn set_key_state(&mut self, key: Key, down: bool) {
        // Auto-repeat sends "down" again while held; only count the first.
        if down && self.held.insert(key) {
            self.queue.borrow_mut().push(key);
        } else if !down {
            self.held.remove(&key);
        }
    }
}

/// Rolling counters for the HUD.
struct Stats {
    shown: VecDeque<Instant>,
    rendered: VecDeque<Instant>,
    history: VecDeque<(u8, Judgement)>,
    last_reject: Option<String>,
}

impl Stats {
    fn tick(q: &mut VecDeque<Instant>, now: Instant) {
        q.push_back(now);
        while q.front().is_some_and(|t| now - *t > Duration::from_secs(1)) {
            q.pop_front();
        }
    }
}

struct Ui {
    help: bool,
    ftx: bool,
    fps_index: usize,
}

fn judgement_es(j: Judgement) -> &'static str {
    match j {
        Judgement::Presented => "OK",
        Judgement::Discarded => "DESCARTADO",
        Judgement::Degraded => "DEGRADADO",
        Judgement::NotJudged => "SIN HISTORIAL",
    }
}

fn draw_hud(c: &mut Canvas, r: &FrameReport, s: &Stats, ui: &Ui, world: &World, generated: bool) {
    let lines = [
        format!(
            "EN PANTALLA {:>3} FPS   RENDER {:>3} FPS   OBJETIVO {}",
            s.shown.len(),
            s.rendered.len(),
            TARGETS[ui.fps_index] as u32
        ),
        format!(
            "PELDANO {} {}   {}X{} -> {}X{}",
            r.level,
            r.rung.to_uppercase(),
            r.render_size.0,
            r.render_size.1,
            c.w,
            c.h
        ),
        format!(
            "FTX {}   RAYOS {}K   CUADRO {:.0} MS   {}",
            if ui.ftx { "SI" } else { "NO" },
            r.stats.rays / 1000,
            r.frame_ns as f64 / 1e6,
            judgement_es(r.judgement)
        ),
        match &s.last_reject {
            Some(m) => format!("ULTIMO RECHAZO: {m}"),
            None => "ULTIMO RECHAZO: NINGUNO".into(),
        },
        match world.selected {
            Some(i) => format!("SELECCION: {}", world.bodies[i].name),
            None => "SELECCION: NINGUNA (CLIC EN UN OBJETO)".into(),
        },
    ];
    let panel_w = lines.iter().map(|l| text_width(l)).max().unwrap_or(0) + 8;
    c.shade(0, 0, panel_w, lines.len() * CELL_H + 6);
    for (i, l) in lines.iter().enumerate() {
        let color = if i == 3 && s.last_reject.is_some() {
            0xFF9070
        } else {
            0xFFFFFF
        };
        c.text(4, 4 + i * CELL_H, l, color);
    }

    if generated {
        let tag = "CUADRO GENERADO";
        let x = c.w.saturating_sub(text_width(tag) + 6);
        c.shade(x - 2, 2, text_width(tag) + 6, CELL_H + 4);
        c.text(x + 1, 5, tag, 0xFF60FF);
    }

    // The ladder over the last frames: one column per rendered frame, height
    // is the rung, color is what the controller decided.
    let gw = s.history.len().max(1);
    let gh = 7 * 4;
    let gx = c.w.saturating_sub(gw + 6);
    let gy = c.h.saturating_sub(gh + 6 + CELL_H);
    c.shade(gx - 2, gy - CELL_H - 2, gw + 6, gh + CELL_H + 6);
    c.text(gx, gy - CELL_H, "ESCALERA", 0xC0C0C0);
    for (i, (level, j)) in s.history.iter().enumerate() {
        let hgt = (*level as usize + 1) * 4;
        let col = match j {
            Judgement::Presented => 0x40C060,
            Judgement::Discarded => 0xE04040,
            Judgement::Degraded => 0xE0A030,
            Judgement::NotJudged => 0x808080,
        };
        c.fill(gx + i, gy + gh - hgt, 1, hgt, col);
    }

    if ui.help {
        let n = HELP.len() - 1;
        let y0 = c.h.saturating_sub(n * CELL_H + 8);
        let w = HELP.iter().map(|l| text_width(l)).max().unwrap_or(0) + 8;
        c.shade(0, y0 - 2, w, n * CELL_H + 8);
        for (i, l) in HELP.iter().take(n).enumerate() {
            c.text(4, y0 + 2 + i * CELL_H, l, 0xFFE080);
        }
    } else {
        c.text(4, c.h - CELL_H - 2, "H AYUDA", 0xFFE080);
    }
}

fn main() {
    let args = match parse() {
        Ok(a) => a,
        Err(e) => {
            eprintln!("error: {e}");
            std::process::exit(1);
        }
    };
    let (w, h) = (args.width, args.height);
    let aspect = w as f32 / h as f32;
    let mut window = match Window::new(
        "FrameBoost - motor con FTX",
        w,
        h,
        WindowOptions {
            scale: args.scale,
            ..WindowOptions::default()
        },
    ) {
        Ok(win) => win,
        Err(e) => {
            eprintln!("no se pudo abrir la ventana: {e}");
            std::process::exit(1);
        }
    };
    // Pacing is done here, from frame times; no extra cap from the window.
    window.set_target_fps(0);
    let taps = Rc::new(RefCell::new(Vec::new()));
    window.set_input_callback(Box::new(Taps {
        queue: taps.clone(),
        held: HashSet::new(),
    }));

    let mut ui = Ui {
        help: true,
        ftx: args.ftx,
        fps_index: args.fps_index,
    };
    let mut eng = engine(w, h, TARGETS[ui.fps_index], ui.ftx);
    let mut world = World::new();
    let lut = Lut::new();
    let mut buf = vec![0u32; w * h];
    let mut stats = Stats {
        shown: VecDeque::new(),
        rendered: VecDeque::new(),
        history: VecDeque::new(),
        last_reject: None,
    };

    let mut last = Instant::now();
    let mut left_was_down = false;
    let mut prev_mouse: Option<(f32, f32)> = None;
    // Body being dragged, the height it was grabbed at, and the offset from
    // the grab point to the body's position.
    let mut drag: Option<(usize, f32, (f32, f32))> = None;

    while window.is_open() && !window.is_key_down(Key::Escape) {
        let now = Instant::now();
        let dt = (now - last).as_secs_f32().min(0.1);
        last = now;

        // ---- input ----------------------------------------------------
        let mouse = window.get_mouse_pos(MouseMode::Discard);
        let ndc = mouse.map(|(mx, my)| {
            (
                (mx + 0.5) / w as f32 * 2.0 - 1.0,
                1.0 - (my + 0.5) / h as f32 * 2.0,
            )
        });
        let left = window.get_mouse_down(MouseButton::Left);
        let right = window.get_mouse_down(MouseButton::Right);

        if left && !left_was_down {
            if let Some((nx, ny)) = ndc {
                match world.pick(nx, ny, aspect) {
                    Pick::Body(i, p) => {
                        world.selected = Some(i);
                        let b = &world.bodies[i];
                        drag = Some((i, p.y, (b.pos.x - p.x, b.pos.z - p.z)));
                    }
                    Pick::Floor(_) | Pick::Sky => {
                        world.selected = None;
                        drag = None;
                    }
                }
            }
        }
        if !left {
            drag = None;
        }
        if let (Some((i, y, off)), Some((nx, ny))) = (drag, ndc) {
            if let Some(q) = world.ray_on_plane(nx, ny, aspect, y) {
                if let Some(b) = world.bodies.get_mut(i) {
                    b.pos.x = q.x + off.0;
                    b.pos.z = q.z + off.1;
                }
            }
        }
        left_was_down = left;

        if right {
            if let (Some((x0, y0)), Some((x1, y1))) = (prev_mouse, mouse) {
                world.cam.yaw += (x1 - x0) * 0.008;
                world.cam.pitch -= (y1 - y0) * 0.008;
            }
        }
        prev_mouse = mouse;

        let look = 1.8 * dt;
        if window.is_key_down(Key::Left) {
            world.cam.yaw -= look;
        }
        if window.is_key_down(Key::Right) {
            world.cam.yaw += look;
        }
        if window.is_key_down(Key::Up) {
            world.cam.pitch += look;
        }
        if window.is_key_down(Key::Down) {
            world.cam.pitch -= look;
        }
        world.cam.pitch = world.cam.pitch.clamp(-1.5, 1.5);

        let fast = window.is_key_down(Key::LeftShift) || window.is_key_down(Key::RightShift);
        let speed = if fast { 12.0 } else { 4.0 } * dt;
        let (f, r) = (world.cam.forward(), world.cam.right());
        let up = frameboost_engine::Vec3::UP;
        for (key, dir) in [
            (Key::W, f),
            (Key::S, -f),
            (Key::D, r),
            (Key::A, -r),
            (Key::E, up),
            (Key::Q, -up),
        ] {
            if window.is_key_down(key) {
                world.cam.pos = world.cam.pos + dir * speed;
            }
        }
        world.cam.pos.y = world.cam.pos.y.max(0.15);

        if let Some(i) = world.selected {
            let b = &mut world.bodies[i];
            let spin = 2.0 * dt;
            if window.is_key_down(Key::R) {
                b.yaw += spin;
            }
            if window.is_key_down(Key::F) {
                b.yaw -= spin;
            }
            if window.is_key_down(Key::T) {
                b.pitch += spin;
            }
            if window.is_key_down(Key::G) {
                b.pitch -= spin;
            }
            if window.is_key_down(Key::X) {
                b.pos.y += 2.0 * dt;
            }
            if window.is_key_down(Key::Z) {
                b.pos.y = (b.pos.y - 2.0 * dt).max(0.0);
            }
            let mut grow = 0.0;
            if window.is_key_down(Key::Equal) || window.is_key_down(Key::NumPadPlus) {
                grow += dt;
            }
            if window.is_key_down(Key::Minus) || window.is_key_down(Key::NumPadMinus) {
                grow -= dt;
            }
            if let Some((_, wy)) = window.get_scroll_wheel() {
                grow += wy.signum() * 0.1;
            }
            if grow != 0.0 {
                let k = (1.0 + grow).clamp(0.5, 1.5);
                let s = b.size * k;
                if s.x.min(s.y).min(s.z) > 0.02 && s.x.max(s.y).max(s.z) < 12.0 {
                    b.size = s;
                }
            }
        }

        let pressed: Vec<Key> = taps.borrow_mut().drain(..).collect();
        for key in pressed {
            match key {
                Key::Key1 | Key::NumPad1 => {
                    ui.ftx = !ui.ftx;
                    eng.set_ftx(ui.ftx.then(FtxConfig::default));
                }
                Key::Key2 | Key::NumPad2 => world.animate = !world.animate,
                Key::Key3 | Key::NumPad3 => {
                    ui.fps_index = (ui.fps_index + 1) % TARGETS.len();
                    eng = engine(w, h, TARGETS[ui.fps_index], ui.ftx);
                    stats.history.clear();
                    stats.last_reject = None;
                }
                Key::H => ui.help = !ui.help,
                Key::N => world.spawn_cube(),
                Key::Tab if !world.bodies.is_empty() => {
                    world.selected =
                        Some(world.selected.map_or(0, |i| (i + 1) % world.bodies.len()));
                }
                Key::Delete | Key::Backspace => {
                    world.delete_selected();
                    drag = None;
                }
                _ => {}
            }
        }

        // ---- simulate, render, present ---------------------------------
        world.update(dt);
        let report = eng.frame(&world.scene);

        Stats::tick(&mut stats.rendered, Instant::now());
        stats.history.push_back((report.level, report.judgement));
        while stats.history.len() > 120 {
            stats.history.pop_front();
        }
        if matches!(report.judgement, Judgement::Discarded | Judgement::Degraded) {
            stats.last_reject = Some(format!(
                "{} EN {} ({})",
                judgement_es(report.judgement),
                report.rung.to_uppercase(),
                report
                    .dominant
                    .map_or("?".into(), |d| d.name().to_uppercase()),
            ));
        }

        let n = report.presented.len();
        for (k, frame) in report.presented.iter().enumerate() {
            for (dst, src) in buf.iter_mut().zip(frame.image.as_slice()) {
                *dst = (lut.get(src[0]) << 16) | (lut.get(src[1]) << 8) | lut.get(src[2]);
            }
            Stats::tick(&mut stats.shown, Instant::now());
            let mut canvas = Canvas { px: &mut buf, w, h };
            draw_hud(&mut canvas, &report, &stats, &ui, &world, frame.generated);
            if window.update_with_buffer(&buf, w, h).is_err() {
                return;
            }
            if k + 1 < n {
                // Space the generated frame and the real one evenly: shown
                // back to back, the generated frame would flash for a few
                // microseconds and the doubled frame rate would be fake.
                let half = Duration::from_nanos(report.frame_ns / 2);
                std::thread::sleep(half.min(Duration::from_millis(40)));
            }
        }
    }
}
