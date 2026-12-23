"""README screenshot strip: the top of four real screenshots, cropped so that the city is not shown.

python3 make_screenshots.py HOME QURAN HADITH DUA OUT_DIR FONT
"""
import sys
from PIL import Image, ImageDraw, ImageFont

shots, out_dir, font_path = sys.argv[1:5], sys.argv[5], sys.argv[6]
font = ImageFont.truetype(font_path, 34)
font.set_variation_by_name("Bold")
PW, PH = 400, 494
for mode, bg, pill, ink in (("dark", (29, 27, 32), (79, 55, 139), (234, 221, 255)), ("light", (247, 242, 250), (234, 221, 255), (33, 0, 93))):
    img = Image.new("RGB", (1800, 610), bg)
    d = ImageDraw.Draw(img)
    for i, (path, name) in enumerate(zip(shots, ["Namaz", "Quran", "Hadith", "Dua"])):
        im = Image.open(path).convert("RGB")
        top = int(im.width * 0.31) if i == 0 else 0  # below the header of the Namaz page
        im = im.crop((0, top, im.width, top + int(im.width * PH / PW))).resize((PW, PH), Image.LANCZOS)
        mask = Image.new("L", im.size, 0)
        ImageDraw.Draw(mask).rounded_rectangle([0, 0, PW - 1, PH - 1], radius=36, fill=255)
        x = 40 + i * (PW + 40)
        d.rounded_rectangle([x - 8, 16, x + PW + 7, 16 + PH + 15], radius=44, fill=(8, 8, 10))
        img.paste(im, (x, 24), mask)
        w = d.textlength(name, font=font)
        px = x + (PW - w) / 2 - 24
        d.rounded_rectangle([px, 540, px + w + 48, 596], radius=28, fill=pill)
        d.text((px + 24, 548), name, font=font, fill=ink)
    img.save(f"{out_dir}/screenshots{'-dark' if mode == 'dark' else ''}.png")
