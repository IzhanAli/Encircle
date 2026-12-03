"""Builds Encircle Search Play listing art: 6 phone screenshots (1080x1920) and a feature graphic (1024x500).

Usage: python3 build.py <out_dir>
Renders each HTML page with headless Chrome. Screens come from ./clean: real emulator captures, tidied by clean.py from ./raw.
"""
import os
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"

LIGHT = dict(bg="#FFFFFF", ink="#16181C", muted="#5F636B", accent="#2F5F9E", bezel="#16181C")
DARK = dict(bg="#101215", ink="#F2EFE9", muted="#A2A6AE", accent="#A9C8F6", bezel="#2A2D33")

# (file, theme, layout, headline with [ring] marker, subline, screen)
SHOTS = [
    ("01_circle", LIGHT, "top", "[Circle] it.<br>Search it.",
     "Draw around anything on your screen to look it up.", "circle_done"),
    ("02_any_app", LIGHT, "top", "Works over<br>[any app]",
     "Swipe up from a bottom corner, or long-press Home.", "circle_idle"),
    ("03_modes", LIGHT, "bottom", "Whole screen<br>or [just a part]",
     "Instant sends everything. Circle sends only what you pick.", "home_ready"),
    ("04_setup", LIGHT, "top", "Set up in<br>[two steps]",
     "Choose it as your assistant, then turn on screen access.", "home_setup"),
    ("05_private", LIGHT, "top", "[Nothing] is saved",
     "Captures stay in memory and are gone within 10 minutes. No permissions.", "home_ready"),
    ("06_colors", DARK, "top", "[Your colors],<br>day or night",
     "Follows your wallpaper colors, in light and dark mode.", "home_dark"),
]

FONTS = ('<link rel="preconnect" href="https://fonts.googleapis.com">'
         '<link href="https://fonts.googleapis.com/css2?family=Roboto+Flex:opsz,wdth,wght@8..144,25..151,100..1000'
         '&display=block" rel="stylesheet">')

# Draws a hand-made ring around every .ring span: a slightly wobbly ellipse that overshoots its start.
RING_JS = """
<script>
document.fonts.ready.then(() => {
  document.querySelectorAll('.ring').forEach((el, k) => {
    const r = el.getBoundingClientRect(), host = el.offsetParent.getBoundingClientRect();
    const padX = r.height * 0.22, padY = r.height * 0.15, tilt = -0.07;
    const cx = r.left - host.left + r.width / 2, cy = r.top - host.top + r.height / 2 + r.height * 0.02;
    const rx = r.width / 2 + padX, ry = r.height / 2 + padY;
    const pts = [], n = 90, start = -2.55 + k * 0.4, sweep = Math.PI * 2 * 1.08;
    for (let i = 0; i <= n; i++) {
      const t = start + sweep * i / n;
      const w = 1 + 0.025 * Math.sin(t * 3 + k) - 0.03 * (i / n);
      const ex = rx * w * Math.cos(t), ey = ry * (w + 0.04 * i / n) * Math.sin(t) - (i / n) * ry * 0.06;
      pts.push([cx + ex * Math.cos(tilt) - ey * Math.sin(tilt), cy + ex * Math.sin(tilt) + ey * Math.cos(tilt)]);
    }
    const d = 'M' + pts.map(p => p[0].toFixed(1) + ',' + p[1].toFixed(1)).join(' L');
    const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
    svg.setAttribute('class', 'ringsvg');
    svg.innerHTML = `<path d="${d}" />`;
    el.offsetParent.appendChild(svg);
  });
  document.body.dataset.ready = '1';
});
</script>
"""


def headline_html(text):
    return text.replace("[", '<span class="ring">').replace("]", "</span>")


def shot_page(theme, layout, headline, sub, screen):
    t = theme
    top = layout == "top"
    # Phone: 780 wide, screen 1280x2856 scaled to 748 wide (bezel 16).
    phone_css = "top:575px;" if top else "bottom:560px;"
    text_css = "top:150px;" if top else "bottom:150px;"
    return f"""<!doctype html><html><head><meta charset="utf-8">{FONTS}
<style>
  * {{ margin:0; box-sizing:border-box; }}
  html, body {{ width:1080px; height:1920px; overflow:hidden; background:{t['bg']}; }}
  body {{ position:relative; font-family:'Roboto Flex',sans-serif; color:{t['ink']}; }}
  .text {{ position:absolute; left:96px; right:96px; {text_css} }}
  h1 {{ position:relative; font-size:110px; line-height:1.04; letter-spacing:-3px;
        font-variation-settings:'wght' 690, 'wdth' 106, 'opsz' 144; }}
  p {{ margin-top:34px; max-width:820px; font-size:38px; line-height:1.32; color:{t['muted']};
       font-variation-settings:'wght' 430, 'wdth' 100, 'opsz' 36; letter-spacing:-.2px; }}
  .ring {{ position:relative; z-index:1; margin:0 .12em 0 .04em; }}
  .ringsvg {{ position:absolute; left:0; top:0; width:100%; height:100%; overflow:visible; pointer-events:none; }}
  .ringsvg path {{ fill:none; stroke:{t['accent']}; stroke-width:6.5; stroke-linecap:round; stroke-linejoin:round; }}
  .phone {{ position:absolute; left:150px; width:780px; {phone_css}
           padding:16px; border-radius:100px; background:{t['bezel']};
           box-shadow:0 50px 90px -40px rgba(10,12,16,.45); }}
  .phone img {{ display:block; width:748px; border-radius:84px; }}
  .phone::before {{ content:''; position:absolute; left:50%; top:46px; width:30px; height:30px;
                    margin-left:-15px; border-radius:50%; background:#0B0C0E; z-index:2; }}
</style></head><body>
<div class="phone"><img src="file://{HERE}/clean/{screen}.png"></div>
<div class="text"><h1>{headline_html(headline)}</h1><p>{sub}</p></div>
{RING_JS}
</body></html>"""


def feature_page():
    t = LIGHT
    glyph = ('<path d="M3.5,8.5V6.5A3,3 0,0 1,6.5 3.5H8.5M15.5,3.5H17.5A3,3 0,0 1,20.5 6.5V8.5M20.5,15.5V17.5'
             'A3,3 0,0 1,17.5 20.5H15.5M8.5,20.5H6.5A3,3 0,0 1,3.5 17.5V15.5"/>'
             '<path d="M15.1,12.9C14.3,13.6 13.2,14 12,14C9.7,14 7.8,12.6 7.8,10.8C7.8,9 9.7,7.6 12,7.6'
             'C14.3,7.6 16.2,9 16.2,10.8C16.2,11.3 16.05,11.8 15.75,12.25M12,14C11.15,14.75 11.05,15.85 11.8,16.6"/>')
    return f"""<!doctype html><html><head><meta charset="utf-8">{FONTS}
<style>
  * {{ margin:0; box-sizing:border-box; }}
  html, body {{ width:1024px; height:500px; overflow:hidden; background:{t['bg']}; }}
  body {{ position:relative; font-family:'Roboto Flex',sans-serif; color:{t['ink']}; }}
  .icon {{ position:absolute; left:72px; top:92px; width:92px; height:92px; border-radius:28px; background:#0061A4;
           display:flex; align-items:center; justify-content:center; }}
  .icon svg {{ width:62px; height:62px; fill:none; stroke:#FCE26E; stroke-width:2; stroke-linecap:round; stroke-linejoin:round; }}
  .name {{ position:absolute; left:72px; top:214px; font-size:30px; color:{t['muted']};
           font-variation-settings:'wght' 560, 'wdth' 100, 'opsz' 30; letter-spacing:.2px; }}
  h1 {{ position:absolute; left:72px; top:262px; width:520px; font-size:62px; line-height:1.06; letter-spacing:-1.8px;
        font-variation-settings:'wght' 690, 'wdth' 106, 'opsz' 144; }}
  .ring {{ position:relative; z-index:1; margin:0 .12em 0 .04em; }}
  .ringsvg {{ position:absolute; left:0; top:0; width:100%; height:100%; overflow:visible; pointer-events:none; }}
  .ringsvg path {{ fill:none; stroke:{t['accent']}; stroke-width:5; stroke-linecap:round; stroke-linejoin:round; }}
  .phone {{ position:absolute; left:640px; top:56px; width:330px; padding:9px; border-radius:46px; background:{t['bezel']};
           box-shadow:0 30px 60px -30px rgba(10,12,16,.45); }}
  .phone img {{ display:block; width:312px; border-radius:38px; }}
</style></head><body>
<div class="icon"><svg viewBox="0 0 24 24">{glyph}</svg></div>
<div class="name">Encircle Search</div>
<h1><span class="ring">Circle</span> anything.<br>Search it.</h1>
<div class="phone"><img src="file://{HERE}/clean/circle_done.png"></div>
{RING_JS}
</body></html>"""


def render(html, out_png, w, h):
    page = out_png[:-4] + ".html"
    with open(page, "w") as f:
        f.write(html)
    subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--allow-file-access-from-files",
                    "--force-device-scale-factor=1", f"--window-size={w},{h}", "--virtual-time-budget=8000",
                    f"--screenshot={out_png}", f"file://{page}"],
                   check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)


def main(out_dir):
    os.makedirs(out_dir, exist_ok=True)
    for name, theme, layout, headline, sub, screen in SHOTS:
        render(shot_page(theme, layout, headline, sub, screen), f"{out_dir}/{name}.png", 1080, 1920)
    render(feature_page(), f"{out_dir}/feature_graphic.png", 1024, 500)


if __name__ == "__main__":
    main(sys.argv[1])
