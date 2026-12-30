"""Draws the toolbar icons: a day band that is stopped. Run once after a design change; needs Pillow."""
from pathlib import Path
from PIL import Image, ImageDraw

OUT = Path(__file__).parent.parent / "public" / "icons"
LOOKS = {
    "on": {"tile": "#0E3A40", "used": "#EDA420", "stop": "#E9EFF0", "rest": "#3B6B72"},
    "off": {"tile": "#8A9B9E", "used": "#C9D3D5", "stop": "#FFFFFF", "rest": "#A9B7B9"},
}
SCALE = 16


def draw(look: dict[str, str], size: int) -> Image.Image:
    unit = size * SCALE / 16
    image = Image.new("RGBA", (size * SCALE, size * SCALE))
    pen = ImageDraw.Draw(image)
    box = lambda x0, y0, x1, y1: (x0 * unit, y0 * unit, x1 * unit - 1, y1 * unit - 1)
    pen.rounded_rectangle(box(0, 0, 16, 16), radius=3.5 * unit, fill=look["tile"])
    pen.rectangle(box(2, 6, 9, 10), fill=look["used"])
    pen.rectangle(box(11, 6, 14, 10), fill=look["rest"])
    pen.rectangle(box(9, 3, 11, 13), fill=look["stop"])
    return image.resize((size, size), Image.Resampling.LANCZOS)


OUT.mkdir(parents=True, exist_ok=True)
for name, look in LOOKS.items():
    for size in (16, 32, 48, 128) if name == "on" else (16, 32):
        draw(look, size).save(OUT / f"{name}-{size}.png")
