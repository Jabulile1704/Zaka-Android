#!/usr/bin/env python3
"""
Draws the two bitmaps the Play Console demands and the app itself does not use.

Google Play will not take the adaptive vector drawables the launcher uses, so
the store needs a flat 512x512 icon, and every listing needs a 1024x500 feature
graphic. The 800x200 banner is not a Play requirement — it is a horizontal
lockup for anywhere that wants one. Both are generated here from the same coin as the launcher icon —
`generate_icon.py` is imported rather than copied, so there is exactly one
definition of the mark and changing it there changes it everywhere.

    python3 tools/generate_play_graphics.py

Writes play/listing/icon-512.png, play/listing/feature-graphic.png and
play/listing/banner-800x200.png.

Rasterising needs Google Chrome, which is already how the documents in
documents/ are rendered. Override with CHROME=/path/to/binary.
"""

import os
import shutil
import subprocess
import sys
import tempfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import generate_icon as coin  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), os.pardir)
OUT = os.path.join(ROOT, "play", "listing")

CHROME = os.environ.get(
    "CHROME", "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
)

# --- the icon --------------------------------------------------------------
#
# The launcher icon sizes its coin for the adaptive-icon safe zone: anything
# outside the middle 72 of 108 may be cropped away by the launcher's mask, so
# the coin is kept well inside it. Play applies nothing worse than rounded
# corners, so that caution would read here as a small coin adrift in a large
# square. Scaling it up by an eighth fills the tile the way the other icons in
# a Play search result do.

ICON_SCALE = 1.14

ICON_SVG = f"""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="512" height="512">
  <rect width="108" height="108" fill="{coin.BACKGROUND}"/>
  <g transform="translate({coin.CENTRE},{coin.CENTRE}) scale({ICON_SCALE}) translate(-{coin.CENTRE},-{coin.CENTRE})">
    {coin.ART}
  </g>
</svg>"""

# --- the feature graphic ---------------------------------------------------
#
# 1024x500, and Play crops it without asking: to 16:9 on some surfaces, and on
# others it draws the app icon and title over the left of it. So the coin sits
# left of centre with room around it, the words stay inside the middle band,
# and nothing load-bearing goes near an edge.
#
# The background is the app's own paper colour rather than a photograph or a
# gradient of some unrelated brand blue. A finance app that claims to be quiet
# should look quiet in the one picture most people see of it.

FEATURE_HTML = f"""<!doctype html>
<html><head><meta charset="utf-8"><style>
  @page {{ size: 1024px 500px; margin: 0 }}
  * {{ margin: 0; padding: 0; box-sizing: border-box }}
  html, body {{ width: 1024px; height: 500px; overflow: hidden }}
  body {{
    background: {coin.BACKGROUND};
    display: flex; align-items: center; gap: 50px;
    padding: 0 68px;
    font-family: -apple-system, "Helvetica Neue", "Segoe UI", Roboto, sans-serif;
    color: #2A2016;
  }}
  /* A hairline of brass down the left edge, so the graphic reads as
     deliberate rather than as a screenshot on a beige rectangle. */
  body::before {{
    content: ""; position: fixed; left: 0; top: 0; bottom: 0; width: 14px;
    background: linear-gradient(180deg, {coin.BRASS} 0%, {coin.BRASS_DARK} 55%, {coin.NICKEL_DARK} 100%);
  }}
  .coin {{ flex: 0 0 236px; height: 236px }}
  .words {{ flex: 1 1 auto }}
  h1 {{
    font-size: 100px; line-height: .95; letter-spacing: -.045em;
    font-weight: 700;
  }}
  p.tag {{
    margin-top: 18px; font-size: 30px; line-height: 1.32; white-space: nowrap;
    font-weight: 400; color: #5C4A33;
  }}
  p.note {{
    margin-top: 24px; font-size: 20px; font-weight: 600;
    letter-spacing: .055em; text-transform: uppercase; color: {coin.BRASS_DARK};
  }}
</style></head>
<body>
  <svg class="coin" viewBox="0 0 108 108">{coin.ART}</svg>
  <div class="words">
    <h1>Zaka</h1>
    <p class="tag">Track what you spend in rands.<br>Keep your loyalty cards in one place.</p>
    <p class="note">No account &middot; No internet &middot; No tracking</p>
  </div>
</body></html>"""

# --- the 800x200 banner ---------------------------------------------------
#
# A wide, short strip for places that want a horizontal lockup rather than a
# square: 4:1 leaves no room for a stacked arrangement, so the coin sits left
# and the words run beside it. The three claims fit on one line here and are
# the whole pitch, so they stay.

BANNER_HTML = f"""<!doctype html>
<html><head><meta charset="utf-8"><style>
  @page {{ size: 800px 200px; margin: 0 }}
  * {{ margin: 0; padding: 0; box-sizing: border-box }}
  html, body {{ width: 800px; height: 200px; overflow: hidden }}
  body {{
    background: {coin.BACKGROUND};
    display: flex; align-items: center; gap: 30px;
    padding: 0 44px;
    font-family: -apple-system, "Helvetica Neue", "Segoe UI", Roboto, sans-serif;
    color: #2A2016;
  }}
  body::before {{
    content: ""; position: fixed; left: 0; top: 0; bottom: 0; width: 10px;
    background: linear-gradient(180deg, {coin.BRASS} 0%, {coin.BRASS_DARK} 55%, {coin.NICKEL_DARK} 100%);
  }}
  .coin {{ flex: 0 0 146px; height: 146px }}
  h1 {{ font-size: 76px; line-height: .92; letter-spacing: -.045em; font-weight: 700 }}
  p.tag {{ margin-top: 9px; font-size: 25px; font-weight: 400; color: #5C4A33; white-space: nowrap }}
  p.note {{
    margin-top: 11px; font-size: 16px; font-weight: 600; letter-spacing: .085em;
    text-transform: uppercase; color: {coin.BRASS_DARK}; white-space: nowrap;
  }}
</style></head>
<body>
  <svg class="coin" viewBox="0 0 108 108">{coin.ART}</svg>
  <div>
    <h1>Zaka</h1>
    <p class="tag">Know where it went</p>
    <p class="note">No account &middot; No internet &middot; No tracking</p>
  </div>
</body></html>"""

ICON_HTML = f"""<!doctype html>
<html><head><meta charset="utf-8"><style>
  @page {{ size: 512px 512px; margin: 0 }}
  * {{ margin: 0; padding: 0 }}
  html, body {{ width: 512px; height: 512px; overflow: hidden; background: {coin.BACKGROUND} }}
  svg {{ display: block; width: 512px; height: 512px }}
</style></head>
<body>{ICON_SVG}</body></html>"""


def shoot(html: str, out: str, width: int, height: int) -> None:
    """Rasterise one HTML page to a PNG of exactly this size."""
    if not os.path.exists(CHROME):
        sys.exit(f"Chrome not found at: {CHROME}\nSet CHROME and run again.")
    workspace = tempfile.mkdtemp()
    try:
        page = os.path.join(workspace, "page.html")
        with open(page, "w") as handle:
            handle.write(html)
        subprocess.run(
            [
                CHROME,
                "--headless",
                "--disable-gpu",
                "--hide-scrollbars",
                "--default-background-color=00000000",
                f"--user-data-dir={os.path.join(workspace, 'profile')}",
                f"--window-size={width},{height}",
                "--virtual-time-budget=4000",
                f"--screenshot={out}",
                f"file://{page}",
            ],
            check=True,
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL,
        )
        print(f"  {os.path.relpath(out, ROOT)}  {width}x{height}  "
              f"{os.path.getsize(out) // 1024} KB")
    finally:
        shutil.rmtree(workspace, ignore_errors=True)


def main() -> None:
    os.makedirs(OUT, exist_ok=True)
    print("Generating the Play Store graphics:")
    shoot(ICON_HTML, os.path.join(OUT, "icon-512.png"), 512, 512)
    shoot(FEATURE_HTML, os.path.join(OUT, "feature-graphic.png"), 1024, 500)
    shoot(BANNER_HTML, os.path.join(OUT, "banner-800x200.png"), 800, 200)


if __name__ == "__main__":
    main()
