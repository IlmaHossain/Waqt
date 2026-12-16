# Builds the app's Bangla font: Hind Siliguri with its Bangla digits (০–৯) replaced by Noto Sans
# Bengali's, at the matching weight (owner change request, 16 Dec 2026). Everything else in Hind
# Siliguri is unchanged. Both fonts are SIL OFL 1.1 without Reserved Font Names, so a modified
# version may be bundled; the result is renamed "Hind Siliguri Waqt" to mark it as modified.
#
# Needs fontTools (pip install fonttools). Downloads the sources from google/fonts, so run it
# with network access:  python3 docs/branding/make_bangla_font.py
import io
import pathlib
import urllib.request

from fontTools.pens.recordingPen import DecomposingRecordingPen
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.ttLib import TTFont
from fontTools.varLib import instancer

ROOT = pathlib.Path(__file__).resolve().parents[2]
OUT = ROOT / "core/designsystem/src/main/res/font"
BASE = "https://github.com/google/fonts/raw/main/ofl"
HIND = BASE + "/hindsiliguri/HindSiliguri-{}.ttf"
NOTO = BASE + "/notosansbengali/NotoSansBengali%5Bwdth%2Cwght%5D.ttf"
# Resource name suffix, Hind Siliguri style name, weight.
WEIGHTS = [("light", "Light", 300), ("regular", "Regular", 400), ("medium", "Medium", 500),
           ("semibold", "SemiBold", 600), ("bold", "Bold", 700)]
DIGITS = range(0x09E6, 0x09F0)  # ০ … ৯


def fetch(url):
    with urllib.request.urlopen(url) as response:
        return TTFont(io.BytesIO(response.read()))


def copy_digits(hind, noto):
    hind_cmap, noto_cmap = hind.getBestCmap(), noto.getBestCmap()
    noto_glyphs = noto.getGlyphSet()
    for cp in DIGITS:
        target, source = hind_cmap[cp], noto_cmap[cp]
        # Decompose, so the copied glyph never refers to components that only exist in Noto.
        recording = DecomposingRecordingPen(noto_glyphs)
        noto_glyphs[source].draw(recording)
        pen = TTGlyphPen(None)
        recording.replay(pen)
        glyph = pen.glyph()
        glyph.recalcBounds(hind["glyf"])
        hind["glyf"][target] = glyph
        hind["hmtx"][target] = (noto["hmtx"][source][0], glyph.xMin if glyph.numberOfContours else 0)
    # Device-metric caches would be stale for the replaced glyphs; Android doesn't need them.
    for table in ("hdmx", "LTSH", "VDMX"):
        if table in hind:
            del hind[table]


def rename(hind, style):
    family = "Hind Siliguri Waqt"
    names = {1: family, 4: f"{family} {style}", 6: f"HindSiliguriWaqt-{style}", 16: family}
    for record in hind["name"].names:
        if record.nameID in names:
            record.string = names[record.nameID]
        elif record.nameID == 0:
            record.string = (record.toUnicode() + " Bangla digits from Noto Sans Bengali, "
                             "Copyright 2022 The Noto Project Authors.")


def main():
    noto_variable = fetch(NOTO)
    for suffix, style, weight in WEIGHTS:
        hind = fetch(HIND.format(style))
        noto = instancer.instantiateVariableFont(noto_variable, {"wght": weight, "wdth": 100})
        copy_digits(hind, noto)
        rename(hind, style)
        path = OUT / f"hind_siliguri_{suffix}.ttf"
        hind.save(path)
        print("wrote", path.relative_to(ROOT))


if __name__ == "__main__":
    main()
