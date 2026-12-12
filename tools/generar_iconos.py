#!/usr/bin/env python3
"""Genera los iconos (móvil) y el banner (TV) de la app.

Uso: python generar_iconos.py --nombre "Veo TV" [--icono imagen.png] --res app/src/main/res
Sin --icono, pinta la inicial del nombre sobre un fondo de color.
"""
import argparse, colorsys, hashlib, os
from PIL import Image, ImageDraw, ImageFont

SIZES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
FONTS = [
    "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
    "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
]


def font(size):
    for f in FONTS:
        if os.path.exists(f):
            return ImageFont.truetype(f, size)
    try:
        return ImageFont.load_default(size=size)
    except TypeError:
        return ImageFont.load_default()


def color_for(name):
    h = int(hashlib.md5(name.encode()).hexdigest()[:4], 16) / 0xFFFF
    r, g, b = colorsys.hsv_to_rgb(h, 0.65, 0.75)
    return (int(r * 255), int(g * 255), int(b * 255), 255)


def text_center(draw, box, text, fnt, fill):
    l, t, r, b = draw.textbbox((0, 0), text, font=fnt)
    x = box[0] + (box[2] - box[0] - (r - l)) / 2 - l
    y = box[1] + (box[3] - box[1] - (b - t)) / 2 - t
    draw.text((x, y), text, font=fnt, fill=fill)


def base_icon(nombre, icono, size=512):
    bg = color_for(nombre)
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle((0, 0, size - 1, size - 1), radius=size // 5, fill=bg)
    if icono:
        src = Image.open(icono).convert("RGBA")
        src.thumbnail((int(size * 0.8), int(size * 0.8)), Image.LANCZOS)
        img.alpha_composite(src, ((size - src.width) // 2, (size - src.height) // 2))
    else:
        letra = (nombre.strip()[:1] or "A").upper()
        text_center(d, (0, 0, size, size), letra, font(int(size * 0.6)), (255, 255, 255, 255))
    return img, bg


def banner(nombre, icon_img, bg):
    w, h = 320, 180
    img = Image.new("RGBA", (w, h), bg)
    d = ImageDraw.Draw(img)
    ic = icon_img.resize((110, 110), Image.LANCZOS)
    img.alpha_composite(ic, (18, (h - 110) // 2))
    size = 34
    fnt = font(size)
    while size > 12 and d.textbbox((0, 0), nombre, font=fnt)[2] > w - 150:
        size -= 2
        fnt = font(size)
    text_center(d, (140, 0, w - 8, h), nombre, fnt, (255, 255, 255, 255))
    return img.convert("RGB")


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--nombre", required=True)
    p.add_argument("--icono")
    p.add_argument("--res", required=True)
    a = p.parse_args()

    icono = a.icono if a.icono and os.path.exists(a.icono) and os.path.getsize(a.icono) > 0 else None
    if a.icono and not icono:
        print("Aviso: no se pudo usar el icono, genero uno con la inicial")
    try:
        big, bg = base_icon(a.nombre, icono)
    except Exception as e:  # imagen corrupta o formato raro
        print(f"Aviso: icono no válido ({e}), genero uno con la inicial")
        big, bg = base_icon(a.nombre, None)

    for dens, px in SIZES.items():
        out = os.path.join(a.res, f"mipmap-{dens}")
        os.makedirs(out, exist_ok=True)
        big.resize((px, px), Image.LANCZOS).save(os.path.join(out, "ic_launcher.png"))

    out = os.path.join(a.res, "drawable-xhdpi")
    os.makedirs(out, exist_ok=True)
    banner(a.nombre, big, bg).save(os.path.join(out, "banner.png"))
    print("Iconos y banner generados")


if __name__ == "__main__":
    main()
