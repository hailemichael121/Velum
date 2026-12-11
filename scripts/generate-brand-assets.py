#!/usr/bin/env python3
"""Generate Velum launcher icons, splash screens and web icons from resources/icon.png."""

from __future__ import annotations

import json
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "resources" / "icon.png"
PUBLIC = ROOT / "public"
ANDROID_RES = ROOT / "android" / "app" / "src" / "main" / "res"

BACKGROUND = (233, 235, 238)
WHITE = (255, 255, 255, 255)

MIPMAP_DP = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
SPLASH_DP = {
    "mdpi": (320, 480),
    "hdpi": (480, 800),
    "xhdpi": (720, 1280),
    "xxhdpi": (960, 1600),
    "xxxhdpi": (1280, 1920),
}


def resample() -> Image.Resampling:
    return getattr(Image, "Resampling", Image).LANCZOS


def load_logo() -> Image.Image:
    image = Image.open(SOURCE).convert("RGB")
    gray = image.convert("L")
    mask = gray.point(lambda value: 255 if value < 245 else 0)
    box = mask.getbbox()
    logo = image.crop(box) if box else image
    logo = logo.convert("RGBA")
    pixels = logo.load()
    width, height = logo.size
    for y in range(height):
        for x in range(width):
            r, g, b, _ = pixels[x, y]
            if r > 247 and g > 247 and b > 247:
                pixels[x, y] = (r, g, b, 0)
    return logo


def load_mark() -> Image.Image:
    """Crop the V mark and knock out the connected background for use inside the UI."""
    from collections import deque

    image = Image.open(SOURCE).convert("RGBA")
    gray = image.convert("L")
    mask = gray.point(lambda value: 255 if value < 245 else 0)
    box = mask.getbbox()
    mark = image.crop(box) if box else image
    width, height = mark.size
    pixels = mark.load()
    levels = mark.convert("L").load()
    background = bytearray(width * height)
    queue: deque[tuple[int, int]] = deque()

    def seed(x: int, y: int) -> None:
        if levels[x, y] > 238 and not background[y * width + x]:
            background[y * width + x] = 1
            queue.append((x, y))

    for x in range(width):
        seed(x, 0)
        seed(x, height - 1)
    for y in range(height):
        seed(0, y)
        seed(width - 1, y)

    while queue:
        x, y = queue.popleft()
        for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if 0 <= nx < width and 0 <= ny < height:
                seed(nx, ny)

    for y in range(height):
        for x in range(width):
            if background[y * width + x]:
                r, g, b, _ = pixels[x, y]
                pixels[x, y] = (r, g, b, 0)

    pad = round(max(width, height) * 0.05)
    out = Image.new("RGBA", (width + pad * 2, height + pad * 2), (0, 0, 0, 0))
    out.alpha_composite(mark, (pad, pad))
    return out


def rounded_mask(size: int, radius: int) -> Image.Image:
    scale = 4
    mask = Image.new("L", (size * scale, size * scale), 0)
    draw = ImageDraw.Draw(mask)
    draw.rounded_rectangle(
        (0, 0, size * scale - 1, size * scale - 1),
        radius=radius * scale,
        fill=255,
    )
    return mask.resize((size, size), resample())


def circle_mask(size: int) -> Image.Image:
    scale = 4
    mask = Image.new("L", (size * scale, size * scale), 0)
    draw = ImageDraw.Draw(mask)
    draw.ellipse((0, 0, size * scale - 1, size * scale - 1), fill=255)
    return mask.resize((size, size), resample())


def fit(logo: Image.Image, width: int) -> Image.Image:
    ratio = width / logo.width
    return logo.resize((max(1, round(logo.width * ratio)), max(1, round(logo.height * ratio))), resample())


def square_icon(logo: Image.Image, size: int, circular: bool = False) -> Image.Image:
    tile = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    inner = Image.new("RGBA", (size, size), WHITE)
    mask = circle_mask(size) if circular else rounded_mask(size, max(2, round(size * 0.22)))
    tile.paste(inner, (0, 0), mask)
    mark = fit(logo, round(size * 0.62))
    x = (size - mark.width) // 2
    y = (size - mark.height) // 2
    tile.alpha_composite(mark, (x, y))
    return tile


def adaptive_foreground(logo: Image.Image, size: int) -> Image.Image:
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    mark = fit(logo, round(size * 0.60))
    x = (size - mark.width) // 2
    y = (size - mark.height) // 2
    canvas.alpha_composite(mark, (x, y))
    return canvas


def splash_image(logo: Image.Image, width: int, height: int) -> Image.Image:
    canvas = Image.new("RGB", (width, height), BACKGROUND)
    side = round(min(width, height) * 0.34)
    tile = square_icon(logo, side)

    shadow = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    shadow_draw = ImageDraw.Draw(shadow)
    left = (width - side) // 2
    top = (height - side) // 2
    blur = max(8, side // 18)
    shadow_draw.rounded_rectangle(
        (left + blur // 2, top + blur // 2, left + side + blur // 2, top + side + blur // 2),
        radius=max(2, round(side * 0.22)),
        fill=(30, 36, 46, 42),
    )
    shadow = shadow.filter(ImageFilter.GaussianBlur(blur))
    canvas = Image.alpha_composite(canvas.convert("RGBA"), shadow)
    canvas.alpha_composite(tile, (left, top))
    return canvas.convert("RGB")


def write_android(logo: Image.Image) -> None:
    if not ANDROID_RES.exists():
        print("android/ not found — run `npm run cap:add:android` first. Skipping native assets.")
        return

    for density, factor in MIPMAP_DP.items():
        folder = ANDROID_RES / f"mipmap-{density}"
        folder.mkdir(parents=True, exist_ok=True)
        size = round(48 * factor)
        square_icon(logo, size).save(folder / "ic_launcher.png")
        square_icon(logo, size, circular=True).save(folder / "ic_launcher_round.png")
        adaptive_foreground(logo, round(108 * factor)).save(folder / "ic_launcher_foreground.png")

    anydpi = ANDROID_RES / "mipmap-anydpi-v26"
    anydpi.mkdir(parents=True, exist_ok=True)
    for name in ("ic_launcher.xml", "ic_launcher_round.xml"):
        (anydpi / name).write_text(
            '<?xml version="1.0" encoding="utf-8"?>\n'
            '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
            '    <background android:drawable="@color/ic_launcher_background" />\n'
            '    <foreground android:drawable="@mipmap/ic_launcher_foreground" />\n'
            "</adaptive-icon>\n"
        )

    values = ANDROID_RES / "values"
    values.mkdir(parents=True, exist_ok=True)
    (values / "ic_launcher_background.xml").write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<resources>\n"
        '    <color name="ic_launcher_background">#FFFFFF</color>\n'
        "</resources>\n"
    )

    (ANDROID_RES / "drawable").mkdir(parents=True, exist_ok=True)
    splash_image(logo, 1280, 1920).save(ANDROID_RES / "drawable" / "splash.png")
    for density, (width, height) in SPLASH_DP.items():
        portrait = ANDROID_RES / f"drawable-port-{density}"
        landscape = ANDROID_RES / f"drawable-land-{density}"
        portrait.mkdir(parents=True, exist_ok=True)
        landscape.mkdir(parents=True, exist_ok=True)
        splash_image(logo, width, height).save(portrait / "splash.png")
        splash_image(logo, height, width).save(landscape / "splash.png")

    print("Android launcher icons and splash screens written.")


def write_web(logo: Image.Image) -> None:
    PUBLIC.mkdir(parents=True, exist_ok=True)
    square_icon(logo, 512).save(PUBLIC / "icon-512.png")
    square_icon(logo, 192).save(PUBLIC / "icon-192.png")
    square_icon(logo, 180).save(PUBLIC / "apple-touch-icon.png")
    square_icon(logo, 32).save(PUBLIC / "favicon-32.png")

    mark = load_mark()
    mark_width = 384
    mark.resize(
        (mark_width, round(mark_width * mark.height / mark.width)),
        resample(),
    ).save(PUBLIC / "velum-logo.png", optimize=True)

    manifest = {
        "name": "Velum",
        "short_name": "Velum",
        "description": "A calm daily to-do list with a built-in assistant.",
        "start_url": "/",
        "display": "standalone",
        "background_color": "#E9EBEE",
        "theme_color": "#E9EBEE",
        "icons": [
            {"src": "/icon-192.png", "sizes": "192x192", "type": "image/png"},
            {"src": "/icon-512.png", "sizes": "512x512", "type": "image/png", "purpose": "any maskable"},
        ],
    }
    (PUBLIC / "manifest.webmanifest").write_text(json.dumps(manifest, indent=2) + "\n")
    print("Web icons and manifest written.")


def main() -> None:
    if not SOURCE.exists():
        raise SystemExit(f"Missing source image: {SOURCE}")
    logo = load_logo()
    write_web(logo)
    write_android(logo)


if __name__ == "__main__":
    main()
