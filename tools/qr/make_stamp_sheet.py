#!/usr/bin/env python3
"""
Makes a printable PDF of stamp QR codes, one card per place, 6 per A4 page.

Each code contains `amc26:stamp:<eventId>` (see StampQr.kt). Print it, cut the cards,
and stick one on each venue's counter (or on the demo table).

Setup (once):   python3 -m venv .venv && .venv/bin/pip install "qrcode[pil]"
Run:            .venv/bin/python tools/qr/make_stamp_sheet.py [events.json] [out.pdf]
Defaults:       app/src/main/assets/events.json -> build/stamp-qr-codes.pdf
"""
import json
import re
import sys
from pathlib import Path

import qrcode
from PIL import Image, ImageDraw, ImageFont

PREFIX = "amc26:stamp:"
EVENT_ID = re.compile(r"^[A-Za-z0-9_-]{1,100}$")  # same rule as StampQr.kt

PAGE_W, PAGE_H = 2480, 3508  # A4 at 300 dpi
COLS, ROWS = 2, 3
MARGIN = 120
CARD_W = (PAGE_W - 2 * MARGIN) // COLS
CARD_H = (PAGE_H - 2 * MARGIN) // ROWS


def font(size):
    for name in ("DejaVuSans-Bold.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"):
        try:
            return ImageFont.truetype(name, size)
        except OSError:
            pass
    return ImageFont.load_default()


def card(event):
    if not EVENT_ID.match(event["id"]):
        raise SystemExit(f"Event id not allowed in a QR code: {event['id']!r}")
    img = Image.new("RGB", (CARD_W, CARD_H), "white")
    draw = ImageDraw.Draw(img)
    draw.rectangle([4, 4, CARD_W - 5, CARD_H - 5], outline="#bbbbbb", width=4)  # cut line

    qr = qrcode.QRCode(error_correction=qrcode.constants.ERROR_CORRECT_M, border=2, box_size=20)
    qr.add_data(PREFIX + event["id"])
    qr.make(fit=True)
    code = qr.make_image(fill_color="black", back_color="white").convert("RGB")
    size = min(CARD_W, CARD_H) - 340
    code = code.resize((size, size), Image.NEAREST)
    img.paste(code, ((CARD_W - size) // 2, 60))

    title = event.get("title") or event["id"]
    title_font, id_font = font(64), font(36)
    while draw.textlength(title, font=title_font) > CARD_W - 80 and len(title) > 4:
        title = title[:-2].rstrip() + "…"
    y = 60 + size + 30
    draw.text((CARD_W // 2, y), title, fill="black", font=title_font, anchor="ma")
    draw.text((CARD_W // 2, y + 90), event["id"], fill="#666666", font=id_font, anchor="ma")
    return img


def main():
    events_path = Path(sys.argv[1] if len(sys.argv) > 1 else "app/src/main/assets/events.json")
    out_path = Path(sys.argv[2] if len(sys.argv) > 2 else "build/stamp-qr-codes.pdf")
    events = json.loads(events_path.read_text(encoding="utf-8"))["events"]
    if not events:
        raise SystemExit(f"No events in {events_path}")

    pages = []
    per_page = COLS * ROWS
    for start in range(0, len(events), per_page):
        page = Image.new("RGB", (PAGE_W, PAGE_H), "white")
        for i, event in enumerate(events[start:start + per_page]):
            x = MARGIN + (i % COLS) * CARD_W
            y = MARGIN + (i // COLS) * CARD_H
            page.paste(card(event), (x, y))
        pages.append(page)

    out_path.parent.mkdir(parents=True, exist_ok=True)
    pages[0].save(out_path, save_all=True, append_images=pages[1:], resolution=300)
    print(f"{len(events)} stamp codes on {len(pages)} page(s) -> {out_path}")


if __name__ == "__main__":
    main()
