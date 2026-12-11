#!/usr/bin/env python3
"""
Générateur de PDF de test pour Signet (parcours AVD J2/J3 et relecture).

Usage :
  uv run --with pikepdf python -I tools/generate_test_pdfs.py --out <repertoire>

Fichiers produits :
  1. signet_j3_1000p.pdf   — 1 000 pages, sommaire (/Outlines), lien interne p. 1 -> p. 142,
                             marges asymétriques pair/impair, texte français accentué (25 000+
                             occurrences de « demonstration », occurrences de « vérification »
                             aux pages 142 et 600), photographie couleur RGB aux pages 1 et 2.
  2. signet_j3_doc2.pdf    — 12 pages (« Cahier des gravures », onglet 2).
  3. signet_j3_doc3.pdf    — 8 pages (« Notes d'atelier », onglet 3).
  4. signet_j3_protected.pdf — 4 pages chiffrées AES-128 (mot de passe : « signet2026 »).
"""

from __future__ import annotations

import argparse
import math
import pathlib
import zlib


def pdf_escape(text: str) -> bytes:
    """Encode en WinAnsi (CP1252) et échappe les parenthèses / antislashs PDF."""
    raw = text.encode("cp1252", errors="replace")
    out = bytearray()
    for b in raw:
        if b in (ord("\\"), ord("("), ord(")")):
            out.append(ord("\\"))
        out.append(b)
    return bytes(out)


def build_rgb_photo_stream(width: int = 96, height: int = 64) -> bytes:
    """Fabrique une photographie synthétique très saturée (ciel bleu, montagne, soleil orange, forêt)."""
    pixels = bytearray(width * height * 3)
    idx = 0
    for y in range(height):
        for x in range(width):
            nx = x / float(width)
            ny = y / float(height)
            # Disque solaire doré en haut à droite
            dx = nx - 0.76
            dy = (ny - 0.25) * (height / float(width))
            if dx * dx + dy * dy < 0.018:
                r, g, b = 248, 178, 38
            elif ny < 0.55:
                # Dégradé de ciel bleu profond
                r = int(28 + 70 * ny)
                g = int(112 + 95 * ny)
                b = int(218 + 30 * ny)
            elif ny < 0.72 + 0.08 * math.sin(nx * 10.0):
                # Crête ocre / terre cuite
                r = int(188 - 35 * (ny - 0.55))
                g = int(96 + 22 * math.cos(nx * 8.0))
                b = int(58)
            else:
                # Prairie verte vibrante
                r = int(38 + 20 * math.sin(nx * 14.0))
                g = int(156 + 32 * (1.0 - ny))
                b = int(64)
            pixels[idx] = max(0, min(255, r))
            pixels[idx + 1] = max(0, min(255, g))
            pixels[idx + 2] = max(0, min(255, b))
            idx += 3
    return zlib.compress(bytes(pixels))


class SimplePdfBuilder:
    def __init__(self) -> None:
        self.objects: list[bytes] = []

    def add_obj(self, body: bytes) -> int:
        self.objects.append(body)
        return len(self.objects)

    def set_obj(self, obj_id: int, body: bytes) -> None:
        self.objects[obj_id - 1] = body

    def write(self, path: pathlib.Path, root_id: int) -> None:
        buf = bytearray(b"%PDF-1.4\n%\xe2\xe3\xcf\xd3\n")
        offsets = [0]
        for i, body in enumerate(self.objects, start=1):
            offsets.append(len(buf))
            buf.extend(f"{i} 0 obj\n".encode("ascii"))
            buf.extend(body)
            if not body.endswith(b"\n"):
                buf.extend(b"\n")
            buf.extend(b"endobj\n")

        xref_pos = len(buf)
        buf.extend(f"xref\n0 {len(self.objects) + 1}\n".encode("ascii"))
        buf.extend(b"0000000000 65535 f \n")
        for off in offsets[1:]:
            buf.extend(f"{off:010d} 00000 n \n".encode("ascii"))

        buf.extend(
            (
                f"trailer\n<< /Size {len(self.objects) + 1} /Root {root_id} 0 R >>\n"
                f"startxref\n{xref_pos}\n%%EOF\n"
            ).encode("ascii")
        )
        path.write_bytes(bytes(buf))


def generate_1000p_pdf(dest: pathlib.Path) -> None:
    pdf = SimplePdfBuilder()
    catalog_id = pdf.add_obj(b"")
    pages_id = pdf.add_obj(b"")
    font_regular_id = pdf.add_obj(
        b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>"
    )
    font_bold_id = pdf.add_obj(
        b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>"
    )

    photo_data = build_rgb_photo_stream(96, 64)
    photo_id = pdf.add_obj(
        f"<< /Type /XObject /Subtype /Image /Width 96 /Height 64 /ColorSpace /DeviceRGB "
        f"/BitsPerComponent 8 /Filter /FlateDecode /Length {len(photo_data)} >>\nstream\n".encode("ascii")
        + photo_data
        + b"\nendstream"
    )

    page_count = 1000
    page_ids: list[int] = [pdf.add_obj(b"") for _ in range(page_count)]
    link_annot_id = pdf.add_obj(b"")

    for i in range(page_count):
        page_num = i + 1
        # Marges asymétriques recto (impaire -> marge gauche large) / verso (paire -> marge droite large)
        left_x = 126 if (page_num % 2 == 1) else 58
        cmds: list[bytes] = []

        # En-tête de page
        cmds.append(b"BT /F2 18 Tf " + f"{left_x} 735 Td (".encode("ascii") + pdf_escape(f"Chapitre · Page {page_num}") + b") Tj ET")

        if page_num == 1:
            cmds.append(
                b"BT /F1 12 Tf "
                + f"{left_x} 700 Td (".encode("ascii")
                + pdf_escape("Cahier de référence Signet : lecture fluide, liens internes et photo couleur.")
                + b") Tj ET"
            )
            # Lien interne visible vers la page 142
            cmds.append(b"0.45 0.20 0.59 rg " + f"{left_x} 660 280 24 re f 0 0 0 rg".encode("ascii"))
            cmds.append(
                b"BT 1 1 1 rg /F2 12 Tf "
                + f"{left_x + 12} 668 Td (".encode("ascii")
                + pdf_escape("Aller directement à la page 142")
                + b") Tj 0 0 0 rg ET"
            )
            # Paragraphes avec césure pour tester le mode Texte / Reflow
            cmds.append(
                b"BT /F1 12 Tf "
                + f"{left_x} 625 Td (".encode("ascii")
                + pdf_escape("L'atelier de reliure assemble chaque cahier avec une archi-")
                + b") Tj 0 -16 Td ("
                + pdf_escape("tecture rigoureuse et un ruban signet cousu en tête.")
                + b") Tj 0 -24 Td ("
                + pdf_escape("En mode Texte, les paragraphes se recomposent librement")
                + b") Tj 0 -16 Td ("
                + pdf_escape("pour demeurer lisibles à 200 % sans défilement latéral.")
                + b") Tj ET"
            )
            # Photographie couleur RGB (préservation en mode Sombre malin)
            cmds.append(f"q 300 0 0 200 {left_x} 310 cm /Im1 Do Q".encode("ascii"))
            cmds.append(
                b"BT /F1 10 Tf "
                + f"{left_x} 292 Td (".encode("ascii")
                + pdf_escape("Photographie témoin couleur (préservée en mode Sombre malin).")
                + b") Tj ET"
            )
        elif page_num == 2:
            cmds.append(
                b"BT /F1 12 Tf "
                + f"{left_x} 700 Td (".encode("ascii")
                + pdf_escape("Page verso (paire) : marge intérieure inversée pour le recadrage pair/impair.")
                + b") Tj ET"
            )
            cmds.append(f"q 300 0 0 200 {left_x} 420 cm /Im1 Do Q".encode("ascii"))
        elif page_num in (142, 600):
            cmds.append(
                b"BT /F2 14 Tf "
                + f"{left_x} 700 Td (".encode("ascii")
                + pdf_escape(f"Repère de vérification exacte — page {page_num}")
                + b") Tj ET"
            )
            cmds.append(
                b"BT /F1 12 Tf "
                + f"{left_x} 670 Td (".encode("ascii")
                + pdf_escape("Ce paragraphe contient le mot vérification avec accent aigu.")
                + b") Tj ET"
            )

        # 25 occurrences de « démonstration » par page => 25 000 occurrences sur 1 000 pages
        y = 240 if page_num == 1 else 620
        lines = [
            "démonstration démonstration démonstration démonstration démonstration",
            "démonstration démonstration démonstration démonstration démonstration",
            "démonstration démonstration démonstration démonstration démonstration",
            "démonstration démonstration démonstration démonstration démonstration",
            "démonstration démonstration démonstration démonstration démonstration",
        ]
        cmds.append(b"BT /F1 10 Tf " + f"{left_x} {y} Td".encode("ascii"))
        for k, line in enumerate(lines):
            if k > 0:
                cmds.append(b"0 -15 Td")
            cmds.append(b"(" + pdf_escape(line) + b") Tj")
        cmds.append(b"ET")

        stream_bytes = zlib.compress(b"\n".join(cmds))
        content_id = pdf.add_obj(
            f"<< /Length {len(stream_bytes)} /Filter /FlateDecode >>\nstream\n".encode("ascii")
            + stream_bytes
            + b"\nendstream"
        )

        resources = f"<< /Font << /F1 {font_regular_id} 0 R /F2 {font_bold_id} 0 R >>"
        if page_num in (1, 2):
            resources += f" /XObject << /Im1 {photo_id} 0 R >>"
        resources += " >>"

        annots = f" /Annots [{link_annot_id} 0 R]" if page_num == 1 else ""
        pdf.set_obj(
            page_ids[i],
            (
                f"<< /Type /Page /Parent {pages_id} 0 R /MediaBox [0 0 595 842] "
                f"/Resources {resources} /Contents {content_id} 0 R{annots} >>"
            ).encode("ascii"),
        )

    # Lien interne p. 1 -> p. 142 (index 141)
    pdf.set_obj(
        link_annot_id,
        (
            f"<< /Type /Annot /Subtype /Link /Rect [126 660 406 684] "
            f"/Border [0 0 0] /Dest [{page_ids[141]} 0 R /Fit] >>"
        ).encode("ascii"),
    )

    # Sommaire (/Outlines) à 4 entrées
    outlines_id = pdf.add_obj(b"")
    entries = [
        ("Introduction et photographie", 0),
        ("Chapitre II — Vérification", 141),
        ("Chapitre III — Milieu du cahier", 499),
        ("Annexe finale", 999),
    ]
    item_ids = [pdf.add_obj(b"") for _ in entries]
    for idx, (title, target_page) in enumerate(entries):
        parts = [
            # Chaîne texte PDF hors flux de contenu : UTF-16BE avec BOM, pas WinAnsi.
            b"/Title <FEFF" + title.encode("utf-16-be").hex().upper().encode("ascii") + b">",
            f"/Parent {outlines_id} 0 R".encode("ascii"),
            f"/Dest [{page_ids[target_page]} 0 R /Fit]".encode("ascii"),
        ]
        if idx > 0:
            parts.append(f"/Prev {item_ids[idx - 1]} 0 R".encode("ascii"))
        if idx + 1 < len(entries):
            parts.append(f"/Next {item_ids[idx + 1]} 0 R".encode("ascii"))
        pdf.set_obj(item_ids[idx], b"<< " + b" ".join(parts) + b" >>")

    pdf.set_obj(
        outlines_id,
        f"<< /Type /Outlines /First {item_ids[0]} 0 R /Last {item_ids[-1]} 0 R /Count {len(entries)} >>".encode("ascii"),
    )

    kids = " ".join(f"{pid} 0 R" for pid in page_ids)
    pdf.set_obj(pages_id, f"<< /Type /Pages /Kids [{kids}] /Count {page_count} >>".encode("ascii"))
    pdf.set_obj(
        catalog_id,
        f"<< /Type /Catalog /Pages {pages_id} 0 R /Outlines {outlines_id} 0 R >>".encode("ascii"),
    )
    pdf.write(dest, catalog_id)


def generate_simple_pdf(dest: pathlib.Path, title: str, page_count: int) -> None:
    pdf = SimplePdfBuilder()
    catalog_id = pdf.add_obj(b"")
    pages_id = pdf.add_obj(b"")
    font_regular_id = pdf.add_obj(
        b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>"
    )
    font_bold_id = pdf.add_obj(
        b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>"
    )
    page_ids = [pdf.add_obj(b"") for _ in range(page_count)]

    for i in range(page_count):
        num = i + 1
        stream_text = (
            b"BT /F2 20 Tf 72 740 Td ("
            + pdf_escape(title)
            + b") Tj /F1 13 Tf 0 -36 Td ("
            + pdf_escape(f"Feuillet {num} sur {page_count} — document de test multi-onglets Signet.")
            + b") Tj 0 -24 Td ("
            + pdf_escape("Chaque onglet mémorise indépendamment sa page, son zoom et son cadrage.")
            + b") Tj ET"
        )
        comp = zlib.compress(stream_text)
        cid = pdf.add_obj(
            f"<< /Length {len(comp)} /Filter /FlateDecode >>\nstream\n".encode("ascii") + comp + b"\nendstream"
        )
        pdf.set_obj(
            page_ids[i],
            (
                f"<< /Type /Page /Parent {pages_id} 0 R /MediaBox [0 0 595 842] "
                f"/Resources << /Font << /F1 {font_regular_id} 0 R /F2 {font_bold_id} 0 R >> >> "
                f"/Contents {cid} 0 R >>"
            ).encode("ascii"),
        )

    kids = " ".join(f"{pid} 0 R" for pid in page_ids)
    pdf.set_obj(pages_id, f"<< /Type /Pages /Kids [{kids}] /Count {page_count} >>".encode("ascii"))
    pdf.set_obj(catalog_id, f"<< /Type /Catalog /Pages {pages_id} 0 R >>".encode("ascii"))
    pdf.write(dest, catalog_id)


def generate_protected_pdf(dest: pathlib.Path, password: str) -> None:
    import pikepdf  # type: ignore

    plain = dest.with_suffix(".plain.tmp.pdf")
    generate_simple_pdf(plain, "Document confidentiel protégé", page_count=4)
    with pikepdf.open(plain) as pdf:
        pdf.save(
            dest,
            encryption=pikepdf.Encryption(
                user=password,
                owner=password + "_owner",
                R=4,
                aes=True,
            ),
        )
    plain.unlink(missing_ok=True)


def main() -> None:
    parser = argparse.ArgumentParser(description="Générateur de PDF de test pour Signet (J2/J3)")
    parser.add_argument("--out", type=pathlib.Path, required=True, help="Répertoire de sortie")
    parser.add_argument("--password", default="signet2026", help="Mot de passe du PDF chiffré")
    parser.add_argument("--skip-encrypted", action="store_true", help="Ignore le PDF chiffré si pikepdf est absent")
    args = parser.parse_args()

    out_dir: pathlib.Path = args.out
    out_dir.mkdir(parents=True, exist_ok=True)

    p1 = out_dir / "signet_j3_1000p.pdf"
    p2 = out_dir / "signet_j3_doc2.pdf"
    p3 = out_dir / "signet_j3_doc3.pdf"
    p4 = out_dir / "signet_j3_protected.pdf"

    generate_1000p_pdf(p1)
    generate_simple_pdf(p2, "Cahier des gravures", page_count=12)
    generate_simple_pdf(p3, "Notes d'atelier", page_count=8)

    if not args.skip_encrypted:
        generate_protected_pdf(p4, args.password)

    for p in (p1, p2, p3, p4):
        if p.exists():
            print(f"OK {p.name}: {p.stat().st_size:,} octets")


if __name__ == "__main__":
    main()
