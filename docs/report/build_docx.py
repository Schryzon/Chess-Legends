"""Build a 1:1 native Word 2013+/365 (.docx) recreation of Laporan_Tugas_Besar_Chess_Legends.tex.

Reads the modular LaTeX sources under docs/report/ and live repository source files for Lampiran,
enforces w:compatibilityMode="15" (no Compatibility Mode banner in Microsoft Word), embeds 300 DPI
renders of the four verified TikZ diagrams and four Swing UI screenshots, and (on Windows with Word
installed) runs a headless Word COM pass to populate the native DAFTAR ISI TOC and verify
CompatibilityMode == 15.

Usage (from repository root or docs/report/):
    python312 docs/report/build_docx.py
    python312 docs/report/build_docx.py --no-word
"""

from __future__ import annotations

import argparse
import os
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_ALIGN_VERTICAL, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_TAB_ALIGNMENT
from docx.oxml import OxmlElement, parse_xml
from docx.oxml.ns import nsdecls, qn
from docx.shared import Cm, Pt, RGBColor
from PIL import Image

REPORT_DIR = Path(__file__).resolve().parent
REPO_ROOT = REPORT_DIR.parent.parent
CHAPTERS_DIR = REPORT_DIR / "chapters"
OUTPUT_DOCX = REPORT_DIR / "Laporan_Tugas_Besar_Chess_Legends.docx"
SOURCE_PDF = REPORT_DIR / "Laporan_Tugas_Besar_Chess_Legends.pdf"

BLACK = RGBColor(0x00, 0x00, 0x00)
TEXT_WIDTH_CM = 21.0 - 2.54 - 2.54  # 15.92 cm on A4 with 2.54 cm margins

ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV", 5: "V"}


def load_metadata() -> dict[str, str]:
    text = (REPORT_DIR / "metadata.tex").read_text(encoding="utf-8")
    macros: dict[str, str] = {}
    for m in re.finditer(r"\\newcommand\{\\([A-Za-z]+)\}\{([^}]*)\}", text):
        macros[m.group(1)] = m.group(2)
    return macros


def load_citation_numbers() -> dict[str, int]:
    text = (CHAPTERS_DIR / "daftar_pustaka.tex").read_text(encoding="utf-8")
    cites: dict[str, int] = {}
    for idx, m in enumerate(re.finditer(r"\\bibitem\{([^}]+)\}", text), start=1):
        cites[m.group(1)] = idx
    return cites


def load_figure_labels() -> dict[str, str]:
    labels: dict[str, str] = {}
    chapter_files = [
        (1, "bab1_pendahuluan.tex"),
        (2, "bab2_analisis_desain.tex"),
        (3, "bab3_implementasi.tex"),
        (4, "bab4_penutup.tex"),
    ]
    for ch_num, fname in chapter_files:
        text = (CHAPTERS_DIR / fname).read_text(encoding="utf-8")
        fig_idx = 0
        for m in re.finditer(r"\\begin\{figure\}.*?\\end\{figure\}", text, re.S):
            fig_idx += 1
            lm = re.search(r"\\label\{([^}]+)\}", m.group(0))
            if lm:
                labels[lm.group(1)] = f"{ch_num}.{fig_idx}"
    return labels


def extract_tikz_diagrams_300dpi(pdf_path: Path, out_dir: Path) -> dict[str, Path]:
    """Render pages 7-11 of the compiled XeLaTeX PDF at 300 DPI and crop inside each TikZ frame."""
    if not pdf_path.exists():
        raise FileNotFoundError(
            f"Compiled PDF not found at {pdf_path}. Run xelatex on Laporan_Tugas_Besar_Chess_Legends.tex first."
        )
    out_dir.mkdir(parents=True, exist_ok=True)
    prefix = out_dir / "page"
    subprocess.run(
        ["pdftoppm", "-png", "-r", "300", "-f", "7", "-l", "11", str(pdf_path), str(prefix)],
        check=True,
    )

    page_map = [
        ("page-07.png", "diagrams/usecase", "usecase.png"),
        ("page-08.png", "diagrams/erd", "erd.png"),
        ("page-10.png", "diagrams/classdiagram_domain", "classdiagram_domain.png"),
        ("page-11.png", "diagrams/classdiagram_app", "classdiagram_app.png"),
    ]
    result: dict[str, Path] = {}
    for page_file, key, dst_name in page_map:
        src = out_dir / page_file
        im_gray = Image.open(src).convert("L")
        w, h = im_gray.size
        px = im_gray.load()

        hlines = [
            y
            for y in range(int(h * 0.06), int(h * 0.90))
            if sum(1 for x in range(int(w * 0.08), int(w * 0.92)) if px[x, y] < 120) > int(w * 0.65)
        ]
        h_clusters: list[list[int]] = []
        for y in hlines:
            if not h_clusters or y > h_clusters[-1][-1] + 5:
                h_clusters.append([y])
            else:
                h_clusters[-1].append(y)
        if len(h_clusters) < 2:
            raise RuntimeError(f"Could not detect TikZ frame border on {page_file}")
        y_top = h_clusters[0][-1] + 6
        y_bot = h_clusters[-1][0] - 6

        span = y_bot - y_top
        vlines = [
            x
            for x in range(int(w * 0.05), int(w * 0.95))
            if sum(1 for y in range(y_top, y_bot, 2) if px[x, y] < 120) > int(span * 0.35)
        ]
        v_clusters: list[list[int]] = []
        for x in vlines:
            if not v_clusters or x > v_clusters[-1][-1] + 5:
                v_clusters.append([x])
            else:
                v_clusters[-1].append(x)
        x_left = v_clusters[0][-1] + 6
        x_right = v_clusters[-1][0] - 6

        rgb = Image.open(src).convert("RGB")
        cropped = rgb.crop((x_left, y_top, x_right, y_bot))
        bbox = cropped.convert("L").point(lambda v: 0 if v > 245 else 255).getbbox()
        pad = 14
        final = cropped.crop(
            (
                max(0, bbox[0] - pad),
                max(0, bbox[1] - pad),
                min(cropped.width, bbox[2] + pad),
                min(cropped.height, bbox[3] + pad),
            )
        )
        dst = out_dir / dst_name
        final.save(dst, dpi=(300, 300))
        result[key] = dst
    return result


# ---------------------------------------------------------------------------
# OOXML styling helpers (Word 2013+/365 native, compatibilityMode = 15)
# ---------------------------------------------------------------------------

def set_modern_word_settings(doc: Document) -> None:
    """Force Word 2013+/365 native mode (compatibilityMode=15) so Word never shows Compatibility Mode."""
    settings = doc.settings.element
    compat = settings.find(qn("w:compat"))
    if compat is None:
        compat = OxmlElement("w:compat")
        settings.append(compat)
    else:
        for child in list(compat):
            compat.remove(child)

    modern_flags = [
        ("compatibilityMode", "15"),
        ("overrideTableStyleFontSizeAndJustification", "1"),
        ("enableOpenTypeKerning", "1"),
        ("doNotFlipMirrorIndents", "1"),
        ("differentiateMultirowTableHeaders", "1"),
        ("useWord2013TrackBottomHyphenation", "0"),
    ]
    for name, val in modern_flags:
        el = OxmlElement("w:compatSetting")
        el.set(qn("w:name"), name)
        el.set(qn("w:uri"), "http://schemas.microsoft.com/office/word")
        el.set(qn("w:val"), val)
        compat.append(el)

    if settings.find(qn("w:updateFields")) is None:
        upd = OxmlElement("w:updateFields")
        upd.set(qn("w:val"), "true")
        settings.append(upd)


def set_run_font(run, font_name: str = "Times New Roman", size_pt: float = 12.0, bold: bool = False, italic: bool = False) -> None:
    run.font.name = font_name
    run.font.size = Pt(size_pt)
    run.font.color.rgb = BLACK
    run.bold = bold
    run.italic = italic
    rPr = run._r.get_or_add_rPr()
    rFonts = rPr.find(qn("w:rFonts"))
    if rFonts is None:
        rFonts = OxmlElement("w:rFonts")
        rPr.insert(0, rFonts)
    for attr in ("w:ascii", "w:hAnsi", "w:cs", "w:eastAsia"):
        rFonts.set(qn(attr), font_name)


def configure_style_font(style, font_name: str, size_pt: float, bold: bool = False, italic: bool = False) -> None:
    style.font.name = font_name
    style.font.size = Pt(size_pt)
    style.font.color.rgb = BLACK
    style.font.bold = bold
    style.font.italic = italic
    rPr = style.element.get_or_add_rPr()
    rFonts = rPr.find(qn("w:rFonts"))
    if rFonts is None:
        rFonts = OxmlElement("w:rFonts")
        rPr.insert(0, rFonts)
    for attr in ("w:ascii", "w:hAnsi", "w:cs", "w:eastAsia"):
        rFonts.set(qn(attr), font_name)


def configure_document_styles(doc: Document) -> None:
    sec = doc.sections[0]
    sec.page_width = Cm(21.0)
    sec.page_height = Cm(29.7)
    sec.top_margin = Cm(2.54)
    sec.bottom_margin = Cm(2.54)
    sec.left_margin = Cm(2.54)
    sec.right_margin = Cm(2.54)
    sec.header_distance = Cm(1.25)
    sec.footer_distance = Cm(1.84)

    normal = doc.styles["Normal"]
    configure_style_font(normal, "Times New Roman", 12.0, bold=False)
    normal.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    normal.paragraph_format.line_spacing = 1.5
    normal.paragraph_format.space_before = Pt(0)
    normal.paragraph_format.space_after = Pt(0)
    normal.paragraph_format.first_line_indent = Cm(0.8)

    h1 = doc.styles["Heading 1"]
    configure_style_font(h1, "Times New Roman", 12.0, bold=True)
    h1.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.CENTER
    h1.paragraph_format.line_spacing = 1.25
    h1.paragraph_format.space_before = Pt(0)
    h1.paragraph_format.space_after = Pt(14)
    h1.paragraph_format.first_line_indent = Cm(0)
    h1.paragraph_format.keep_with_next = True

    h2 = doc.styles["Heading 2"]
    configure_style_font(h2, "Times New Roman", 12.0, bold=True)
    h2.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.LEFT
    h2.paragraph_format.line_spacing = 1.25
    h2.paragraph_format.space_before = Pt(12)
    h2.paragraph_format.space_after = Pt(6)
    h2.paragraph_format.first_line_indent = Cm(0)
    h2.paragraph_format.keep_with_next = True

    h3 = doc.styles["Heading 3"]
    configure_style_font(h3, "Times New Roman", 12.0, bold=True)
    h3.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.LEFT
    h3.paragraph_format.line_spacing = 1.25
    h3.paragraph_format.space_before = Pt(10)
    h3.paragraph_format.space_after = Pt(4)
    h3.paragraph_format.first_line_indent = Cm(0)
    h3.paragraph_format.keep_with_next = True

    for style_name, is_bold, sb in [("TOC 1", True, 4), ("TOC 2", False, 2)]:
        try:
            st = doc.styles[style_name]
        except KeyError:
            st = doc.styles.add_style(style_name, 1)  # paragraph style
        configure_style_font(st, "Times New Roman", 12.0, bold=is_bold)
        st.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.LEFT
        st.paragraph_format.line_spacing = 1.15
        st.paragraph_format.space_before = Pt(sb)
        st.paragraph_format.space_after = Pt(2)
        st.paragraph_format.left_indent = Cm(0)
        st.paragraph_format.first_line_indent = Cm(0)


def add_bottom_double_rule(paragraph) -> None:
    """Add a thick-over-thin double horizontal rule below the cover semester line."""
    pPr = paragraph._p.get_or_add_pPr()
    pBdr = parse_xml(
        f'<w:pBdr {nsdecls("w")}>'
        '  <w:bottom w:val="thickThinMediumGap" w:sz="18" w:space="6" w:color="000000"/>'
        "</w:pBdr>"
    )
    pPr.append(pBdr)


def set_table_borders(table, mode: str = "none") -> None:
    tblPr = table._tbl.tblPr
    existing = tblPr.find(qn("w:tblBorders"))
    if existing is not None:
        tblPr.remove(existing)
    if mode == "none":
        xml = (
            f'<w:tblBorders {nsdecls("w")}>'
            '  <w:top w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
            '  <w:left w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
            '  <w:bottom w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
            '  <w:right w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
            '  <w:insideH w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
            '  <w:insideV w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
            "</w:tblBorders>"
        )
    else:
        xml = (
            f'<w:tblBorders {nsdecls("w")}>'
            '  <w:top w:val="single" w:sz="4" w:space="0" w:color="000000"/>'
            '  <w:left w:val="single" w:sz="4" w:space="0" w:color="000000"/>'
            '  <w:bottom w:val="single" w:sz="4" w:space="0" w:color="000000"/>'
            '  <w:right w:val="single" w:sz="4" w:space="0" w:color="000000"/>'
            '  <w:insideH w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
            '  <w:insideV w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
            "</w:tblBorders>"
        )
    tblPr.append(parse_xml(xml))


def set_cell_margins(cell, top_pt: int = 5, bottom_pt: int = 5, left_pt: int = 6, right_pt: int = 6) -> None:
    tcPr = cell._tc.get_or_add_tcPr()
    existing = tcPr.find(qn("w:tcMar"))
    if existing is not None:
        tcPr.remove(existing)
    # 1 pt = 20 dxa (twips)
    tcMar = parse_xml(
        f'<w:tcMar {nsdecls("w")}>'
        f'  <w:top w:w="{top_pt * 20}" w:type="dxa"/>'
        f'  <w:bottom w:w="{bottom_pt * 20}" w:type="dxa"/>'
        f'  <w:left w:w="{left_pt * 20}" w:type="dxa"/>'
        f'  <w:right w:w="{right_pt * 20}" w:type="dxa"/>'
        "</w:tcMar>"
    )
    tcPr.append(tcMar)


def set_row_cant_split(row) -> None:
    trPr = row._tr.get_or_add_trPr()
    trPr.append(OxmlElement("w:cantSplit"))


def set_table_fixed_width(table, width_cm: float) -> None:
    table.autofit = False
    tblPr = table._tbl.tblPr
    tblW = tblPr.find(qn("w:tblW"))
    if tblW is not None:
        tblPr.remove(tblW)
    dxa = int(round(width_cm / 2.54 * 1440))
    tblPr.append(parse_xml(f'<w:tblW {nsdecls("w")} w:w="{dxa}" w:type="dxa"/>'))
    tblLayout = tblPr.find(qn("w:tblLayout"))
    if tblLayout is not None:
        tblPr.remove(tblLayout)
    tblPr.append(parse_xml(f'<w:tblLayout {nsdecls("w")} w:type="fixed"/>'))


def add_field(paragraph, instruction: str, font_size_pt: float = 12.0, bold: bool = False) -> None:
    r_begin = paragraph.add_run()
    set_run_font(r_begin, "Times New Roman", font_size_pt, bold=bold)
    fld_begin = OxmlElement("w:fldChar")
    fld_begin.set(qn("w:fldCharType"), "begin")
    fld_begin.set(qn("w:dirty"), "true")
    r_begin._r.append(fld_begin)

    r_instr = paragraph.add_run()
    set_run_font(r_instr, "Times New Roman", font_size_pt, bold=bold)
    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = f" {instruction} "
    r_instr._r.append(instr)

    r_sep = paragraph.add_run()
    set_run_font(r_sep, "Times New Roman", font_size_pt, bold=bold)
    fld_sep = OxmlElement("w:fldChar")
    fld_sep.set(qn("w:fldCharType"), "separate")
    r_sep._r.append(fld_sep)

    r_end = paragraph.add_run()
    set_run_font(r_end, "Times New Roman", font_size_pt, bold=bold)
    fld_end = OxmlElement("w:fldChar")
    fld_end.set(qn("w:fldCharType"), "end")
    r_end._r.append(fld_end)


def add_tc_field(paragraph, entry_text: str, level: int = 1) -> None:
    """Add an invisible Word TC field so multi-line chapter titles appear as one clean line in DAFTAR ISI."""
    escaped = entry_text.replace('"', '\\"')
    add_field(paragraph, f'TC "{escaped}" \\f C \\l {level}')


# ---------------------------------------------------------------------------
# Rich LaTeX inline parser
# ---------------------------------------------------------------------------

def clean_tex_escapes(text: str) -> str:
    text = text.replace("``", '"').replace("''", '"')
    text = text.replace("~", "\u00A0")
    text = text.replace("\\_", "_").replace("\\&", "&").replace("\\%", "%")
    text = text.replace("\\#", "#").replace("\\$", "$")
    text = re.sub(r"--+", "-", text)
    text = re.sub(r"\s+", " ", text)
    return text


def extract_brace_group(text: str, pos: int) -> tuple[str, int]:
    """Given pos pointing at '{', return (inner_content, index_after_closing_brace)."""
    assert text[pos] == "{"
    depth = 0
    i = pos
    while i < len(text):
        ch = text[i]
        if ch == "\\" and i + 1 < len(text):
            i += 2
            continue
        if ch == "{":
            depth += 1
        elif ch == "}":
            depth -= 1
            if depth == 0:
                return text[pos + 1 : i], i + 1
        i += 1
    return text[pos + 1 :], len(text)


def append_tex_runs(
    paragraph,
    tex: str,
    macros: dict[str, str],
    citations: dict[str, int],
    fig_labels: dict[str, str],
    *,
    base_size: float = 12.0,
    base_bold: bool = False,
    base_italic: bool = False,
    mono: bool = False,
) -> None:
    i = 0
    buf: list[str] = []

    def flush():
        if not buf:
            return
        raw = clean_tex_escapes("".join(buf))
        buf.clear()
        if not raw:
            return
        run = paragraph.add_run(raw)
        if mono:
            set_run_font(run, "Courier New", max(9.5, base_size - 1.5), bold=base_bold, italic=base_italic)
        else:
            set_run_font(run, "Times New Roman", base_size, bold=base_bold, italic=base_italic)

    n = len(tex)
    while i < n:
        ch = tex[i]
        if ch == "$":
            flush()
            end_m = tex.find("$", i + 1)
            if end_m == -1:
                buf.append(ch)
                i += 1
                continue
            math_body = tex[i + 1 : end_m].strip()
            # Render simple math tokens like K = 32 with italic variables and regular digits/operators
            for tok in re.split(r"([A-Za-z]+)", math_body):
                if not tok:
                    continue
                r = paragraph.add_run(tok)
                set_run_font(r, "Times New Roman", base_size, bold=base_bold, italic=tok.isalpha())
            i = end_m + 1
            continue

        if ch == "\\" and i + 1 < n:
            if tex[i + 1] in "_&%#$ ":
                buf.append(tex[i : i + 2] if tex[i + 1] != " " else " ")
                i += 2
                continue
            m = re.match(r"\\([A-Za-z]+)", tex[i:])
            if m:
                cmd = m.group(1)
                after = i + len(m.group(0))
                if cmd in ("textbf", "textit", "texttt") and after < n and tex[after] == "{":
                    flush()
                    inner, next_i = extract_brace_group(tex, after)
                    append_tex_runs(
                        paragraph,
                        inner,
                        macros,
                        citations,
                        fig_labels,
                        base_size=base_size,
                        base_bold=base_bold or (cmd == "textbf"),
                        base_italic=base_italic or (cmd == "textit"),
                        mono=mono or (cmd == "texttt"),
                    )
                    i = next_i
                    continue
                if cmd == "cite" and after < n and tex[after] == "{":
                    flush()
                    inner, next_i = extract_brace_group(tex, after)
                    nums = [str(citations[k.strip()]) for k in inner.split(",") if k.strip() in citations]
                    cite_str = "[" + ", ".join(nums) + "]"
                    r = paragraph.add_run(cite_str)
                    set_run_font(r, "Times New Roman", base_size, bold=base_bold, italic=base_italic)
                    i = next_i
                    continue
                if cmd == "ref" and after < n and tex[after] == "{":
                    flush()
                    inner, next_i = extract_brace_group(tex, after)
                    ref_val = fig_labels.get(inner.strip(), inner.strip())
                    r = paragraph.add_run(ref_val)
                    set_run_font(r, "Times New Roman", base_size, bold=base_bold, italic=base_italic)
                    i = next_i
                    continue
                if cmd in macros:
                    flush()
                    r = paragraph.add_run(macros[cmd])
                    set_run_font(r, "Times New Roman", base_size, bold=base_bold, italic=base_italic)
                    i = after
                    continue
                # Skip unknown zero-arg control sequences quietly
                i = after
                continue
        buf.append(ch)
        i += 1
    flush()


# ---------------------------------------------------------------------------
# Document Builders: Front Matter, Chapters, Figures, Code Blocks, Lampiran
# ---------------------------------------------------------------------------

def build_front_matter(doc: Document, macros: dict[str, str]) -> None:
    # --- PAGE 1: COVER ---
    def cover_line(text: str, size: float, bold: bool = True, sb: float = 0, sa: float = 0, double_rule: bool = False):
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.line_spacing = 1.15
        p.paragraph_format.first_line_indent = Cm(0)
        p.paragraph_format.space_before = Pt(sb)
        p.paragraph_format.space_after = Pt(sa)
        r = p.add_run(text)
        set_run_font(r, "Times New Roman", size, bold=bold)
        if double_rule:
            add_bottom_double_rule(p)
        return p

    cover_line(macros["JudulLaporan"], 14, bold=True, sb=0, sa=6)
    cover_line(macros["NamaPraktikum"], 14, bold=True, sb=0, sa=6)
    cover_line(macros["SemesterLaporan"], 14, bold=True, sb=0, sa=8, double_rule=True)

    cover_line("Disusun Oleh:", 12, bold=True, sb=34, sa=14)
    add_author_table(doc, macros)

    cover_line("Asisten Pembimbing:", 12, bold=True, sb=34, sa=6)
    cover_line(f"{macros['AsistenPembimbingNama']} ({macros['AsistenPembimbingNIM']})", 12, bold=False, sb=0, sa=34)

    p_logo = doc.add_paragraph()
    p_logo.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_logo.paragraph_format.first_line_indent = Cm(0)
    p_logo.paragraph_format.line_spacing = 1.0
    p_logo.paragraph_format.space_before = Pt(4)
    p_logo.paragraph_format.space_after = Pt(46)
    p_logo.add_run().add_picture(str(REPORT_DIR / "assets" / "logo-unram.png"), width=Cm(5.4))

    cover_line(macros["NamaProdi"], 14, bold=True, sb=10, sa=6)
    cover_line(macros["NamaFakultas"], 14, bold=True, sb=0, sa=6)
    cover_line(macros["NamaUniversitas"], 14, bold=True, sb=0, sa=6)
    cover_line(macros["TahunLaporan"], 14, bold=True, sb=0, sa=0)

    # --- PAGE 2: LEMBAR PENGESAHAN ---
    doc.add_page_break()
    cover_line("LEMBAR PENGESAHAN", 14, bold=True, sb=0, sa=6)
    cover_line(macros["JudulLaporan"], 14, bold=True, sb=0, sa=6)
    cover_line(macros["NamaPraktikum"], 14, bold=True, sb=0, sa=32)

    cover_line("Dikerjakan Oleh:", 12, bold=True, sb=0, sa=14)
    add_author_table(doc, macros)

    p_gap = doc.add_paragraph()
    p_gap.paragraph_format.first_line_indent = Cm(0)
    p_gap.paragraph_format.line_spacing = 1.0
    p_gap.paragraph_format.space_before = Pt(36)
    p_gap.paragraph_format.space_after = Pt(0)

    # 2-column signatory table (Dosen Pengampu left, Koordinator Asisten right)
    sig_tbl = doc.add_table(rows=5, cols=2)
    sig_tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    set_table_borders(sig_tbl, "none")
    set_table_fixed_width(sig_tbl, TEXT_WIDTH_CM)
    col_widths = [Cm(8.6), Cm(7.32)]

    sig_rows = [
        ("Mengetahui", ""),
        ("Dosen Pengampu,", "Koordinator Asisten,"),
        ("", ""),
        (f"({macros['DosenPengampuNama']})", f"({macros['KoordinatorAsistenNama']})"),
        (f"NIP: {macros['DosenPengampuNIP']}", f"NIM: {macros['KoordinatorAsistenNIM']}"),
    ]
    for r_idx, (left_txt, right_txt) in enumerate(sig_rows):
        row = sig_tbl.rows[r_idx]
        set_row_cant_split(row)
        if r_idx == 2:
            trPr = row._tr.get_or_add_trPr()
            trPr.append(parse_xml(f'<w:trHeight {nsdecls("w")} w:val="{int(2.35 / 2.54 * 1440)}" w:hRule="exact"/>'))
        for c_idx, txt in enumerate((left_txt, right_txt)):
            cell = row.cells[c_idx]
            cell.width = col_widths[c_idx]
            set_cell_margins(cell, 1, 1, 0, 0)
            p = cell.paragraphs[0]
            p.alignment = WD_ALIGN_PARAGRAPH.LEFT if c_idx == 0 else WD_ALIGN_PARAGRAPH.CENTER
            p.paragraph_format.first_line_indent = Cm(0)
            p.paragraph_format.line_spacing = 1.2
            p.paragraph_format.space_before = Pt(0)
            p.paragraph_format.space_after = Pt(2)
            r = p.add_run(txt)
            set_run_font(r, "Times New Roman", 12, bold=True)

    cover_line("Kepala Laboratorium Praktikum,", 12, bold=True, sb=46, sa=68)
    cover_line(f"({macros['KepalaLabNama']})", 12, bold=True, sb=0, sa=2)
    cover_line(f"NIP: {macros['KepalaLabNIP']}", 12, bold=True, sb=0, sa=0)

    # --- PAGE 3: DAFTAR ISI ---
    doc.add_page_break()
    cover_line("DAFTAR ISI", 12, bold=True, sb=0, sa=14)
    p_toc = doc.add_paragraph()
    p_toc.alignment = WD_ALIGN_PARAGRAPH.LEFT
    p_toc.paragraph_format.first_line_indent = Cm(0)
    p_toc.paragraph_format.line_spacing = 1.15
    p_toc.paragraph_format.space_before = Pt(0)
    p_toc.paragraph_format.space_after = Pt(0)
    # Collect Heading 2 (sections 1.1, 2.1, ...) + TC fields for BAB I-IV, DAFTAR PUSTAKA, LAMPIRAN
    add_field(p_toc, 'TOC \\o "2-2" \\f C \\h \\z \\u', font_size_pt=12.0)


def add_author_table(doc: Document, macros: dict[str, str]) -> None:
    tbl = doc.add_table(rows=3, cols=2)
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    set_table_borders(tbl, "none")
    set_table_fixed_width(tbl, 10.6)
    col_w = [Cm(6.9), Cm(3.7)]
    authors = [
        (macros["PenulisSatuNama"], f"({macros['PenulisSatuNIM']})"),
        (macros["PenulisDuaNama"], f"({macros['PenulisDuaNIM']})"),
        (macros["PenulisTigaNama"], f"({macros['PenulisTigaNIM']})"),
    ]
    for idx, (name, nim) in enumerate(authors):
        row = tbl.rows[idx]
        set_row_cant_split(row)
        for c_idx, txt in enumerate((name, nim)):
            cell = row.cells[c_idx]
            cell.width = col_w[c_idx]
            set_cell_margins(cell, 2, 2, 2, 2)
            p = cell.paragraphs[0]
            p.alignment = WD_ALIGN_PARAGRAPH.LEFT
            p.paragraph_format.first_line_indent = Cm(0)
            p.paragraph_format.line_spacing = 1.25
            p.paragraph_format.space_before = Pt(0)
            p.paragraph_format.space_after = Pt(2)
            r = p.add_run(txt)
            set_run_font(r, "Times New Roman", 12, bold=False)


def start_numbered_body_section(doc: Document) -> None:
    sec2 = doc.add_section(WD_SECTION.NEW_PAGE)
    sec2.page_width = Cm(21.0)
    sec2.page_height = Cm(29.7)
    sec2.top_margin = Cm(2.54)
    sec2.bottom_margin = Cm(2.54)
    sec2.left_margin = Cm(2.54)
    sec2.right_margin = Cm(2.54)
    sec2.header_distance = Cm(1.25)
    sec2.footer_distance = Cm(1.84)

    # Restart Arabic numbering at 1 on BAB I
    sectPr = sec2._sectPr
    pgNum = sectPr.find(qn("w:pgNumType"))
    if pgNum is not None:
        sectPr.remove(pgNum)
    sectPr.append(parse_xml(f'<w:pgNumType {nsdecls("w")} w:fmt="decimal" w:start="1"/>'))

    sec2.header.is_linked_to_previous = False
    sec2.footer.is_linked_to_previous = False
    fp = sec2.footer.paragraphs[0]
    fp.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    fp.paragraph_format.first_line_indent = Cm(0)
    fp.paragraph_format.space_before = Pt(0)
    fp.paragraph_format.space_after = Pt(0)
    add_field(fp, "PAGE", font_size_pt=12.0, bold=False)


def add_chapter_heading(doc: Document, chapter_num: int | None, title_upper: str, first_chapter: bool = False) -> None:
    if not first_chapter:
        doc.add_page_break()
    if chapter_num is not None:
        bab_label = f"BAB {ROMAN[chapter_num]}"
        p1 = doc.add_paragraph()
        p1.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p1.paragraph_format.first_line_indent = Cm(0)
        p1.paragraph_format.line_spacing = 1.2
        p1.paragraph_format.space_before = Pt(0)
        p1.paragraph_format.space_after = Pt(2)
        p1.paragraph_format.keep_with_next = True
        r1 = p1.add_run(bab_label)
        set_run_font(r1, "Times New Roman", 12, bold=True)
        add_tc_field(p1, f"{bab_label} {title_upper}", level=1)

        p2 = doc.add_paragraph()
        p2.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p2.paragraph_format.first_line_indent = Cm(0)
        p2.paragraph_format.line_spacing = 1.2
        p2.paragraph_format.space_before = Pt(0)
        p2.paragraph_format.space_after = Pt(14)
        p2.paragraph_format.keep_with_next = True
        r2 = p2.add_run(title_upper)
        set_run_font(r2, "Times New Roman", 12, bold=True)
    else:
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.first_line_indent = Cm(0)
        p.paragraph_format.line_spacing = 1.2
        p.paragraph_format.space_before = Pt(0)
        p.paragraph_format.space_after = Pt(14)
        p.paragraph_format.keep_with_next = True
        r = p.add_run(title_upper)
        set_run_font(r, "Times New Roman", 12, bold=True)
        add_tc_field(p, title_upper, level=1)


def add_framed_figure(
    doc: Document,
    img_path: Path,
    img_width_ratio: float,
    fig_number: str,
    caption_tex: str,
    macros: dict[str, str],
    citations: dict[str, int],
    fig_labels: dict[str, str],
) -> None:
    # 1x1 full-width thin black frame matching \framedtikz / \framedimage
    tbl = doc.add_table(rows=1, cols=1)
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    set_table_borders(tbl, "single")
    set_table_fixed_width(tbl, TEXT_WIDTH_CM)
    set_row_cant_split(tbl.rows[0])
    cell = tbl.rows[0].cells[0]
    cell.width = Cm(TEXT_WIDTH_CM)
    cell.vertical_alignment = WD_ALIGN_VERTICAL.CENTER
    set_cell_margins(cell, 5, 5, 6, 6)

    p_img = cell.paragraphs[0]
    p_img.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_img.paragraph_format.first_line_indent = Cm(0)
    p_img.paragraph_format.line_spacing = 1.0
    p_img.paragraph_format.space_before = Pt(0)
    p_img.paragraph_format.space_after = Pt(0)
    p_img.paragraph_format.keep_with_next = True

    inner_max_w = TEXT_WIDTH_CM - 0.55
    target_w = inner_max_w * min(1.0, img_width_ratio)
    with Image.open(img_path) as im:
        iw, ih = im.size
    # Cap tall diagrams (e.g., Gambar 2.3 / 2.4) so figure + caption fit comfortably on a single A4 page
    max_h_cm = 18.8
    aspect = ih / float(iw)
    if target_w * aspect > max_h_cm:
        target_w = max_h_cm / aspect
    p_img.add_run().add_picture(str(img_path), width=Cm(target_w))

    # Centered 10pt caption below figure
    p_cap = doc.add_paragraph()
    p_cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_cap.paragraph_format.first_line_indent = Cm(0)
    p_cap.paragraph_format.line_spacing = 1.15
    p_cap.paragraph_format.space_before = Pt(5)
    p_cap.paragraph_format.space_after = Pt(10)
    r_lbl = p_cap.add_run(f"Gambar {fig_number} ")
    set_run_font(r_lbl, "Times New Roman", 10.0, bold=True)
    append_tex_runs(p_cap, caption_tex, macros, citations, fig_labels, base_size=10.0, base_bold=False)


def add_framed_code_block(doc: Document, code_text: str, allow_page_split: bool = False, font_pt: float = 9.5) -> None:
    lines = code_text.replace("\r\n", "\n").replace("\r", "\n").rstrip("\n").split("\n")
    tbl = doc.add_table(rows=1, cols=1)
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    set_table_borders(tbl, "single")
    set_table_fixed_width(tbl, TEXT_WIDTH_CM)
    if not allow_page_split:
        set_row_cant_split(tbl.rows[0])
    cell = tbl.rows[0].cells[0]
    cell.width = Cm(TEXT_WIDTH_CM)
    set_cell_margins(cell, 5, 5, 7, 7)

    for idx, line in enumerate(lines):
        p = cell.paragraphs[0] if idx == 0 else cell.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.LEFT
        p.paragraph_format.first_line_indent = Cm(0)
        p.paragraph_format.line_spacing = 1.05
        p.paragraph_format.space_before = Pt(0)
        p.paragraph_format.space_after = Pt(0)
        # Preserve leading indentation cleanly in Word
        expanded = line.expandtabs(4)
        r = p.add_run(expanded if expanded else " ")
        set_run_font(r, "Courier New", font_pt, bold=False)

    # Small visual breathing space after framed listing
    p_after = doc.add_paragraph()
    p_after.paragraph_format.first_line_indent = Cm(0)
    p_after.paragraph_format.line_spacing = 1.0
    p_after.paragraph_format.space_before = Pt(0)
    p_after.paragraph_format.space_after = Pt(6)


def add_body_paragraph(
    doc: Document,
    tex: str,
    macros: dict[str, str],
    citations: dict[str, int],
    fig_labels: dict[str, str],
    *,
    indent_cm: float = 0.8,
    left_indent_cm: float = 0.0,
    space_after_pt: float = 0.0,
) -> None:
    p = doc.add_paragraph(style="Normal")
    p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    p.paragraph_format.line_spacing = 1.5
    p.paragraph_format.left_indent = Cm(left_indent_cm)
    p.paragraph_format.first_line_indent = Cm(indent_cm)
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(space_after_pt)
    append_tex_runs(p, tex.strip(), macros, citations, fig_labels, base_size=12.0)


def add_list_item(
    doc: Document,
    prefix: str,
    tex: str,
    macros: dict[str, str],
    citations: dict[str, int],
    fig_labels: dict[str, str],
    level: int = 0,
    line_spacing: float = 1.5,
) -> None:
    p = doc.add_paragraph(style="Normal")
    p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    p.paragraph_format.line_spacing = line_spacing
    base_left = 1.25 if level == 0 else 1.95
    hang = 0.65
    p.paragraph_format.left_indent = Cm(base_left)
    p.paragraph_format.first_line_indent = Cm(-hang)
    p.paragraph_format.tab_stops.add_tab_stop(Cm(base_left), WD_TAB_ALIGNMENT.LEFT)
    p.paragraph_format.space_before = Pt(1)
    p.paragraph_format.space_after = Pt(2)

    r_num = p.add_run(f"{prefix}\t")
    set_run_font(r_num, "Times New Roman", 12.0, bold=False)
    append_tex_runs(p, tex.strip(), macros, citations, fig_labels, base_size=12.0)


def parse_chapter_tex(
    doc: Document,
    chapter_num: int,
    tex_path: Path,
    macros: dict[str, str],
    citations: dict[str, int],
    fig_labels: dict[str, str],
    tikz_imgs: dict[str, Path],
    first_chapter: bool = False,
) -> None:
    raw = tex_path.read_text(encoding="utf-8")
    # Strip TeX comment lines cleanly
    lines = [ln for ln in raw.splitlines() if not ln.lstrip().startswith("%")]
    text = "\n".join(lines)
    # Remove harmless minipage wrappers around short Bab III lstlistings
    text = text.replace("\\noindent\\begin{minipage}{\\linewidth}", "")
    text = text.replace("\\end{minipage}", "")

    sec_num = 0
    sub_num = 0
    fig_num = 0

    # Tokenize top-level blocks cleanly
    i = 0
    n = len(text)
    para_buf: list[str] = []

    def flush_para():
        joined = " ".join(x.strip() for x in para_buf if x.strip()).strip()
        para_buf.clear()
        if joined:
            add_body_paragraph(doc, joined, macros, citations, fig_labels)

    def parse_enumerate(block: str, level: int = 0):
        # Remove optional [...] right after \begin{enumerate}
        b = block.lstrip()
        alpha_mode = False
        if b.startswith("["):
            end_opt = b.find("]")
            opt = b[1:end_opt]
            if "\\alph" in opt:
                alpha_mode = True
            b = b[end_opt + 1 :]

        # Split items at top-level \item (respecting nested \begin{enumerate}...\end{enumerate})
        items: list[str] = []
        depth = 0
        pos = 0
        curr_start = -1
        while pos < len(b):
            if b.startswith("\\begin{enumerate}", pos):
                depth += 1
                pos += len("\\begin{enumerate}")
                continue
            if b.startswith("\\end{enumerate}", pos):
                depth -= 1
                pos += len("\\end{enumerate}")
                continue
            if depth == 0 and b.startswith("\\item", pos) and (pos + 5 == len(b) or not b[pos + 5].isalpha()):
                if curr_start != -1:
                    items.append(b[curr_start:pos].strip())
                curr_start = pos + 5
                pos += 5
                continue
            pos += 1
        if curr_start != -1:
            items.append(b[curr_start:].strip())

        for idx, item_body in enumerate(items, start=1):
            label = f"{chr(ord('a') + idx - 1)}." if alpha_mode else f"{idx}."
            # Check for nested enumerate inside item_body
            nested_m = re.search(r"\\begin\{enumerate\}(.*)\\end\{enumerate\}", item_body, re.S)
            if nested_m:
                before = item_body[: nested_m.start()].strip()
                paras = [p.strip() for p in re.split(r"\n\s*\n", before) if p.strip()]
                if paras:
                    add_list_item(doc, label, paras[0], macros, citations, fig_labels, level=level)
                    for extra in paras[1:]:
                        add_body_paragraph(
                            doc, extra, macros, citations, fig_labels, indent_cm=0.0, left_indent_cm=1.25, space_after_pt=2
                        )
                parse_enumerate(nested_m.group(1), level=level + 1)
            else:
                paras = [p.strip() for p in re.split(r"\n\s*\n", item_body) if p.strip()]
                if paras:
                    add_list_item(doc, label, paras[0], macros, citations, fig_labels, level=level)
                    for extra in paras[1:]:
                        add_body_paragraph(
                            doc, extra, macros, citations, fig_labels, indent_cm=0.0, left_indent_cm=1.25, space_after_pt=2
                        )

    while i < n:
        # Skip blank lines -> flush paragraph
        if text[i] == "\n":
            j = i
            nl_count = 0
            while j < n and text[j] in " \t\r\n":
                if text[j] == "\n":
                    nl_count += 1
                j += 1
            if nl_count >= 2:
                flush_para()
            else:
                para_buf.append(" ")
            i = j
            continue

        if text.startswith("\\chapter{", i):
            flush_para()
            title, i = extract_brace_group(text, i + len("\\chapter"))
            add_chapter_heading(doc, chapter_num, title.strip().upper(), first_chapter=first_chapter)
            continue

        if text.startswith("\\section{", i):
            flush_para()
            sec_num += 1
            sub_num = 0
            title, i = extract_brace_group(text, i + len("\\section"))
            p = doc.add_paragraph(style="Heading 2")
            r_num = p.add_run(f"{chapter_num}.{sec_num} ")
            set_run_font(r_num, "Times New Roman", 12.0, bold=True)
            append_tex_runs(p, title.strip(), macros, citations, fig_labels, base_size=12.0, base_bold=True)
            continue

        if text.startswith("\\subsection{", i):
            flush_para()
            sub_num += 1
            title, i = extract_brace_group(text, i + len("\\subsection"))
            p = doc.add_paragraph(style="Heading 3")
            r_num = p.add_run(f"{chapter_num}.{sec_num}.{sub_num} ")
            set_run_font(r_num, "Times New Roman", 12.0, bold=True)
            append_tex_runs(p, title.strip(), macros, citations, fig_labels, base_size=12.0, base_bold=True)
            continue

        if text.startswith("\\begin{figure}", i):
            flush_para()
            end_fig = text.find("\\end{figure}", i)
            block = text[i : end_fig + len("\\end{figure}")]
            i = end_fig + len("\\end{figure}")
            fig_num += 1
            cap_m = re.search(r"\\caption\{", block)
            caption_tex = extract_brace_group(block, cap_m.end() - 1)[0] if cap_m else ""
            tikz_m = re.search(r"\\framedtikz\{\\input\{([^}]+)\}\}", block)
            img_m = re.search(r"\\framedimage\{([^}]+)\}\{([^}]+)\}", block)
            if tikz_m:
                img_path = tikz_imgs[tikz_m.group(1).strip()]
                add_framed_figure(doc, img_path, 0.98, f"{chapter_num}.{fig_num}", caption_tex, macros, citations, fig_labels)
            elif img_m:
                ratio = float(img_m.group(1).strip())
                img_path = REPORT_DIR / img_m.group(2).strip()
                add_framed_figure(doc, img_path, ratio, f"{chapter_num}.{fig_num}", caption_tex, macros, citations, fig_labels)
            continue

        if text.startswith("\\begin{lstlisting}", i):
            flush_para()
            start_code = i + len("\\begin{lstlisting}")
            end_code = text.find("\\end{lstlisting}", start_code)
            code_body = text[start_code:end_code].strip("\n")
            add_framed_code_block(doc, code_body, allow_page_split=False, font_pt=10.0)
            i = end_code + len("\\end{lstlisting}")
            continue

        if text.startswith("\\begin{enumerate}", i):
            flush_para()
            depth = 1
            pos = i + len("\\begin{enumerate}")
            body_start = pos
            while pos < n and depth > 0:
                if text.startswith("\\begin{enumerate}", pos):
                    depth += 1
                    pos += len("\\begin{enumerate}")
                elif text.startswith("\\end{enumerate}", pos):
                    depth -= 1
                    if depth == 0:
                        body_end = pos
                    pos += len("\\end{enumerate}")
                else:
                    pos += 1
            parse_enumerate(text[body_start:body_end], level=0)
            i = pos
            continue

        # Accumulate regular character
        next_nl = text.find("\n", i)
        if next_nl == -1:
            para_buf.append(text[i:])
            break
        para_buf.append(text[i:next_nl])
        i = next_nl
    flush_para()


def build_daftar_pustaka(doc: Document, macros: dict[str, str], citations: dict[str, int], fig_labels: dict[str, str]) -> None:
    add_chapter_heading(doc, None, "DAFTAR PUSTAKA")
    raw = (CHAPTERS_DIR / "daftar_pustaka.tex").read_text(encoding="utf-8")
    bib_m = re.search(r"\\begin\{thebibliography\}\{[^}]+\}(.*)\\end\{thebibliography\}", raw, re.S)
    if not bib_m:
        return
    body = bib_m.group(1)
    entries = re.split(r"\\bibitem\{[^}]+\}", body)[1:]
    for idx, entry in enumerate(entries, start=1):
        clean = " ".join(ln.strip() for ln in entry.splitlines() if ln.strip())
        p = doc.add_paragraph(style="Normal")
        p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
        p.paragraph_format.line_spacing = 1.15
        p.paragraph_format.left_indent = Cm(1.0)
        p.paragraph_format.first_line_indent = Cm(-1.0)
        p.paragraph_format.tab_stops.add_tab_stop(Cm(1.0), WD_TAB_ALIGNMENT.LEFT)
        p.paragraph_format.space_before = Pt(0)
        p.paragraph_format.space_after = Pt(6)
        r_idx = p.add_run(f"[{idx}]\t")
        set_run_font(r_idx, "Times New Roman", 12.0, bold=False)
        append_tex_runs(p, clean, macros, citations, fig_labels, base_size=12.0)


def build_lampiran(doc: Document, macros: dict[str, str], citations: dict[str, int], fig_labels: dict[str, str]) -> None:
    add_chapter_heading(doc, None, "LAMPIRAN")
    raw = (CHAPTERS_DIR / "lampiran.tex").read_text(encoding="utf-8")

    # Intro paragraph right before \begin{singlespace}
    intro_m = re.search(r"\\vspace\{6pt\}\s*(.*?)\\begin\{singlespace\}", raw, re.S)
    if intro_m:
        intro = " ".join(ln.strip() for ln in intro_m.group(1).splitlines() if ln.strip())
        add_body_paragraph(doc, intro, macros, citations, fig_labels, space_after_pt=8)

    # Extract each \item <title> followed by \lstinputlisting[...]{<relpath>}
    pattern = re.compile(
        r"\\item\s+(.*?)\s*\\lstinputlisting(?:\[[^\]]*\])?\{([^}]+)\}",
        re.S,
    )
    for idx, m in enumerate(pattern.finditer(raw), start=1):
        title_tex = " ".join(ln.strip() for ln in m.group(1).splitlines() if ln.strip())
        rel_path = m.group(2).strip()
        src_path = (REPORT_DIR / rel_path).resolve()

        p_hdr = doc.add_paragraph(style="Normal")
        p_hdr.alignment = WD_ALIGN_PARAGRAPH.LEFT
        p_hdr.paragraph_format.line_spacing = 1.15
        p_hdr.paragraph_format.left_indent = Cm(0.8)
        p_hdr.paragraph_format.first_line_indent = Cm(-0.8)
        p_hdr.paragraph_format.tab_stops.add_tab_stop(Cm(0.8), WD_TAB_ALIGNMENT.LEFT)
        p_hdr.paragraph_format.space_before = Pt(8)
        p_hdr.paragraph_format.space_after = Pt(4)
        p_hdr.paragraph_format.keep_with_next = True
        r_num = p_hdr.add_run(f"{idx}.\t")
        set_run_font(r_num, "Times New Roman", 12.0, bold=True)
        append_tex_runs(p_hdr, title_tex, macros, citations, fig_labels, base_size=12.0, base_bold=False)

        code = src_path.read_text(encoding="utf-8")
        add_framed_code_block(doc, code, allow_page_split=True, font_pt=9.5)


def run_word_com_finalize(docx_path: Path, export_pdf_path: Path | None = None) -> int:
    """Open docx in headless Microsoft Word, verify CompatibilityMode==15, update live TOC, and optionally export PDF."""
    import win32com.client  # type: ignore

    word = win32com.client.DispatchEx("Word.Application")
    word.Visible = False
    word.DisplayAlerts = 0
    doc = None
    try:
        doc = word.Documents.Open(str(docx_path.resolve()))
        compat_mode = int(doc.CompatibilityMode)
        doc.Repaginate()
        doc.Fields.Update()
        for idx in range(1, doc.TablesOfContents.Count + 1):
            doc.TablesOfContents(idx).Update()
        # Re-assert Times New Roman 12pt and Bold on TOC 1 (BAB / DAFTAR PUSTAKA / LAMPIRAN)
        for toc_idx in range(1, doc.TablesOfContents.Count + 1):
            toc_rng = doc.TablesOfContents(toc_idx).Range
            toc_rng.Font.Name = "Times New Roman"
            toc_rng.Font.Size = 12
            toc_rng.Font.Color = 0
            for p_idx in range(1, toc_rng.Paragraphs.Count + 1):
                para = toc_rng.Paragraphs(p_idx)
                style_name = str(para.Style.NameLocal)
                if style_name == "TOC 1":
                    para.Range.Font.Bold = True
                elif style_name == "TOC 2":
                    para.Range.Font.Bold = False
                    para.Format.LeftIndent = 0
        doc.Save()
        if export_pdf_path is not None:
            export_pdf_path.parent.mkdir(parents=True, exist_ok=True)
            doc.ExportAsFixedFormat(str(export_pdf_path.resolve()), 17)  # 17 = wdExportFormatPDF
        return compat_mode
    finally:
        if doc is not None:
            doc.Close(False)
        word.Quit()


def main() -> None:
    parser = argparse.ArgumentParser(description="Build 1:1 native Word 2013+/365 .docx from modular .tex report.")
    parser.add_argument("--no-word", action="store_true", help="Skip headless Microsoft Word COM TOC refresh.")
    parser.add_argument("--export-pdf", type=Path, default=None, help="Optional path for Word-exported verification PDF.")
    args = parser.parse_args()

    macros = load_metadata()
    citations = load_citation_numbers()
    fig_labels = load_figure_labels()

    tmp_dir = Path(tempfile.mkdtemp(prefix="chess_legends_docx_"))
    try:
        tikz_imgs = extract_tikz_diagrams_300dpi(SOURCE_PDF, tmp_dir)

        doc = Document()
        set_modern_word_settings(doc)
        configure_document_styles(doc)

        # Section 1: Front Matter (Unnumbered Cover, Lembar Pengesahan, Daftar Isi)
        build_front_matter(doc, macros)

        # Section 2: Numbered Body (Arabic 1, 2, 3... at bottom-right)
        start_numbered_body_section(doc)
        chapters = [
            (1, CHAPTERS_DIR / "bab1_pendahuluan.tex"),
            (2, CHAPTERS_DIR / "bab2_analisis_desain.tex"),
            (3, CHAPTERS_DIR / "bab3_implementasi.tex"),
            (4, CHAPTERS_DIR / "bab4_penutup.tex"),
        ]
        for ch_num, ch_path in chapters:
            parse_chapter_tex(
                doc,
                ch_num,
                ch_path,
                macros,
                citations,
                fig_labels,
                tikz_imgs,
                first_chapter=(ch_num == 1),
            )

        build_daftar_pustaka(doc, macros, citations, fig_labels)
        build_lampiran(doc, macros, citations, fig_labels)

        doc.save(str(OUTPUT_DOCX))
        print(f"WROTE: {OUTPUT_DOCX} ({OUTPUT_DOCX.stat().st_size:,} bytes)")

        if not args.no_word:
            compat = run_word_com_finalize(OUTPUT_DOCX, args.export_pdf)
            print(f"WORD COM VERIFIED: CompatibilityMode={compat} (expected 15; zero Compatibility Mode banner)")
            if compat != 15:
                raise RuntimeError(f"Unexpected Word CompatibilityMode={compat}; expected 15")
            if args.export_pdf:
                print(f"EXPORTED WORD VERIFICATION PDF: {args.export_pdf}")
    finally:
        shutil.rmtree(tmp_dir, ignore_errors=True)


if __name__ == "__main__":
    main()
