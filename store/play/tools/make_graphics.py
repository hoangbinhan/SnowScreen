#!/usr/bin/env python3
"""Builds the Snow Screen Google Play graphics: feature graphic and phone screenshots.

Everything is drawn in code (Pillow + NumPy): no stock photos, icons or third-party artwork.
Fonts: Inter (SIL OFL 1.1) and Noto Color Emoji (SIL OFL 1.1), only rasterised into the images.

The phone screens are faithful mock-ups of the real app (colors, texts and layout copied from
MainActivity.kt and res/values/strings*.xml). To use real captures instead, put phone screenshots
named after a shot id (home.png, chat.png, shapes.png, tilt.png, lock.png, app.png) in
store/play/raw/ and run the script again: a raw file replaces the mock-up screen inside the frame.

Usage:  python3 store/play/tools/make_graphics.py [--out store/play]
"""
from __future__ import annotations

import argparse
import functools
import math
import os
import random

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
PLAY_DIR = os.path.dirname(HERE)

FONT_DIRS = ["/usr/share/fonts/opentype/inter", "/usr/share/fonts/truetype/inter", "/usr/share/fonts/inter"]
EMOJI_FONT = "/usr/share/fonts/truetype/noto/NotoColorEmoji.ttf"

# App palette (MainActivity.kt)
BG_TOP, BG_MID, BG_BOTTOM = (0x0B, 0x13, 0x2B), (0x1C, 0x25, 0x41), (0x3A, 0x50, 0x6B)
ICE = (0x00, 0xBC, 0xD4)
ICE_LIGHT = (0x80, 0xD8, 0xFF)
ON_SURFACE = (0xE0, 0xF7, 0xFA)
MUTED = (0x94, 0xA3, 0xB8)
CARD = (0x1E, 0x29, 0x3B, 217)  # 0xFF1E293B at 0.85 alpha
CARD_BORDER = (0x33, 0x41, 0x55)
WHITE = (255, 255, 255)

SW, SH = 1080, 2340  # phone screen render size
D = 2.625  # px per dp at SW


# ---------------------------------------------------------------- fonts and text

@functools.lru_cache(maxsize=None)
def font(weight: str, size: int) -> ImageFont.FreeTypeFont:
    names = {
        "black": "Inter-Black.otf", "xbold": "Inter-ExtraBold.otf", "bold": "Inter-Bold.otf",
        "semi": "Inter-SemiBold.otf", "medium": "Inter-Medium.otf", "regular": "Inter-Regular.otf",
        "light": "Inter-Light.otf", "display": "InterDisplay-ExtraBold.otf",
        "display-bold": "InterDisplay-Bold.otf",
    }
    for d in FONT_DIRS:
        p = os.path.join(d, names[weight])
        if os.path.exists(p):
            return ImageFont.truetype(p, size)
    return ImageFont.truetype("DejaVuSans-Bold.ttf" if weight in ("black", "xbold", "bold") else "DejaVuSans.ttf", size)


@functools.lru_cache(maxsize=None)
def emoji(ch: str, size: int) -> Image.Image:
    f = ImageFont.truetype(EMOJI_FONT, 109)
    im = Image.new("RGBA", (140, 140))
    ImageDraw.Draw(im).text((4, 4), ch, font=f, embedded_color=True)
    im = im.crop(im.getbbox())
    s = size / max(im.size)
    return im.resize((max(1, round(im.width * s)), max(1, round(im.height * s))), Image.LANCZOS)


def text_w(txt: str, f) -> int:
    return round(f.getlength(txt))


def draw_text(img: Image.Image, xy, txt: str, f, fill, anchor="la", spacing=0):
    ImageDraw.Draw(img).text(xy, txt, font=f, fill=fill, anchor=anchor, spacing=spacing)


def balanced(txt: str, f, max_w: int) -> list[str]:
    """Like wrap, but evens out line lengths so no word is left alone on the last line."""
    lines = wrap(txt, f, max_w)
    if len(lines) != 2:
        return lines
    words = txt.split()
    best = None
    for i in range(1, len(words)):
        a, b = " ".join(words[:i]), " ".join(words[i:])
        m = max(text_w(a, f), text_w(b, f))
        if m <= max_w and (best is None or m < best[0]):
            best = (m, [a, b])
    return best[1] if best else lines


def wrap(txt: str, f, max_w: int) -> list[str]:
    words, lines, cur = txt.split(), [], ""
    for w in words:
        t = (cur + " " + w).strip()
        if text_w(t, f) <= max_w or not cur:
            cur = t
        else:
            lines.append(cur)
            cur = w
    if cur:
        lines.append(cur)
    return lines


# ---------------------------------------------------------------- color helpers

def gradient(w: int, h: int, stops, horizontal=False) -> Image.Image:
    """stops: list of (pos 0..1, (r,g,b[,a]))"""
    n = w if horizontal else h
    t = np.linspace(0, 1, n)
    chans = []
    for c in range(4):
        xs = [p for p, _ in stops]
        ys = [(col[c] if len(col) > c else 255) for _, col in stops]
        chans.append(np.interp(t, xs, ys))
    line = np.stack(chans, axis=1).astype(np.uint8)
    if horizontal:
        arr = np.broadcast_to(line[None, :, :], (h, w, 4))
    else:
        arr = np.broadcast_to(line[:, None, :], (h, w, 4))
    return Image.fromarray(np.ascontiguousarray(arr), "RGBA")


def radial(w: int, h: int, cx: float, cy: float, r: float, color, alpha: float, falloff=2.0) -> Image.Image:
    yy, xx = np.mgrid[0:h, 0:w]
    d = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2) / r
    a = np.clip(1 - d, 0, 1) ** falloff * alpha * 255
    arr = np.zeros((h, w, 4), np.uint8)
    arr[..., 0], arr[..., 1], arr[..., 2] = color[:3]
    arr[..., 3] = a.astype(np.uint8)
    return Image.fromarray(arr, "RGBA")


def with_alpha(im: Image.Image, a: float) -> Image.Image:
    if a >= 1:
        return im
    im = im.copy()
    im.putalpha(im.getchannel("A").point(lambda v: int(v * a)))
    return im


def rounded_mask(size, radius) -> Image.Image:
    m = Image.new("L", size, 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, size[0] - 1, size[1] - 1), radius=radius, fill=255)
    return m


def paste(base: Image.Image, im: Image.Image, xy):
    base.alpha_composite(im, (int(round(xy[0])), int(round(xy[1]))))


# ---------------------------------------------------------------- snowflake sprites

KINDS = ["natural", "dendrite", "hexagon", "star8", "cluster", "diamond", "star12", "cross", "dust"]


def _arm_points(c, r, ang):
    return c + r * math.cos(ang), c + r * math.sin(ang)


@functools.lru_cache(maxsize=None)
def flake(kind: str, size: int, color=(255, 255, 255), glow=True) -> Image.Image:
    size = max(3, size)
    R = size * 4
    im = Image.new("RGBA", (R, R))
    d = ImageDraw.Draw(im)
    c = R / 2
    r = R * 0.40
    lw = max(1, round(R * 0.05))
    col = tuple(color) + (255,)
    soft = tuple(color) + (150,)

    def line(a, b, w=lw, fill=col):
        d.line([a, b], fill=fill, width=w)
        for p in (a, b):
            d.ellipse((p[0] - w / 2, p[1] - w / 2, p[0] + w / 2, p[1] + w / 2), fill=fill)

    if kind == "dendrite":
        for i in range(6):
            a = math.pi / 3 * i - math.pi / 2
            tip = _arm_points(c, r, a)
            line((c, c), tip)
            for t, ln in ((0.38, 0.30), (0.62, 0.24), (0.82, 0.15)):
                base = _arm_points(c, r * t, a)
                for s in (-1, 1):
                    b2 = (base[0] + r * ln * math.cos(a + s * math.pi / 3), base[1] + r * ln * math.sin(a + s * math.pi / 3))
                    line(base, b2, max(1, int(lw * 0.7)))
    elif kind == "hexagon":
        pts = [_arm_points(c, r * 0.62, math.pi / 3 * i) for i in range(6)]
        d.polygon(pts, fill=tuple(color) + (70,))
        d.line(pts + [pts[0]], fill=col, width=lw)
        inner = [_arm_points(c, r * 0.30, math.pi / 3 * i + math.pi / 6) for i in range(6)]
        d.line(inner + [inner[0]], fill=soft, width=max(1, lw // 2))
        for i in range(6):
            a = math.pi / 3 * i
            line(_arm_points(c, r * 0.62, a), _arm_points(c, r, a))
    elif kind == "star8":
        for i in range(8):
            a = math.pi / 4 * i
            line((c, c), _arm_points(c, r, a), max(1, int(lw * 0.8)))
        d.ellipse((c - lw * 1.4, c - lw * 1.4, c + lw * 1.4, c + lw * 1.4), fill=col)
    elif kind == "cluster":
        br = r * 0.30
        for i in range(-1, 6):
            cx, cy = (c, c) if i < 0 else _arm_points(c, r * 0.58, math.pi / 3 * i)
            d.ellipse((cx - br, cy - br, cx + br, cy + br), fill=tuple(color) + (215,))
    elif kind == "diamond":
        for i in range(6):
            a = math.pi / 3 * i - math.pi / 2
            line((c, c), _arm_points(c, r * 0.72, a))
            tip, mid = _arm_points(c, r, a), _arm_points(c, r * 0.78, a)
            wv = r * 0.13
            side = (math.cos(a + math.pi / 2) * wv, math.sin(a + math.pi / 2) * wv)
            d.polygon([tip, (mid[0] + side[0], mid[1] + side[1]), _arm_points(c, r * 0.6, a), (mid[0] - side[0], mid[1] - side[1])], fill=col)
    elif kind == "star12":
        for i in range(12):
            a = math.pi / 6 * i
            line((c, c), _arm_points(c, r if i % 2 == 0 else r * 0.55, a), max(1, int(lw * 0.75)))
    elif kind == "cross":
        for i in range(4):
            a = math.pi / 2 * i
            line((c, c), _arm_points(c, r * 0.85, a))
            p = _arm_points(c, r * 0.97, a)
            dr = lw * 1.2
            d.ellipse((p[0] - dr, p[1] - dr, p[0] + dr, p[1] + dr), fill=col)
            q = _arm_points(c, r * 0.5, a + math.pi / 4)
            d.ellipse((q[0] - dr * 0.8, q[1] - dr * 0.8, q[0] + dr * 0.8, q[1] + dr * 0.8), fill=soft)
    elif kind == "dust":
        g = radial(R, R, c, c, r * 0.9, color, 1.0, falloff=1.6)
        im.alpha_composite(g)
    else:  # natural: soft, slightly irregular flake
        rnd = random.Random(size * 7 + 3)
        for _ in range(5):
            ox, oy = rnd.uniform(-0.18, 0.18) * r, rnd.uniform(-0.18, 0.18) * r
            rr = r * rnd.uniform(0.38, 0.6)
            d.ellipse((c + ox - rr, c + oy - rr, c + ox + rr, c + oy + rr), fill=tuple(color) + (120,))
        im = im.filter(ImageFilter.GaussianBlur(R * 0.05))
        core = radial(R, R, c, c, r * 0.55, color, 1.0, falloff=1.2)
        im.alpha_composite(core)

    if glow and kind not in ("dust", "natural"):
        g = im.filter(ImageFilter.GaussianBlur(R * 0.07))
        g = with_alpha(g, 0.9)
        out = Image.new("RGBA", (R, R))
        out.alpha_composite(g)
        out.alpha_composite(im)
        im = out
    return im.resize((size, size), Image.LANCZOS)


def flake_rot(kind, size, angle, color=(255, 255, 255)):
    im = flake(kind, size, color)
    if kind in ("dust", "natural") or angle == 0:
        return im
    return im.rotate(angle, resample=Image.BICUBIC)


def snow(w, h, seed=1, density=1.0, kinds=None, drift=0.0, scale=1.0, bokeh=True, colors=None) -> Image.Image:
    """Three parallax layers: far dust, mid crystals, near blurred bokeh. drift slants the near layers."""
    rnd = random.Random(seed)
    kinds = kinds or KINDS
    colors = colors or [(255, 255, 255)]
    area = w * h / 1e6
    out = Image.new("RGBA", (w, h))
    # far
    far = Image.new("RGBA", (w, h))
    fd = ImageDraw.Draw(far)
    for _ in range(int(260 * area * density)):
        x, y = rnd.uniform(0, w), rnd.uniform(0, h)
        rr = rnd.uniform(1.0, 2.6) * scale
        a = rnd.randint(70, 170)
        fd.ellipse((x - rr, y - rr, x + rr, y + rr), fill=(235, 245, 255, a))
    out.alpha_composite(far.filter(ImageFilter.GaussianBlur(0.6 * scale)))
    # mid
    soft = [k for k in kinds if k in ("natural", "dust")]
    for _ in range(int(95 * area * density)):
        k = rnd.choice(soft) if soft and rnd.random() < 0.55 else rnd.choice(kinds)
        s = int(rnd.uniform(10, 26) * scale)
        im = with_alpha(flake_rot(k, s, rnd.uniform(0, 60), rnd.choice(colors)), rnd.uniform(0.55, 0.95))
        paste(out, im, (rnd.uniform(-s, w), rnd.uniform(-s, h)))
    # near
    for _ in range(int(26 * area * density)):
        k = rnd.choice(kinds)
        s = int(rnd.uniform(28, 52) * scale)
        im = with_alpha(flake_rot(k, s, rnd.uniform(0, 60), rnd.choice(colors)), rnd.uniform(0.75, 1.0))
        paste(out, im, (rnd.uniform(-s, w), rnd.uniform(-s, h)))
    if bokeh:
        bl = Image.new("RGBA", (w, h))
        for _ in range(int(7 * area * density) + 1):
            s = int(rnd.uniform(60, 120) * scale)
            im = with_alpha(flake("dust", s), rnd.uniform(0.35, 0.6))
            paste(bl, im, (rnd.uniform(-s, w), rnd.uniform(-s, h)))
        out.alpha_composite(bl.filter(ImageFilter.GaussianBlur(5 * scale)))
    if drift:
        out = out.transform((w, h), Image.AFFINE, (1, drift, -drift * h / 2, 0, 1, 0), resample=Image.BICUBIC)
    return out


def snow_pile(w, h, height, seed=4) -> Image.Image:
    """Snow gathered along the bottom edge, like the app's pile-up effect."""
    rnd = random.Random(seed)
    xs = np.arange(w)
    y = np.zeros(w)
    for _ in range(6):
        y += rnd.uniform(0.2, 1) * np.sin(xs / w * math.pi * rnd.uniform(2, 9) + rnd.uniform(0, 6))
    y = (y - y.min()) / (y.max() - y.min() + 1e-6)
    top = h - height * (0.55 + 0.45 * y)
    yy = np.arange(h)[:, None]
    inside = yy >= top[None, :]
    depth = np.clip((yy - top[None, :]) / height, 0, 1)
    arr = np.zeros((h, w, 4), np.uint8)
    arr[..., 0] = (250 - depth * 30).astype(np.uint8)
    arr[..., 1] = (252 - depth * 18).astype(np.uint8)
    arr[..., 2] = 255
    arr[..., 3] = np.where(inside, 250, 0).astype(np.uint8)
    im = Image.fromarray(arr, "RGBA").filter(ImageFilter.GaussianBlur(1.2))
    d = ImageDraw.Draw(im)
    for _ in range(int(w / 9)):
        x = rnd.uniform(0, w)
        yv = top[int(x) % w] + rnd.uniform(2, height * 0.6)
        rr = rnd.uniform(1, 2.4)
        d.ellipse((x - rr, yv - rr, x + rr, yv + rr), fill=(200, 235, 255, 255))
    return im


# ---------------------------------------------------------------- phone chrome

def status_bar(img, time="9:41", color=WHITE):
    y = int(16 * D)
    draw_text(img, (int(24 * D), y), time, font("semi", int(14 * D)), color, anchor="lm")
    d = ImageDraw.Draw(img)
    x = SW - int(24 * D)
    # battery
    bw, bh = int(22 * D), int(11 * D)
    d.rounded_rectangle((x - bw, y - bh / 2, x, y + bh / 2), radius=int(3 * D), outline=color, width=int(1.3 * D))
    d.rounded_rectangle((x - bw + 3 * D, y - bh / 2 + 3 * D, x - 6 * D, y + bh / 2 - 3 * D), radius=int(1.5 * D), fill=color)
    d.rectangle((x + D, y - 2.5 * D, x + 2.5 * D, y + 2.5 * D), fill=color)
    x -= bw + int(10 * D)
    # signal
    for i in range(4):
        bh2 = (4 + i * 3) * D
        d.rectangle((x - (4 - i) * 4.2 * D, y + 6 * D - bh2, x - (4 - i) * 4.2 * D + 2.8 * D, y + 6 * D), fill=color)
    x -= int(26 * D)
    # wifi
    for i, rr in enumerate((11, 7.5, 4)):
        rr *= D
        d.arc((x - rr, y + 6 * D - rr, x + rr, y + 6 * D + rr), 225, 315, fill=color, width=int(2 * D))
    d.ellipse((x - 1.6 * D, y + 4.4 * D, x + 1.6 * D, y + 7.6 * D), fill=color)


def phone(screen: Image.Image, width: int) -> Image.Image:
    """A generic modern phone frame (no brand) around a screen image."""
    bez = int(width * 0.028)
    sw = width - 2 * bez
    sh = round(screen.height * sw / screen.width)
    h = sh + 2 * bez
    rad = int(width * 0.115)
    body = Image.new("RGBA", (width, h))
    d = ImageDraw.Draw(body)
    d.rounded_rectangle((0, 0, width - 1, h - 1), radius=rad, fill=(14, 18, 28, 255))
    d.rounded_rectangle((1, 1, width - 2, h - 2), radius=rad, outline=(92, 108, 135, 255), width=max(2, width // 260))
    d.rounded_rectangle((bez // 3, bez // 3, width - bez // 3, h - bez // 3), radius=rad - bez // 3, outline=(34, 40, 56, 255), width=max(1, width // 400))
    scr = screen.convert("RGBA").resize((sw, sh), Image.LANCZOS)
    body.paste(scr, (bez, bez), rounded_mask((sw, sh), rad - bez))
    # punch-hole camera
    cr = width * 0.018
    cx, cy = width / 2, bez + width * 0.04
    d.ellipse((cx - cr, cy - cr, cx + cr, cy + cr), fill=(6, 8, 12, 255), outline=(40, 48, 64, 255), width=2)
    # side buttons
    bw = max(3, width // 140)
    d.rounded_rectangle((width - bw, h * 0.22, width + 2, h * 0.30), radius=bw, fill=(60, 70, 90, 255))
    return body


def glow_behind(base, box, color=ICE, alpha=0.45, spread=120):
    x0, y0, x1, y1 = box
    g = Image.new("RGBA", base.size)
    ImageDraw.Draw(g).rounded_rectangle((x0, y0, x1, y1), radius=80, fill=tuple(color) + (int(255 * alpha),))
    base.alpha_composite(g.filter(ImageFilter.GaussianBlur(spread)))


# ---------------------------------------------------------------- scenery

def night_sky(w, h, seed=2, moon=(0.8, 0.29)) -> Image.Image:
    rnd = random.Random(seed)
    im = gradient(w, h, [(0, (6, 12, 34)), (0.45, (20, 38, 82)), (0.8, (46, 78, 128)), (1, (70, 104, 150))])
    d = ImageDraw.Draw(im)
    for _ in range(int(w * h / 9000)):
        x, y = rnd.uniform(0, w), rnd.uniform(0, h * 0.6)
        rr = rnd.uniform(0.6, 2.0)
        d.ellipse((x - rr, y - rr, x + rr, y + rr), fill=(255, 255, 255, rnd.randint(60, 220)))
    if moon:
        mx, my = moon[0] * w, moon[1] * h
        mr = w * 0.07
        im.alpha_composite(radial(w, h, mx, my, mr * 5, (170, 210, 255), 0.35, 1.8))
        d = ImageDraw.Draw(im)
        d.ellipse((mx - mr, my - mr, mx + mr, my + mr), fill=(240, 246, 255, 255))
        d.ellipse((mx - mr * 0.45, my - mr * 0.3, mx - mr * 0.15, my), fill=(214, 226, 244, 255))
        d.ellipse((mx + mr * 0.2, my + mr * 0.25, mx + mr * 0.45, my + mr * 0.5), fill=(220, 230, 246, 255))
    return im


def mountains(w, h, base_y, peaks, color, seed, snowcap=True) -> Image.Image:
    rnd = random.Random(seed)
    im = Image.new("RGBA", (w, h))
    d = ImageDraw.Draw(im)
    pts = [(0, h)]
    xs = np.linspace(-0.1 * w, 1.1 * w, peaks * 2 + 1)
    tops = []
    for i, x in enumerate(xs):
        yv = base_y - (rnd.uniform(0.5, 1.0) * h * 0.16 if i % 2 else rnd.uniform(0, 0.04) * h)
        pts.append((x, yv))
        if i % 2:
            tops.append((x, yv))
    pts.append((w, h))
    d.polygon(pts, fill=color)
    if snowcap:
        for (x, yv) in tops:
            sw_ = h * 0.03
            d.polygon([(x, yv), (x - sw_ * 1.4, yv + sw_ * 1.3), (x - sw_ * 0.4, yv + sw_ * 1.0), (x, yv + sw_ * 1.5),
                       (x + sw_ * 0.5, yv + sw_ * 1.0), (x + sw_ * 1.4, yv + sw_ * 1.3)], fill=(225, 236, 250, 235))
    return im


def pines(w, h, base_y, count, color, seed, hmin=0.05, hmax=0.11) -> Image.Image:
    rnd = random.Random(seed)
    im = Image.new("RGBA", (w, h))
    d = ImageDraw.Draw(im)
    for _ in range(count):
        x = rnd.uniform(0, w)
        th = h * rnd.uniform(hmin, hmax)
        tw = th * 0.42
        yb = base_y + rnd.uniform(-0.01, 0.02) * h
        for k in range(3):
            t0 = yb - th * (k * 0.28)
            d.polygon([(x - tw * (1 - k * 0.22) / 2, t0), (x + tw * (1 - k * 0.22) / 2, t0), (x, t0 - th * 0.55)], fill=color)
            d.polygon([(x - tw * 0.12, t0 - th * 0.45), (x + tw * 0.12, t0 - th * 0.45), (x, t0 - th * 0.55)], fill=(230, 240, 255, 230))
        d.rectangle((x - tw * 0.05, yb, x + tw * 0.05, yb + th * 0.08), fill=color)
    return im


def winter_wallpaper(w, h, seed=3, moon=(0.8, 0.29)) -> Image.Image:
    im = night_sky(w, h, seed, moon)
    im.alpha_composite(mountains(w, h, h * 0.66, 4, (52, 78, 120, 255), seed + 1))
    im.alpha_composite(mountains(w, h, h * 0.74, 5, (30, 50, 86, 255), seed + 2))
    ground = Image.new("RGBA", (w, h))
    gd = ImageDraw.Draw(ground)
    gd.ellipse((-w * 0.4, h * 0.78, w * 1.4, h * 1.4), fill=(196, 214, 238, 255))
    gd.ellipse((-w * 0.2, h * 0.84, w * 1.2, h * 1.5), fill=(222, 234, 248, 255))
    im.alpha_composite(pines(w, h, h * 0.81, 9, (14, 30, 54, 255), seed + 3))
    im.alpha_composite(ground)
    im.alpha_composite(pines(w, h, h * 0.9, 5, (10, 22, 42, 255), seed + 4, 0.08, 0.15))
    # darken the bottom for UI legibility
    im.alpha_composite(gradient(w, h, [(0, (0, 0, 0, 0)), (0.7, (0, 0, 0, 0)), (1, (4, 10, 24, 150))]))
    return im


# ---------------------------------------------------------------- screens

ICON_SPECS = [
    ("Phone", [(52, 211, 153), (16, 150, 110)], "phone"),
    ("Messages", [(96, 165, 250), (37, 99, 235)], "bubble"),
    ("Camera", [(71, 85, 105), (30, 41, 59)], "camera"),
    ("Photos", [(251, 191, 36), (234, 88, 12)], "sun"),
    ("Music", [(244, 114, 182), (190, 24, 93)], "note"),
    ("Maps", [(74, 222, 128), (22, 163, 74)], "pin"),
    ("Weather", [(125, 211, 252), (14, 116, 144)], "cloud"),
    ("Clock", [(148, 163, 184), (51, 65, 85)], "clock"),
    ("Notes", [(253, 224, 71), (202, 138, 4)], "lines"),
    ("Calendar", [(248, 113, 113), (185, 28, 28)], "cal"),
    ("Mail", [(129, 140, 248), (67, 56, 202)], "mail"),
    ("Settings", [(100, 116, 139), (51, 65, 85)], "gear"),
]


def app_icon(spec, size) -> Image.Image:
    _, cols, glyph = spec
    im = gradient(size, size, [(0, cols[0]), (1, cols[1])])
    m = rounded_mask((size, size), int(size * 0.3))
    out = Image.new("RGBA", (size, size))
    out.paste(im, (0, 0), m)
    d = ImageDraw.Draw(out)
    c, s, w = size / 2, size, max(2, size // 16)
    W = (255, 255, 255, 240)
    if glyph == "phone":
        d.arc((s * .28, s * .26, s * .74, s * .74), 100, 250, fill=W, width=w * 2)
    elif glyph == "bubble":
        d.rounded_rectangle((s * .24, s * .28, s * .76, s * .64), radius=s * .14, fill=W)
        d.polygon([(s * .34, s * .6), (s * .3, s * .76), (s * .48, s * .62)], fill=W)
    elif glyph == "camera":
        d.rounded_rectangle((s * .22, s * .34, s * .78, s * .72), radius=s * .08, outline=W, width=w)
        d.ellipse((c - s * .12, s * .41, c + s * .12, s * .65), outline=W, width=w)
    elif glyph == "sun":
        d.ellipse((c - s * .14, c - s * .14, c + s * .14, c + s * .14), fill=W)
        for i in range(8):
            a = math.pi / 4 * i
            d.line([(c + s * .2 * math.cos(a), c + s * .2 * math.sin(a)), (c + s * .29 * math.cos(a), c + s * .29 * math.sin(a))], fill=W, width=w)
    elif glyph == "note":
        d.ellipse((s * .28, s * .6, s * .44, s * .74), fill=W)
        d.line([(s * .43, s * .66), (s * .43, s * .26), (s * .7, s * .22), (s * .7, s * .6)], fill=W, width=w)
        d.ellipse((s * .55, s * .55, s * .71, s * .68), fill=W)
    elif glyph == "pin":
        d.ellipse((c - s * .17, s * .22, c + s * .17, s * .56), fill=W)
        d.polygon([(c - s * .14, s * .48), (c + s * .14, s * .48), (c, s * .78)], fill=W)
        d.ellipse((c - s * .06, s * .33, c + s * .06, s * .45), fill=cols[1])
    elif glyph == "cloud":
        d.ellipse((s * .22, s * .42, s * .5, s * .7), fill=W)
        d.ellipse((s * .38, s * .3, s * .72, s * .64), fill=W)
        d.rounded_rectangle((s * .3, s * .52, s * .8, s * .7), radius=s * .09, fill=W)
    elif glyph == "clock":
        d.ellipse((s * .22, s * .22, s * .78, s * .78), outline=W, width=w)
        d.line([(c, c), (c, s * .32)], fill=W, width=w)
        d.line([(c, c), (s * .64, s * .58)], fill=W, width=w)
    elif glyph == "lines":
        for i in range(4):
            d.line([(s * .28, s * (.32 + i * .12)), (s * (.72 if i < 3 else .55), s * (.32 + i * .12))], fill=W, width=w)
    elif glyph == "cal":
        d.rounded_rectangle((s * .22, s * .26, s * .78, s * .76), radius=s * .07, fill=W)
        d.rectangle((s * .22, s * .26, s * .78, s * .38), fill=(255, 255, 255, 120))
        draw_text(out, (c, s * .58), "21", font("bold", int(s * .26)), cols[1], anchor="mm")
    elif glyph == "mail":
        d.rounded_rectangle((s * .22, s * .32, s * .78, s * .7), radius=s * .05, outline=W, width=w)
        d.line([(s * .24, s * .35), (c, s * .53), (s * .76, s * .35)], fill=W, width=w)
    elif glyph == "gear":
        d.ellipse((c - s * .22, c - s * .22, c + s * .22, c + s * .22), outline=W, width=w * 2)
        for i in range(8):
            a = math.pi / 4 * i
            d.line([(c + s * .22 * math.cos(a), c + s * .22 * math.sin(a)), (c + s * .3 * math.cos(a), c + s * .3 * math.sin(a))], fill=W, width=w * 2)
    return out


def screen_home(seed=11, drift=0.0, pile=True) -> Image.Image:
    im = winter_wallpaper(SW, SH, seed)
    # clock widget
    draw_text(im, (SW / 2, 300), "9:41", font("light", 230), (245, 250, 255), anchor="mm")
    draw_text(im, (SW / 2, 445), "Monday, December 21  ·  -3°C", font("medium", 46), (220, 232, 248), anchor="mm")
    # icon grid
    isz = int(58 * D)
    cols, gap_y = 4, int(100 * D)
    x0 = (SW - cols * isz) / (cols + 1)
    rows_top = SH - int(420 * D)
    lab = font("medium", int(12.5 * D))
    for i, spec in enumerate(ICON_SPECS[3:11]):
        r, cidx = divmod(i, cols)
        x = x0 + cidx * (isz + x0)
        y = rows_top + r * gap_y
        paste(im, app_icon(spec, isz), (x, y))
        draw_text(im, (x + isz / 2, y + isz + 14 * D), spec[0], lab, (245, 248, 255), anchor="mm")
    # dock
    dock_y = SH - int(150 * D)
    dock = Image.new("RGBA", (SW - int(32 * D), int(84 * D)))
    ImageDraw.Draw(dock).rounded_rectangle((0, 0, dock.width - 1, dock.height - 1), radius=int(30 * D), fill=(255, 255, 255, 46))
    paste(im, dock, (16 * D, dock_y))
    for j, spec in enumerate([ICON_SPECS[0], ICON_SPECS[1], ICON_SPECS[2], ICON_SPECS[11]]):
        x = x0 + j * (isz + x0)
        paste(im, app_icon(spec, isz), (x, dock_y + (84 * D - isz) / 2))
    # search pill
    sp_y = SH - int(54 * D)
    ImageDraw.Draw(im).rounded_rectangle((32 * D, sp_y - 22 * D, SW - 32 * D, sp_y + 22 * D), radius=int(22 * D), fill=(255, 255, 255, 60))
    draw_text(im, (56 * D, sp_y), "Search", font("medium", int(15 * D)), (235, 242, 252), anchor="lm")
    status_bar(im)
    im.alpha_composite(snow(SW, SH, seed + 5, 1.0, drift=drift, scale=1.25))
    if pile:
        im.alpha_composite(snow_pile(SW, SH, int(26 * D), seed))
    return im


def screen_chat(seed=21) -> Image.Image:
    im = gradient(SW, SH, [(0, (11, 19, 36)), (1, (17, 28, 48))])
    d = ImageDraw.Draw(im)
    bar_h = int(96 * D)
    d.rectangle((0, 0, SW, bar_h), fill=(20, 32, 54, 255))
    status_bar(im)
    av = int(40 * D)
    ax, ay = int(44 * D), int(50 * D)
    im.alpha_composite(Image.new("RGBA", (1, 1)))
    d.ellipse((ax, ay, ax + av, ay + av), fill=(244, 114, 182, 255))
    draw_text(im, (ax + av / 2, ay + av / 2), "M", font("bold", int(18 * D)), WHITE, anchor="mm")
    draw_text(im, (ax + av + 14 * D, ay + av / 2 - 9 * D), "Mia", font("semi", int(18 * D)), WHITE, anchor="lm")
    draw_text(im, (ax + av + 14 * D, ay + av / 2 + 12 * D), "online", font("regular", int(13 * D)), (110, 231, 183), anchor="lm")
    d.line([(int(16 * D), ay + av / 2), (int(28 * D), ay + av / 2 - 9 * D)], fill=WHITE, width=int(2.4 * D))
    d.line([(int(16 * D), ay + av / 2), (int(28 * D), ay + av / 2 + 9 * D)], fill=WHITE, width=int(2.4 * D))
    msgs = [
        (False, "Is it snowing where you are?"),
        (True, "Not outside... but on my phone it is"),
        (False, "Wait, how?"),
        (True, "Snow Screen. The snow falls over every app, even this chat"),
        (False, "That's so cozy. Sending you a hot chocolate"),
        (True, "Perfect winter evening"),
    ]
    f = font("regular", int(16.5 * D))
    y = bar_h + int(30 * D)
    maxw = int(SW * 0.7)
    for mine, txt in msgs:
        lines = wrap(txt, f, maxw)
        lh = int(23 * D)
        bw = max(text_w(l, f) for l in lines) + int(32 * D)
        bh = lh * len(lines) + int(22 * D)
        x = SW - bw - int(16 * D) if mine else int(16 * D)
        fill = (14, 116, 144, 255) if mine else (31, 42, 61, 255)
        d.rounded_rectangle((x, y, x + bw, y + bh), radius=int(18 * D), fill=fill)
        for i, l in enumerate(lines):
            draw_text(im, (x + 16 * D, y + 11 * D + i * lh), l, f, (240, 248, 255))
        y += bh + int(14 * D)
    # input bar
    iy = SH - int(80 * D)
    d.rounded_rectangle((16 * D, iy, SW - 76 * D, iy + 50 * D), radius=int(25 * D), fill=(31, 42, 61, 255))
    draw_text(im, (36 * D, iy + 25 * D), "Message", font("regular", int(16 * D)), (120, 135, 160), anchor="lm")
    d.ellipse((SW - 66 * D, iy, SW - 16 * D, iy + 50 * D), fill=ICE + (255,))
    d.polygon([(SW - 50 * D, iy + 15 * D), (SW - 50 * D, iy + 35 * D), (SW - 30 * D, iy + 25 * D)], fill=WHITE)
    im.alpha_composite(snow(SW, SH, seed, 1.0, scale=1.25))
    im.alpha_composite(snow_pile(SW, SH, int(24 * D), seed))
    return im


def screen_lock(seed=31) -> Image.Image:
    im = winter_wallpaper(SW, SH, seed, moon=(0.78, 0.5))
    status_bar(im, time="")
    # lock glyph
    d = ImageDraw.Draw(im)
    lx, ly = SW / 2, int(70 * D)
    d.rounded_rectangle((lx - 9 * D, ly, lx + 9 * D, ly + 14 * D), radius=int(3 * D), fill=WHITE)
    d.arc((lx - 6 * D, ly - 9 * D, lx + 6 * D, ly + 4 * D), 180, 360, fill=WHITE, width=int(2.4 * D))
    draw_text(im, (SW / 2, 520), "21:47", font("light", 300), (245, 250, 255), anchor="mm")
    draw_text(im, (SW / 2, 700), "Monday, December 21", font("medium", 52), (225, 236, 250), anchor="mm")
    # notification card
    nx0, ny0 = 40 * D, 300 * D
    card = Image.new("RGBA", (int(SW - 80 * D), int(72 * D)))
    ImageDraw.Draw(card).rounded_rectangle((0, 0, card.width - 1, card.height - 1), radius=int(22 * D), fill=(255, 255, 255, 52))
    paste(im, card, (nx0, ny0))
    paste(im, flake("dendrite", int(30 * D), ICE_LIGHT), (nx0 + 16 * D, ny0 + 21 * D))
    draw_text(im, (nx0 + 58 * D, ny0 + 25 * D), "Snow Screen", font("semi", int(14 * D)), WHITE, anchor="lm")
    draw_text(im, (nx0 + 58 * D, ny0 + 47 * D), "Live wallpaper: snow on your lock screen", font("regular", int(13 * D)), (225, 235, 248), anchor="lm")
    # bottom shortcuts
    for cx in (60 * D, SW - 60 * D):
        d.ellipse((cx - 26 * D, SH - 96 * D, cx + 26 * D, SH - 44 * D), fill=(255, 255, 255, 50))
    fx = 60 * D
    d.rounded_rectangle((fx - 6 * D, SH - 78 * D, fx + 6 * D, SH - 58 * D), radius=int(2 * D), fill=WHITE)
    d.polygon([(fx - 9 * D, SH - 82 * D), (fx + 9 * D, SH - 82 * D), (fx + 6 * D, SH - 76 * D), (fx - 6 * D, SH - 76 * D)], fill=WHITE)
    cx = SW - 60 * D
    d.rounded_rectangle((cx - 13 * D, SH - 79 * D, cx + 13 * D, SH - 60 * D), radius=int(3 * D), outline=WHITE, width=int(2 * D))
    d.ellipse((cx - 5 * D, SH - 75 * D, cx + 5 * D, SH - 65 * D), outline=WHITE, width=int(2 * D))
    im.alpha_composite(snow(SW, SH, seed + 2, 1.1, scale=1.3))
    return im


def m3_switch(img, x, y, on=True, accent=ICE):
    d = ImageDraw.Draw(img)
    w, h = 52 * D, 32 * D
    if on:
        d.rounded_rectangle((x, y, x + w, y + h), radius=int(h / 2), fill=accent + (255,))
        r = 12 * D
        d.ellipse((x + w - 4 * D - 2 * r, y + h / 2 - r, x + w - 4 * D, y + h / 2 + r), fill=WHITE)
    else:
        d.rounded_rectangle((x, y, x + w, y + h), radius=int(h / 2), fill=(30, 41, 59, 255), outline=MUTED, width=int(2 * D))
        r = 8 * D
        d.ellipse((x + 8 * D, y + h / 2 - r, x + 8 * D + 2 * r, y + h / 2 + r), fill=MUTED)


def card(img, x, y, w, h):
    c = Image.new("RGBA", (int(w), int(h)))
    ImageDraw.Draw(c).rounded_rectangle((0, 0, c.width - 1, c.height - 1), radius=int(20 * D), fill=CARD, outline=CARD_BORDER, width=int(D))
    paste(img, c, (x, y))


def app_background(seed) -> Image.Image:
    im = gradient(SW, SH, [(0, BG_TOP), (0.5, BG_MID), (1, BG_BOTTOM)])
    status_bar(im)
    return im


def header(im, y, running):
    pad = 20 * D
    draw_text(im, (pad, y), "Snow Screen", font("xbold", int(28 * D)), WHITE)
    draw_text(im, (pad, y + 40 * D), "Let it snow on your screen", font("regular", int(14 * D)), MUTED)
    d = ImageDraw.Draw(im)
    sc, sx = (105, 240, 174) if running else MUTED, SW - pad
    label = "ON" if running else "OFF"
    lf = font("bold", int(12 * D))
    pw = text_w(label, lf) + 38 * D
    cy = y + 26 * D
    d.rounded_rectangle((sx - pw, cy - 15 * D, sx, cy + 15 * D), radius=int(15 * D), fill=sc + (38,), outline=sc + (128,), width=int(D))
    d.ellipse((sx - pw + 12 * D, cy - 4 * D, sx - pw + 20 * D, cy + 4 * D), fill=sc)
    draw_text(im, (sx - pw + 26 * D, cy), label, lf, sc, anchor="lm")
    # rate and share
    for col, cx in (((255, 213, 79), sx - pw - 28 * D), (ICE_LIGHT, sx - pw - 76 * D)):
        d.ellipse((cx - 20 * D, cy - 20 * D, cx + 20 * D, cy + 20 * D), fill=col + (38,), outline=col + (128,), width=int(D))
    draw_text(im, (sx - pw - 28 * D, cy), "★", ImageFont.truetype("DejaVuSans.ttf", int(18 * D)), (255, 213, 79), anchor="mm")
    cx = sx - pw - 76 * D
    for a, b in (((cx - 6 * D, cy), (cx + 5 * D, cy - 6 * D)), ((cx - 6 * D, cy), (cx + 5 * D, cy + 6 * D))):
        d.line([a, b], fill=ICE_LIGHT, width=int(1.6 * D))
    for p in ((cx - 6 * D, cy), (cx + 5 * D, cy - 6 * D), (cx + 5 * D, cy + 6 * D)):
        d.ellipse((p[0] - 2.6 * D, p[1] - 2.6 * D, p[0] + 2.6 * D, p[1] + 2.6 * D), fill=ICE_LIGHT)


def start_button(im, y, running):
    pad = 20 * D
    w, h = SW - 2 * pad, 68 * D
    if running:
        g = gradient(int(w), int(h), [(0, (229, 57, 53)), (0.5, (255, 138, 128)), (1, (229, 57, 53))], horizontal=True)
        emo, label, tc = "🛑", "STOP SNOW EFFECT", WHITE
    else:
        g = gradient(int(w), int(h), [(0, ICE), (0.45, (255, 255, 255)), (1, ICE)], horizontal=True)
        emo, label, tc = "❄️", "START SNOW EFFECT", BG_TOP
    b = Image.new("RGBA", g.size)
    b.paste(g, (0, 0), rounded_mask(g.size, int(24 * D)))
    paste(im, b, (pad, y))
    lf = font("xbold", int(20 * D))
    e = emoji(emo, int(28 * D))
    total = e.width + 12 * D + text_w(label, lf)
    x = SW / 2 - total / 2
    paste(im, e, (x, y + h / 2 - e.height / 2))
    draw_text(im, (x + e.width + 12 * D, y + h / 2), label, lf, tc, anchor="lm")


def shape_row(im, x, y, w, kind, title, subtitle, color=(255, 255, 255)):
    d = ImageDraw.Draw(im)
    cr = 18 * D
    cy = y + 24 * D
    bd = ICE + (51,) if color == (255, 255, 255) else (51, 65, 85, 140)
    d.ellipse((x, cy - cr, x + 2 * cr, cy + cr), fill=bd, outline=(71, 85, 105, 128), width=int(D))
    f = flake(kind, int(26 * D), color)
    paste(im, f, (x + cr - f.width / 2, cy - f.height / 2))
    draw_text(im, (x + 2 * cr + 12 * D, cy - 10 * D), title, font("medium", int(16 * D)), ON_SURFACE, anchor="lm")
    draw_text(im, (x + 2 * cr + 12 * D, cy + 11 * D), subtitle, font("regular", int(12 * D)), MUTED, anchor="lm")
    sx = x + w - 52 * D
    m3_switch(im, sx, cy - 16 * D)
    bx = sx - 10 * D - 28 * D
    d.ellipse((bx, cy - 14 * D, bx + 28 * D, cy + 14 * D), fill=color + (255,), outline=MUTED, width=int(1.5 * D))


SHAPES = [
    ("natural", "Natural Snowfall", "Organic flakes, swirl & subtle bokeh"),
    ("dendrite", "Stellar Dendrite", "6-Ray fern crystal"),
    ("hexagon", "Hexagonal Plate", "Geometric crystal star"),
    ("star8", "8-Point Crystal Star", "Sharp intersecting needles"),
    ("cluster", "Fluffy Cluster", "Crystal bead cluster"),
    ("diamond", "Diamond Tip Crystal", "6-Ray diamond points"),
    ("star12", "12-Point Radiant Star", "Alternating long/short rays"),
    ("cross", "Cross Ice Crystal", "Cross needle with dots"),
    ("dust", "Soft Snow Dust", "Soft glowing snow particle"),
]


def shapes_card(im, y, colors=None):
    pad = 20 * D
    w = SW - 2 * pad
    rows = len(SHAPES)
    h = 20 * D + 30 * D + rows * 64 * D + 10 * D
    card(im, pad, y, w, h)
    draw_text(im, (pad + 20 * D, y + 20 * D), "Snowflake Shapes", font("bold", int(16 * D)), ON_SURFACE)
    yy = y + 58 * D
    d = ImageDraw.Draw(im)
    for i, (k, t, s) in enumerate(SHAPES):
        col = colors[i] if colors else (255, 255, 255)
        shape_row(im, pad + 20 * D, yy, w - 40 * D, k, t, s, col)
        yy += 56 * D
        if i < rows - 1:
            d.line([(pad + 20 * D, yy), (pad + w - 20 * D, yy)], fill=CARD_BORDER, width=int(D))
        yy += 8 * D
    return y + h


def screen_app(seed=41) -> Image.Image:
    im = app_background(seed)
    pad = 20 * D
    y = 52 * D
    header(im, y, running=False)
    y += 78 * D
    start_button(im, y, running=False)
    y += 68 * D + 12 * D
    # how to use / language
    lf = font("semi", int(14 * D))
    e1, e2 = emoji("❔", int(16 * D)), emoji("🌐", int(16 * D))
    t1, t2 = "How to use", "English"
    w1 = e1.width + 6 * D + text_w(t1, lf)
    w2 = e2.width + 6 * D + text_w(t2, lf)
    gap = 36 * D
    x = SW / 2 - (w1 + gap + w2) / 2
    for e, t, w_ in ((e1, t1, w1), (e2, t2, w2)):
        paste(im, e, (x, y + 20 * D - e.height / 2))
        draw_text(im, (x + e.width + 6 * D, y + 20 * D), t, lf, ICE_LIGHT, anchor="lm")
        x += w_ + gap
    y += 40 * D + 16 * D
    # presets
    draw_text(im, (pad, y), "Weather Presets", font("bold", int(14 * D)), ICE_LIGHT)
    y += 28 * D
    cw = (SW - 2 * pad - 16 * D) / 3
    d = ImageDraw.Draw(im)
    for i, name in enumerate(["Gentle", "Blizzard", "Magical"]):
        x0 = pad + i * (cw + 8 * D)
        sel = i == 0
        d.rounded_rectangle((x0, y, x0 + cw, y + 34 * D), radius=int(12 * D), fill=(ICE + (255,)) if sel else CARD,
                            outline=None if sel else CARD_BORDER, width=int(D))
        label = ("✓ " if sel else "") + name
        draw_text(im, (x0 + cw / 2, y + 17 * D), label, font("medium", int(14 * D)), WHITE if sel else ON_SURFACE, anchor="mm")
    y += 34 * D + 16 * D
    # guard card (allowed)
    card(im, pad, y, SW - 2 * pad, 82 * D)
    paste(im, emoji("🛡️", int(24 * D)), (pad + 18 * D, y + 29 * D))
    tf = font("semi", int(16 * D))
    draw_text(im, (pad + 56 * D, y + 28 * D), "Google Screens Guard", tf, ON_SURFACE, anchor="lm")
    bx = pad + 56 * D + text_w("Google Screens Guard", tf) + 8 * D
    bf = font("bold", int(11 * D))
    d.rounded_rectangle((bx, y + 19 * D, bx + text_w("Allowed", bf) + 16 * D, y + 37 * D), radius=int(8 * D), fill=(16, 185, 129, 51))
    draw_text(im, (bx + 8 * D, y + 28 * D), "Allowed", bf, (110, 231, 183), anchor="lm")
    draw_text(im, (pad + 56 * D, y + 52 * D), "Auto-hides snow on protected Google", font("regular", int(12 * D)), MUTED, anchor="lm")
    draw_text(im, (pad + 56 * D, y + 67 * D), "& system screens", font("regular", int(12 * D)), MUTED, anchor="lm")
    m3_switch(im, SW - pad - 18 * D - 52 * D, y + 25 * D)
    y += 82 * D + 16 * D
    # live wallpaper card
    ch = 178 * D
    card(im, pad, y, SW - 2 * pad, ch)
    e = emoji("🖼️", int(18 * D))
    paste(im, e, (pad + 20 * D, y + 20 * D))
    draw_text(im, (pad + 20 * D + e.width + 6 * D, y + 20 * D + e.height / 2), "Live wallpaper", font("bold", int(16 * D)), ON_SURFACE, anchor="lm")
    sub = wrap("Snow on your home and lock screen, even with the overlay off. Pro adds your shapes, colors and 3D.", font("regular", int(12 * D)), int(SW - 2 * pad - 40 * D))
    for i, l in enumerate(sub):
        draw_text(im, (pad + 20 * D, y + 52 * D + i * 17 * D), l, font("regular", int(12 * D)), MUTED)
    by = y + 52 * D + len(sub) * 17 * D + 10 * D
    d.rounded_rectangle((pad + 20 * D, by, SW - pad - 20 * D, by + 40 * D), radius=int(12 * D), fill=ICE + (255,))
    draw_text(im, (SW / 2, by + 20 * D), "Set snow wallpaper", font("bold", int(14 * D)), WHITE, anchor="mm")
    lk = emoji("🔒", int(14 * D))
    ptxt = "Choose background photo"
    pf = font("medium", int(14 * D))
    pw = lk.width + 6 * D + text_w(ptxt, pf)
    px = SW / 2 - pw / 2
    paste(im, lk, (px, by + 60 * D - lk.height / 2))
    draw_text(im, (px + lk.width + 6 * D, by + 60 * D), ptxt, pf, ICE_LIGHT, anchor="lm")
    y += ch + 16 * D
    shapes_card(im, y)
    return im


def screen_shapes(seed=51) -> Image.Image:
    im = app_background(seed)
    colors = [(255, 255, 255), ICE_LIGHT, (255, 255, 255), (179, 157, 219), (255, 255, 255),
              (128, 222, 234), (255, 255, 255), (255, 205, 210), (255, 255, 255)]
    y = shapes_card(im, 60 * D, colors)
    # top of the physics card below
    pad = 20 * D
    card(im, pad, y + 16 * D, SW - 2 * pad, 300 * D)
    draw_text(im, (pad + 20 * D, y + 36 * D), "Physics & Smart Toggles", font("bold", int(16 * D)), ON_SURFACE)
    rows = [("Tilt Sensor Wind", "Tilt phone to blow snow sideways"), ("Random Wind Gusts", "Periodic gusts blowing snow dynamically"),
            ("Natural Crystal Flakes", "Organic crystal textures & natural wind swirl")]
    yy = y + 76 * D
    d = ImageDraw.Draw(im)
    for i, (t, s) in enumerate(rows):
        draw_text(im, (pad + 20 * D, yy + 4 * D), t, font("medium", int(16 * D)), ON_SURFACE)
        draw_text(im, (pad + 20 * D, yy + 28 * D), s, font("regular", int(12 * D)), MUTED)
        m3_switch(im, SW - pad - 20 * D - 52 * D, yy + 6 * D)
        yy += 56 * D
        d.line([(pad + 20 * D, yy), (SW - pad - 20 * D, yy)], fill=CARD_BORDER, width=int(D))
        yy += 8 * D
    im.alpha_composite(snow(SW, SH, seed, 0.55, colors=[(255, 255, 255), ICE_LIGHT, (179, 157, 219)], scale=1.2))
    return im


# ---------------------------------------------------------------- compositions

def store_background(w, h, seed, accent_pos=(0.5, 0.62)) -> Image.Image:
    im = gradient(w, h, [(0, (5, 10, 28)), (0.55, (16, 30, 64)), (1, (30, 52, 92))])
    im.alpha_composite(radial(w, h, w * accent_pos[0], h * accent_pos[1], w * 0.75, (0, 188, 212), 0.28, 1.6))
    im.alpha_composite(radial(w, h, w * 0.1, h * 0.05, w * 0.6, (120, 90, 220), 0.16, 1.8))
    return im


def caption(im, title, sub, top=96, max_w=None):
    w = im.width
    max_w = max_w or int(w * 0.88)
    tf = font("display", 84)
    if text_w(title, tf) > max_w and text_w(title, font("display", 76)) <= max_w:
        tf = font("display", 76)
    lines = balanced(title, tf, max_w)
    y = top
    for l in lines:
        # soft glow
        g = Image.new("RGBA", im.size)
        draw_text(g, (w / 2, y), l, tf, (128, 216, 255, 170), anchor="ma")
        im.alpha_composite(g.filter(ImageFilter.GaussianBlur(14)))
        draw_text(im, (w / 2, y), l, tf, WHITE, anchor="ma")
        y += 96
    sf = font("medium", 42)
    for l in balanced(sub, sf, max_w):
        draw_text(im, (w / 2, y + 14), l, sf, (165, 225, 255), anchor="ma")
        y += 52
    return y + 14


SHOTS = [
    ("home", "Let it snow on your screen", "Over your home screen, status bar and apps, with snow piling up"),
    ("chat", "Snow over every app", "Keep chatting, browsing and playing while it snows"),
    ("shapes", "9 snowflake shapes", "Natural snow, ice crystals and soft dust, in your colors with Pro"),
    ("tilt", "Tilt your phone, the snow follows", "Tilt sensor wind, random gusts and a 3D crystal effect"),
    ("lock", "Snow on your lock screen", "A snow live wallpaper for your home and lock screen"),
    ("app", "One tap to start", "Gentle, Blizzard or Magical, in 24 languages"),
]


def raw_or(shot_id, builder):
    p = os.path.join(PLAY_DIR, "raw", f"{shot_id}.png")
    if os.path.exists(p):
        return Image.open(p).convert("RGBA")
    return builder()


def make_screenshot(idx, shot_id, title, sub, W=1080, H=1920) -> Image.Image:
    im = store_background(W, H, idx)
    bg_snow = snow(W, H, 100 + idx, 0.7, scale=1.0)
    fade = gradient(W, H, [(0, (0, 0, 0, 90)), (0.22, (0, 0, 0, 110)), (0.3, (0, 0, 0, 255)), (1, (0, 0, 0, 255))]).getchannel("A")
    bg_snow.putalpha(Image.fromarray((np.asarray(bg_snow.getchannel("A"), np.float32) * np.asarray(fade, np.float32) / 255).astype(np.uint8)))
    im.alpha_composite(bg_snow)
    y = caption(im, title, sub)
    builders = {
        "home": lambda: screen_home(11),
        "chat": lambda: screen_chat(21),
        "shapes": lambda: screen_shapes(51),
        "tilt": lambda: screen_home(61, drift=-0.22, pile=False),
        "lock": lambda: screen_lock(31),
        "app": lambda: screen_app(41),
    }
    scr = raw_or(shot_id, builders[shot_id])
    top = y + 40
    pw = int(min(860, (H - top - 36) / (scr.height / scr.width) * 1.0))
    ph = phone(scr, pw)
    if shot_id == "tilt":
        ph = ph.rotate(9, resample=Image.BICUBIC, expand=True)
        x = (W - ph.width) / 2
        glow_behind(im, (x + 60, top + 40, x + ph.width - 60, top + ph.height), ICE, 0.5, 90)
        paste(im, ph, (x, top - 30))
        # motion hint arrows
        d = ImageDraw.Draw(im)
        for k, yy in enumerate((top + 260, top + 360)):
            x0 = 70 - k * 10
            d.line([(x0, yy), (x0 + 70, yy)], fill=(165, 225, 255, 220), width=8)
            d.polygon([(x0 - 22, yy), (x0 + 6, yy - 16), (x0 + 6, yy + 16)], fill=(165, 225, 255, 220))
    else:
        x = (W - pw) / 2
        glow_behind(im, (x + 40, top + 40, x + pw - 40, top + ph.height), ICE, 0.42, 90)
        paste(im, ph, (x, top))
    if shot_id == "shapes":
        # a few big crystals floating around the phone
        for k, (kk, s, px, py) in enumerate([("dendrite", 170, 30, top + 120), ("hexagon", 130, W - 160, top + 40),
                                              ("star12", 120, W - 150, top + 640), ("diamond", 150, 20, top + 820)]):
            paste(im, flake(kk, s, (220, 242, 255)), (px, py))
    # near-camera bokeh flakes in front of the phone for depth
    rnd = random.Random(500 + idx)
    front = Image.new("RGBA", (W, H))
    for _ in range(7):
        s = rnd.randint(30, 60)
        paste(front, with_alpha(flake(rnd.choice(KINDS[1:8]), s), rnd.uniform(0.6, 0.9)), (rnd.uniform(0, W - s), rnd.uniform(top, H - s)))
    im.alpha_composite(front)
    return im.convert("RGB")


def make_feature_graphic(W=1024, H=500) -> Image.Image:
    im = gradient(W, H, [(0, (4, 9, 26)), (0.6, (14, 28, 62)), (1, (26, 48, 90))])
    im.alpha_composite(radial(W, H, W * 0.74, H * 0.55, W * 0.55, (0, 188, 212), 0.33, 1.5))
    im.alpha_composite(radial(W, H, W * 0.18, H * 0.2, W * 0.45, (110, 90, 220), 0.18, 1.8))
    im.alpha_composite(mountains(W, H, H * 0.97, 6, (20, 38, 72, 255), 7))
    im.alpha_composite(snow(W, H, 9, 1.1, scale=0.75))
    # phone with the home screen, tilted slightly, on the right
    scr = raw_or("home", lambda: screen_home(11))
    ph = phone(scr, 250).rotate(-8, resample=Image.BICUBIC, expand=True)
    px, py = W - ph.width - 70, 34
    glow_behind(im, (px + 30, py + 30, px + ph.width - 30, py + ph.height - 10), ICE, 0.55, 55)
    paste(im, ph, (px, py))
    # big glowing crystal behind the title
    big = flake("dendrite", 300, (150, 225, 255))
    paste(im, with_alpha(big, 0.22), (-60, H - 290))
    # title
    tf = font("display", 92)
    g = Image.new("RGBA", (W, H))
    draw_text(g, (64, 118), "Snow Screen", tf, (128, 216, 255, 190))
    im.alpha_composite(g.filter(ImageFilter.GaussianBlur(16)))
    draw_text(im, (64, 118), "Snow Screen", tf, WHITE)
    draw_text(im, (68, 240), "Real falling snow on your phone", font("semi", 36), (165, 225, 255))
    # chips
    cf = font("semi", 21)
    x, y = 68, 318
    for t in ("Over every app", "Lock screen wallpaper", "9 snowflake shapes"):
        tw = text_w(t, cf) + 36
        if x + tw > 600:
            x, y = 68, y + 56
        chip = Image.new("RGBA", (tw, 44))
        ImageDraw.Draw(chip).rounded_rectangle((0, 0, tw - 1, 43), radius=22, fill=(0, 188, 212, 46), outline=(128, 216, 255, 150), width=2)
        paste(im, chip, (x, y))
        draw_text(im, (x + tw / 2, y + 22), t, cf, (224, 247, 250), anchor="mm")
        x += tw + 12
    im.alpha_composite(snow_pile(W, H, 30, 3))
    # foreground bokeh
    rnd = random.Random(77)
    for _ in range(6):
        s = rnd.randint(22, 44)
        paste(im, with_alpha(flake(rnd.choice(KINDS[1:8]), s), 0.85), (rnd.uniform(0, W - s), rnd.uniform(0, H - s)))
    return im.convert("RGB")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", default=PLAY_DIR)
    ap.add_argument("--only", default="", help="comma list: feature,home,chat,shapes,tilt,lock,app")
    a = ap.parse_args()
    only = set(filter(None, a.only.split(",")))
    os.makedirs(os.path.join(a.out, "screenshots"), exist_ok=True)
    if not only or "feature" in only:
        p = os.path.join(a.out, "feature-graphic-1024x500.png")
        make_feature_graphic().save(p, optimize=True)
        print("wrote", p)
    for i, (sid, t, s) in enumerate(SHOTS, 1):
        if only and sid not in only:
            continue
        p = os.path.join(a.out, "screenshots", f"{i:02d}-{sid}-1080x1920.png")
        make_screenshot(i, sid, t, s).save(p, optimize=True)
        print("wrote", p)


if __name__ == "__main__":
    main()
