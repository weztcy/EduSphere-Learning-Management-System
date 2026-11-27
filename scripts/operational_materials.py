"""Create the course materials stored in the EduSphere file volume."""

import subprocess
import textwrap
from io import BytesIO
from xml.sax.saxutils import escape

from imageio_ffmpeg import get_ffmpeg_exe
from PIL import Image, ImageDraw, ImageFont
from reportlab.lib import colors
from reportlab.lib.enums import TA_LEFT
from reportlab.lib.styles import ParagraphStyle
from reportlab.pdfgen.canvas import Canvas
from reportlab.platypus import Paragraph

PALETTES = [
    ("#142D3C", "#64E3BD"),
    ("#192848", "#91B9FF"),
    ("#442436", "#FFAAAD"),
    ("#382B24", "#F8C68B"),
    ("#303255", "#D9BAFF"),
    ("#3D2646", "#FFC1DD"),
    ("#143932", "#91DBA1"),
    ("#382C52", "#E4D5AA"),
    ("#203042", "#8FDCFF"),
    ("#4C2A29", "#FFB493"),
    ("#213645", "#91DDDD"),
    ("#30364B", "#E3C3F7"),
]


def cover(case, palette, index):
    bg, accent = palette
    image = Image.new("RGB", (840, 460), bg)
    draw = ImageDraw.Draw(image)
    for x in range(510, 840, 28):
        for y in range(22, 448, 28):
            draw.ellipse((x, y, x + 2, y + 2), fill=accent)
    if index % 3 == 0:
        for i in range(5):
            height = 60 + (i * 37 + index * 19) % 195
            x = 515 + i * 57
            draw.rounded_rectangle((x, 385 - height, x + 40, 385), 8, fill=accent)
        draw.line((492, 386, 821, 386), fill=accent, width=3)
    elif index % 3 == 1:
        points = [
            (530 + i * 62, 260 + (i * 58 + index * 13) % 141 - i * 28) for i in range(5)
        ]
        draw.line(points, fill=accent, width=7, joint="curve")
        for x, y in points:
            draw.ellipse(
                (x - 11, y - 11, x + 11, y + 11), fill=accent, outline=bg, width=4
            )
    else:
        for i in range(3):
            x, y = 522 + i * 84, 105 + (i % 2) * 135
            draw.rounded_rectangle(
                (x, y, x + 105, y + 92), 13, fill=bg, outline=accent, width=4
            )
            for dy in (24, 43, 62):
                draw.line((x + 17, y + dy, x + 85, y + dy), fill=accent, width=3)
    label = ImageFont.load_default(size=23)
    title = ImageFont.load_default(size=52)
    draw.text((46, 50), case.track, font=label, fill=accent)
    draw.multiline_text(
        (46, 113), textwrap.fill(case.title, 17), font=title, fill="white", spacing=9
    )
    out = BytesIO()
    image.save(out, "JPEG", quality=83, optimize=True)
    return out.getvalue()


def paragraph(canvas, content, x, top, width, size, leading, color, bold=False):
    style = ParagraphStyle(
        "material",
        fontName="Helvetica-Bold" if bold else "Helvetica",
        fontSize=size,
        leading=leading,
        textColor=colors.HexColor(color),
        alignment=TA_LEFT,
    )
    block = Paragraph(escape(content), style)
    _, height = block.wrap(width, top)
    block.drawOn(canvas, x, top - height)
    return top - height


def material(case, palette, slides=False):
    bg, accent = palette
    width, height = (720, 405) if slides else (595, 842)
    out = BytesIO()
    pdf = Canvas(out, pagesize=(width, height), invariant=True, pageCompression=1)
    pdf.setTitle(case.title)
    pdf.setAuthor("EduSphere")
    sections = [
        (
            "Situasi dan data awal",
            f"Tim menghadapi situasi berikut: {case.scene}. Dari catatan operasional diketahui bahwa {case.evidence}.",
        ),
        (
            "Langkah yang diusulkan",
            f"Mulai dari data yang dapat diperiksa, kemudian {case.action}. Catat satu asumsi yang dapat mengubah keputusan.",
        ),
        (
            "Hasil kerja",
            f"Siapkan {case.output}. Sertakan dasar perhitungan, satu alternatif yang dipertimbangkan, dan cara menilai hasil percobaan.",
        ),
    ]
    if slides:
        for i, (heading, detail) in enumerate(sections, 1):
            pdf.setFillColor(colors.HexColor(bg))
            pdf.rect(0, 0, width, height, fill=1, stroke=0)
            pdf.setFillColor(colors.HexColor(accent))
            pdf.rect(53, 71, 90, 4, fill=1, stroke=0)
            paragraph(pdf, case.title, 53, 355, 610, 14, 19, accent, True)
            paragraph(pdf, heading, 53, 296, 610, 34, 39, "#FFFFFF", True)
            paragraph(pdf, detail, 53, 225, 610, 20, 28, "#FFFFFF")
            paragraph(pdf, str(i).zfill(2), 644, 58, 45, 13, 17, accent)
            pdf.showPage()
    else:
        pdf.setFillColor(colors.HexColor(bg))
        pdf.rect(0, height - 213, width, 213, fill=1, stroke=0)
        paragraph(
            pdf, "Lembar kerja  /  " + case.track, 48, 787, 500, 13, 19, accent, True
        )
        paragraph(pdf, case.title, 48, 741, 488, 30, 36, "#FFFFFF", True)
        top = 588
        for heading, detail in sections:
            top = paragraph(pdf, heading, 49, top, 493, 15, 19, bg, True)
            top = paragraph(pdf, detail, 49, top - 10, 490, 12, 18, "#202C39") - 33
        top = paragraph(pdf, "Catatan penelaahan", 49, top, 493, 15, 19, bg, True)
        pdf.setStrokeColor(colors.HexColor("#D1D9E0"))
        for offset in (27, 56, 85):
            pdf.line(49, top - offset, 545, top - offset)
        paragraph(pdf, "EduSphere  /  Materi praktik", 49, 65, 430, 11, 15, bg)
        pdf.showPage()
    pdf.save()
    return out.getvalue()


def briefing_video(case, palette):
    bg, accent = palette
    frames = []
    for label, heading, body in [
        ("Konteks", case.title, f"Situasi: {case.scene}."),
        ("Bukti", "Apa yang terjadi?", case.evidence.capitalize() + "."),
        ("Keputusan", "Apa yang perlu dicoba?", case.action.capitalize() + "."),
        ("Latihan", "Apa yang perlu dikumpulkan?", case.output.capitalize() + "."),
    ]:
        frame = Image.new("RGB", (720, 404), bg)
        draw = ImageDraw.Draw(frame)
        draw.text(
            (45, 42), label.upper(), fill=accent, font=ImageFont.load_default(size=23)
        )
        draw.multiline_text(
            (45, 93),
            textwrap.fill(heading, 31),
            fill="white",
            font=ImageFont.load_default(size=41),
            spacing=6,
        )
        draw.multiline_text(
            (45, 235),
            textwrap.fill(body, 53),
            fill="white",
            font=ImageFont.load_default(size=27),
            spacing=8,
        )
        for i in range(4):
            x = 45 + 43 * i
            draw.rectangle(
                (x, 362, x + 31, 366), fill=accent if i <= len(frames) else "white"
            )
        frames.append(frame.tobytes())
    return subprocess.run(
        [
            get_ffmpeg_exe(),
            "-hide_banner",
            "-loglevel",
            "error",
            "-f",
            "rawvideo",
            "-pixel_format",
            "rgb24",
            "-video_size",
            "720x404",
            "-framerate",
            "1/5",
            "-i",
            "-",
            "-vf",
            "fps=12",
            "-c:v",
            "libx264",
            "-threads",
            "2",
            "-pix_fmt",
            "yuv420p",
            "-movflags",
            "frag_keyframe+empty_moov",
            "-f",
            "mp4",
            "-",
        ],
        input=b"".join(frames),
        capture_output=True,
        check=True,
    ).stdout
