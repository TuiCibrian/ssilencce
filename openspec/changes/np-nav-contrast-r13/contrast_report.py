"""Off-device contrast model for over-video lyrics Navigation lines.

Mirrors the two stacked Compose Text layers from VideoOverlayLyrics.kt:
  1. wide shadow (black, blur 26 dp, dy 2.5 dp) + white text at line alpha
  2. tight shadow (black, blur 4 dp, dy 1.5 dp) + white text at line alpha

Text shadows use Android's Paint.setShadowLayer radius -> Skia sigma conversion
(sigma = radius * 0.57735 + 0.5 px) at density 3 with a SemiBold-weight glyph mask.
The reported local contrast ratio is WCAG 2.1 relative-luminance contrast between the
median final stroke-centre pixel (glyph coverage >= 98 %) and the median surrounding
non-glyph halo pixel within 6 px of the glyph strokes (the local backdrop created by
the shadow, which is what keeps white text legible over bright video).
"""
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import numpy as np
import os

DENSITY = 3.0
W, H = 1100, 300
TEXT = "Soft shadow lyric line"
FONT_CANDIDATES = [
    r"C:\Windows\Fonts\segoeuib.ttf",
    r"C:\Windows\Fonts\arialbd.ttf",
    "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
]
FONT_PATH = next((p for p in FONT_CANDIDATES if os.path.exists(p)), None)

WHITE = (255, 255, 255)
LIGHT_GREY = (204, 204, 204)  # #CCCCCC


def luminance(rgb):
    c = np.asarray(rgb, dtype=np.float64) / 255.0
    lin = np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4)
    return 0.2126 * lin[..., 0] + 0.7152 * lin[..., 1] + 0.0722 * lin[..., 2]


def contrast(l1, l2):
    hi = max(l1, l2)
    lo = min(l1, l2)
    return (hi + 0.05) / (lo + 0.05)


def render(font_sp, text_alpha, tight_eff_alpha, wide_eff_alpha, bg):
    font = ImageFont.truetype(FONT_PATH, int(round(font_sp * DENSITY)))
    img = Image.new("L", (W, H), 0)
    draw = ImageDraw.Draw(img)
    bbox = draw.textbbox((0, 0), TEXT, font=font)
    x = (W - (bbox[2] - bbox[0])) // 2 - bbox[0]
    y = (H - (bbox[3] - bbox[1])) // 2 - bbox[1]
    draw.text((x, y), TEXT, font=font, fill=255)
    mask = np.asarray(img, dtype=np.float64) / 255.0

    def shadow_mask(blur_dp, dy_dp):
        layer = Image.fromarray((mask * 255).astype(np.uint8), mode="L")
        shifted = Image.new("L", (W, H), 0)
        shifted.paste(layer, (0, int(round(dy_dp * DENSITY))))
        sigma = blur_dp * DENSITY * 0.57735
        if sigma > 0:
            shifted = shifted.filter(ImageFilter.GaussianBlur(radius=sigma))
        return np.asarray(shifted, dtype=np.float64) / 255.0

    wide = shadow_mask(26.0, 2.5)
    tight = shadow_mask(4.0, 1.5)

    canvas = np.empty((H, W, 3), dtype=np.float64)
    canvas[..., :] = np.array(bg, dtype=np.float64)

    def over_black(alpha):
        canvas[:] = canvas * (1.0 - alpha[..., None])

    def over_white(alpha):
        canvas[:] = canvas * (1.0 - alpha[..., None]) + 255.0 * alpha[..., None]

    over_black(wide * wide_eff_alpha)
    over_white(mask * text_alpha)
    over_black(tight * tight_eff_alpha)
    over_white(mask * text_alpha)

    core = mask >= 0.98
    core_image = Image.fromarray((core * 255).astype(np.uint8), mode="L")
    dilated = np.asarray(core_image.filter(ImageFilter.MaxFilter(13)), dtype=np.float64) / 255.0
    halo = (dilated > 0.5) & (mask < 0.02)

    stroke_rgb = np.median(canvas[core], axis=0)
    halo_rgb = np.median(canvas[halo], axis=0)
    return {
        "stroke_rgb": stroke_rgb,
        "halo_rgb": halo_rgb,
        "cr": contrast(luminance(stroke_rgb), luminance(halo_rgb)),
    }


def main():
    cases = [
        ("Side line before (alpha 0.60, shadow 0.48/0.39)", 17.0, 0.60, 0.48, 0.39),
        ("Side line after  (alpha 0.86, shadow 0.95/0.82)", 17.0, 0.86, 0.95, 0.82),
        ("Far line before  (alpha 0.40, shadow 0.32/0.26)", 17.0, 0.40, 0.32, 0.26),
        ("Far line after   (alpha 0.70, shadow 0.95/0.82)", 17.0, 0.70, 0.95, 0.82),
        ("Current line ref (alpha 1.00, shadow 0.80/0.65)", 26.0, 1.00, 0.80, 0.65),
    ]
    for label, sp, alpha, tight, wide in cases:
        row = []
        for bg_name, bg in (("white", WHITE), ("grey #CCCCCC", LIGHT_GREY)):
            r = render(sp, alpha, tight, wide, bg)
            stroke = tuple(int(v) for v in r["stroke_rgb"].round())
            halo = tuple(int(v) for v in r["halo_rgb"].round())
            row.append(f"{bg_name}: CR {r['cr']:.2f}:1 (stroke {stroke}, halo {halo})")
        print(f"- {label} -> " + "; ".join(row))


if __name__ == "__main__":
    main()
