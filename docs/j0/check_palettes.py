#!/usr/bin/env python3
"""Vérification mathématique de la palette de Signet (WCAG 2.x, Machado 2009, distances famille OKLab).

Lancement :
    uv run --no-project python -I docs/j0/check_palettes.py
"""

import math
import sys

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")

# Toutes les couleurs prises dans la famille (accents + fonds d'icône + nutriments Kalos)
# Sources : atelier/FAMILLE.md, atelier/icones/README.md, cale/design/icon/cale-icon.svg,
#           calendar_tracker/core/ui/.../HoraColors.kt et calendar_tracker/design/icon/hora-icon.svg
FAMILY_COLORS = {
    # Dromos
    "Dromos corail": "#EE6055",
    "Dromos émeraude": "#60D394",
    "Dromos jasmin": "#FFD97D",
    "Dromos saumon": "#FF9B85",
    "Dromos fond icône": "#111315",
    # Topo
    "Topo orange clair": "#96490C",
    "Topo orange trait": "#C46A1C",
    "Topo orange sombre": "#F2A65A",
    "Topo fond icône papier": "#EEEAE0",
    # Brut
    "Brut ambre": "#FFB238",
    "Brut vert phosphore": "#2FC7A3",
    "Brut VU rouge": "#FF4B3E",
    "Brut fond icône": "#1A1714",
    # Kalos (+ couleurs nutriments)
    "Kalos jade": "#3CCB98",
    "Kalos protéines": "#8A78EE",
    "Kalos glucides": "#BA841C",
    "Kalos lipides": "#D45A80",
    "Kalos fond icône": "#0F1113",
    # Popote
    "Popote safran": "#F2A516",
    "Popote aubergine / icône": "#4B1F45",
    # FMHY Radar
    "FMHY cobalt clair": "#1A45B8",
    "FMHY cobalt sombre": "#76ACFF",
    "FMHY fond icône outremer": "#101E38",
    # Socle
    "Socle pétrole clair": "#085A66",
    "Socle sarcelle sombre": "#45CEDB",
    "Socle cramoisi clair": "#C9204D",
    "Socle cramoisi sombre": "#E85B7B",
    "Socle fond icône pétrole": "#0B2228",
    # Cale
    "Cale lichen": "#A6DC50",
    "Cale acier": "#5AC2EE",
    "Cale fond icône sapin": "#11261B",
    # Hora
    "Hora Midi": "#2448A8",
    "Hora Nocturne": "#8FB8FF",
    "Hora fond icône lapis": "#1D2B5C",
}

SIGNET_ICON_BG = "#6B248C"  # Velours prune (distinct de Popote #4B1F45, Hora #1D2B5C, Cale #11261B, Socle #0B2228)

SIGNET_PALETTES = {
    "Atelier_Clair": {
        "bg": "#EFECE7",        # Établi de lin
        "surf": "#F8F6F2",      # Barres & feuilles
        "pdfPage": "#FFFFFF",   # Page PDF Original pur (jamais teintée)
        "text": "#19151E",      # Encre de reliure
        "text2": "#4E4656",     # Encre secondaire
        "accent": "#743496",    # Prune du ruban signet (dominant)
        "onAccent": "#FFFFFF",
        "accent2": "#533F0D",   # Bronze de tranchefile (état, verrou, auto-crop)
        "search": "#885677",    # Lie-de-vin de reliure (badge / occurrence active)
        "border": "#7A7284",    # Filet fin
    },
    "Atelier_Sombre": {
        "bg": "#121016",        # Velours d'établi nuit
        "surf": "#1C1822",      # Barres & feuilles nuit
        "pdfPage": "#FFFFFF",   # Page PDF Original pur (jamais teintée)
        "text": "#F0ECF4",      # Craie douce
        "text2": "#AFA6BA",     # Craie secondaire
        "accent": "#DF96EE",    # Prune lumineux (glissement de #D09CF2 pour ΔE >= 12 face à Hora #8FB8FF)
        "onAccent": "#1B0D24",
        "accent2": "#ACA490",   # Laiton patiné (état, verrou, auto-crop)
        "search": "#D14BCA",    # Orchidée vive (badge / occurrence active)
        "border": "#6F667A",    # Filet fin nuit
    },
}

# Matrices Machado 2009 (sévérité 1.0) en RVB linéaire
PROTAN = (
    (0.152286, 1.052583, -0.204868),
    (0.114503, 0.786281, 0.099216),
    (-0.003882, -0.048116, 1.051998),
)
DEUTAN = (
    (0.367322, 0.860646, -0.227968),
    (0.280085, 0.672501, 0.047413),
    (-0.011820, 0.042940, 0.968881),
)


def srgb_to_lin(c: int) -> float:
    v = c / 255.0
    return v / 12.92 if v <= 0.04045 else ((v + 0.055) / 1.055) ** 2.4


def hex_to_lin(h: str) -> tuple[float, float, float]:
    h = h.lstrip("#")
    return tuple(srgb_to_lin(int(h[i : i + 2], 16)) for i in (0, 2, 4))


def rel_lum(h: str) -> float:
    r, g, b = hex_to_lin(h)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b


def contrast(h1: str, h2: str) -> float:
    l1, l2 = rel_lum(h1), rel_lum(h2)
    if l1 < l2:
        l1, l2 = l2, l1
    return (l1 + 0.05) / (l2 + 0.05)


def lin_to_oklab(r: float, g: float, b: float) -> tuple[float, float, float]:
    l = 0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b
    m = 0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b
    s = 0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b
    l_ = math.copysign(abs(l) ** (1 / 3), l)
    m_ = math.copysign(abs(m) ** (1 / 3), m)
    s_ = math.copysign(abs(s) ** (1 / 3), s)
    return (
        0.2104542553 * l_ + 0.7936177850 * m_ - 0.0040720468 * s_,
        1.9779984951 * l_ - 2.4285922050 * m_ + 0.4505937099 * s_,
        0.0259040371 * l_ + 0.7827717662 * m_ - 0.8086757660 * s_,
    )


def delta_e_lin(c1: tuple[float, float, float], c2: tuple[float, float, float]) -> float:
    a, b = lin_to_oklab(*c1), lin_to_oklab(*c2)
    return math.sqrt(sum((x - y) ** 2 for x, y in zip(a, b))) * 100.0


def delta_e_hex(h1: str, h2: str) -> float:
    return delta_e_lin(hex_to_lin(h1), hex_to_lin(h2))


def sim_cvd(h: str, mat: tuple[tuple[float, float, float], ...]) -> tuple[float, float, float]:
    r, g, b = hex_to_lin(h)
    return tuple(max(0.0, min(1.0, row[0] * r + row[1] * g + row[2] * b)) for row in mat)


def closest_family(h: str) -> tuple[float, str, str]:
    return min(((delta_e_hex(h, v), k, v) for k, v in FAMILY_COLORS.items()), key=lambda x: x[0])


def main() -> None:
    print("=== 1. FOND D'ICÔNE SIGNET vs FAMILLE (seuil ΔE OKLab >= 12,0) ===")
    d_icon, k_icon, v_icon = closest_family(SIGNET_ICON_BG)
    print(f"  iconBg {SIGNET_ICON_BG} | min ΔE = {d_icon:5.2f} vs {k_icon} ({v_icon})")
    assert d_icon >= 12.0, f"Fond d'icône trop proche de {k_icon}: ΔE={d_icon:.2f}"
    c_icon_w = contrast("#FFFFFF", SIGNET_ICON_BG)
    print(f"  iconBg {SIGNET_ICON_BG} vs page #FFFFFF : {c_icon_w:5.2f}:1")
    assert c_icon_w >= 7.0, f"Contraste page/fond icône insuffisant: {c_icon_w:.2f}"

    print("\n=== 2. PALETTES SIGNET : CONTRASTES WCAG 2.x, DALTONISME & FAMILLE ===")
    for name, p in SIGNET_PALETTES.items():
        print(f"\n[{name}]")
        assert p["pdfPage"] == "#FFFFFF", "La page PDF Original pur doit rester #FFFFFF"

        thresholds = [
            ("text", 7.0),
            ("text2", 4.5),
            ("accent", 4.5),
            ("accent2", 4.5),
            ("search", 4.5),
            ("border", 3.0),
        ]
        for key, min_ratio in thresholds:
            c_bg = contrast(p[key], p["bg"])
            c_sf = contrast(p[key], p["surf"])
            print(f"  {key:8s} {p[key]} | vs bg {p['bg']}: {c_bg:5.2f}:1 | vs surf {p['surf']}: {c_sf:5.2f}:1 (seuil >= {min_ratio}:1)")
            assert c_bg >= min_ratio, f"{name}.{key} vs bg trop faible: {c_bg:.2f}"
            assert c_sf >= min_ratio, f"{name}.{key} vs surf trop faible: {c_sf:.2f}"

        c_oa = contrast(p["onAccent"], p["accent"])
        print(f"  onAccent {p['onAccent']} vs accent {p['accent']}: {c_oa:5.2f}:1 (seuil >= 7.0:1)")
        assert c_oa >= 7.0, f"{name}.onAccent trop faible: {c_oa:.2f}"

        # Distances à toute la famille (>= 12,0)
        for key in ("accent", "accent2", "search"):
            df, kf, vf = closest_family(p[key])
            print(f"  famille  {key:8s} {p[key]} | min ΔE = {df:5.2f} vs {kf} ({vf}) (seuil >= 12.0)")
            assert df >= 12.0, f"{name}.{key} trop proche de {kf} ({vf}): ΔE={df:.2f}"

        # Daltonisme Machado 2009 (sévérité 1, ΔE OKLab >= 8,0 entre couleurs de données)
        data_keys = ("accent", "accent2", "search")
        for i in range(len(data_keys)):
            for j in range(i + 1, len(data_keys)):
                k1, k2 = data_keys[i], data_keys[j]
                dp = delta_e_lin(sim_cvd(p[k1], PROTAN), sim_cvd(p[k2], PROTAN))
                dd = delta_e_lin(sim_cvd(p[k1], DEUTAN), sim_cvd(p[k2], DEUTAN))
                print(f"  CVD      {k1:7s} vs {k2:7s} | protan ΔE = {dp:5.2f} | deutan ΔE = {dd:5.2f} (seuil >= 8.0)")
                assert dp >= 8.0, f"{name} protan {k1}/{k2} trop proche: {dp:.2f}"
                assert dd >= 8.0, f"{name} deutan {k1}/{k2} trop proche: {dd:.2f}"

    print("\nTOUS LES SEUILS (WCAG 2.x, MACHADO 2009, FAMILLE ΔE >= 12) SONT VALIDÉS.")


if __name__ == "__main__":
    main()
