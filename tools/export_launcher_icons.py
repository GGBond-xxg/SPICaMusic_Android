"""Package the generated launcher artwork. Requires Pillow; run from any directory."""

from pathlib import Path

from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[1]
DESIGN = ROOT / "design" / "launcher"
RES = ROOT / "app" / "src" / "main" / "res"
DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
LANCZOS = Image.Resampling.LANCZOS


def load_art(name):
    art = Image.open(DESIGN / "sources" / f"{name}.png").convert("RGBA")
    # Remove near-transparent generation residue and normalize the solid interior.
    alpha = art.getchannel("A").point(lambda a: round(max(0, min(1, (a - 8) / 237)) * 255))
    art.putalpha(alpha)
    return art.crop(alpha.getbbox())


def foreground(art, size):
    # Android's adaptive canvas is 108 dp; the visible viewport is 72 dp.
    # A 44 dp wide mark leaves 14 dp on each side of the visible viewport.
    width = round(size * 44 / 108)
    height = round(width * art.height / art.width)
    scaled = art.resize((width, height), LANCZOS)
    canvas = Image.new("RGBA", (size, size))
    canvas.alpha_composite(scaled, ((size - width) // 2, (size - height) // 2))
    return canvas


def monochrome(fg, color="black"):
    result = Image.new("RGBA", fg.size, color)
    result.putalpha(fg.getchannel("A"))
    return result


def round_icon(art, size, background="white", tint=None):
    # Supersample the legacy circular mask as well as the foreground.
    high = size * 4
    adaptive_size = round(high * 108 / 72)
    fg = foreground(art, adaptive_size)
    inset = (adaptive_size - high) // 2
    fg = fg.crop((inset, inset, inset + high, inset + high))
    if tint is not None:
        fg = monochrome(fg, tint)
    tile = Image.new("RGBA", (high, high), background)
    tile.alpha_composite(fg)
    mask = Image.new("L", (high, high))
    ImageDraw.Draw(mask).ellipse((0, 0, high - 1, high - 1), fill=255)
    tile.putalpha(mask)
    return tile.resize((size, size), LANCZOS)


def font(size):
    for path in ("C:/Windows/Fonts/segoeui.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"):
        if Path(path).exists():
            return ImageFont.truetype(path, size)
    return ImageFont.load_default(size=size)


def preview(art, glass):
    sheet = Image.new("RGB", (1280, 540), "#eef1f6")
    draw = ImageDraw.Draw(sheet)
    draw.text((36, 24), "SPICa Music", font=font(30), fill="#202938")
    draw.text((36, 66), "Four familiar bars. A brighter palette.", font=font(17), fill="#68768c")
    variants = [
        ("Four color", art, "white", None),
        ("Themed / light", art, "#e3e3fb", "#44476d"),
        ("Themed / dark", art, "#303348", "#dfe0ff"),
        ("Glass / spare", glass, "white", None),
    ]
    for index, (label, source, bg, tint) in enumerate(variants):
        x = 40 + index * 310
        icon = round_icon(source, 240, bg, tint)
        sheet.paste(icon, (x, 130), icon)
        draw.text((x, 394), label, font=font(21), fill="#202938")
        for offset, size in ((0, 48), (80, 32)):
            icon = round_icon(source, size, bg, tint)
            sheet.paste(icon, (x + offset, 444), icon)
            draw.text((x + offset, 500), f"{size} px", font=font(13), fill="#68768c")
    sheet.save(DESIGN / "preview.png")


def main():
    art = load_art("four-color")
    glass = load_art("glass")
    for density, scale in DENSITIES.items():
        folder = RES / f"mipmap-{density}"
        size = round(108 * scale)
        fg = foreground(art, size)
        fg.save(folder / "ic_launcher_foreground.png", optimize=True)
        monochrome(fg).save(folder / "ic_launcher_monochrome.png", optimize=True)
        Image.new("RGBA", (size, size), "white").save(folder / "ic_launcher_background.png", optimize=True)
        round_icon(art, round(48 * scale)).save(folder / "ic_launcher.png", optimize=True)
    for name, source in (("four-color", art), ("glass", glass)):
        round_icon(source, 1024).save(DESIGN / f"{name}-round.png", optimize=True)
        foreground(source, 432).save(DESIGN / f"{name}-adaptive-foreground.png", optimize=True)
    preview(art, glass)
    print("Exported five Android densities, circular masters, glass spare, and preview.")


if __name__ == "__main__":
    main()
