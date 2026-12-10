# Audit complet — Application PDF Android maison (cahier de référence)

> **Date de l’audit** : 10 décembre 2026  
> **Objectif** : poser toutes les fondations techniques, concurrentielles et produit pour concevoir une **application PDF Android maison « enhanced »**, avec en **priorité absolue l’excellence du visionnage et de la navigation libre**, dans la lignée des apps de l’atelier (`ANDROID.md`, `DESIGN.md`, `FAMILLE.md`).  
> **Cible prioritaire** : **Xiaomi 15T Pro** (HyperOS 4, Android 17 / API 37, OLED **144 Hz** · 1280 × 2772 · **520 dpi**, sans root, API 26 → 37, distribution F-Droid / GitHub Releases, **zéro service Google**, **zéro permission `INTERNET`**).  
> **Prompt d’origine conservé** : [PROMPT-ANALYSE-PDF.md](../../PROMPT-ANALYSE-PDF.md) *(modèle générique capitalisé dans `atelier/prompts/modele-audit-android.md`)*.

---

## Sommaire du dossier

| Fichier | Contenu | Usage principal |
|---|---|---|
| **[01-socle-technique-android.md](./01-socle-technique-android.md)** | Comparatif sourcé des moteurs PDF FOSS (`PdfRenderer`, `androidx.pdf`, **PDFium / `PdfiumAndroidKt 2.0.3`** avec audit JNI ligne par ligne, **MuPDF**, **QPDF**, **PDFBox-Android**, **OpenPDF**, **PoDoFo**), alignement pages **16 Ko**, *tile rendering* 520 dpi / 144 Hz sans OOM, cause tranchée de l’assombrissement (lecteur natif Xiaomi) & hygiène de rendu (`forceDarkAllowed`, sRGB, 4 thèmes), gestes libres, *auto-crop*, recherche streaming, liens & pile de retours, accès **Cale** (`FileProvider`) & SAF, écritures atomiques et durcissement. | Référence d’ingénierie avant d’écrire `:core:pdf-render`, `:core:pdf-edit` et le moteur gestuel Compose. |
| **[02-benchmark-github-top-repos.md](./02-benchmark-github-top-repos.md)** | Relevé chiffré au 10/12/2026 (API GitHub) et analyse des lecteurs Android FOSS (`KOReader`, `LibreraReader`, `Episteme`, `Saber`, `GrapheneOS`, `MJ PDF`, `Orion Viewer`, `Fossify Documents`, `Sav PDF Viewer Pro`, `PdfiumAndroidKt`…) et des boîtes à outils PDF FOSS (`PdfCraft`, `Stirling-PDF`, `BentoPDF`, `PDF Arranger`, `PDFsam`, `OSS-DocumentScanner`, `Pdf_Tools`). | Identifier les meilleurs patterns de navigation/rendu, les pièges réels sur Android et les anti-patterns à bannir. |
| **[03-catalogue-fmhy-radar.md](./03-catalogue-fmhy-radar.md)** | Recensement exhaustif `fmhy-radar` (`⭐` et `--wide` sur `mobile`, `file-tools`, `reading`), croisement avec `inventaire-decisions.md` (**Cale**, **Aves**, **Image Toolbox**, **LocalSend**, **PdfCraft** PC, **Paperless-ngx**) et dissection objective des grandes références closed-source (`ReadEra`, `Xodo`, `Moon+ Reader`, `Foxit`, `Adobe`, `PDFgear`). | Capturer tout le confort réel de la lecture mobile sans importer pubs, cloud forcé, télémétrie ni lourdeur. |
| **[04-matrice-features-et-roadmap-maison.md](./04-matrice-features-et-roadmap-maison.md)** | Matrice consolidée (**MVP / V1 / V2 / Optionnel / Délégué / Hors périmètre**), évaluation honnête de l’OCR hors ligne, architecture modulaire Kotlin/Compose (`:core:domain` JVM pur, `compose.foundation` sans M3), bibliothèques FOSS candidates (licences & impact APK), jalons **J0 → J5** et **4 arbitrages clés à trancher avant le J0**. | Point de départ direct pour valider les choix structurants et lancer le **J0** (nom, DA, planche HTML, icône). |

---

## Synthèse exécutive — Les 10 règles d’or retenues

1. **Un seul moteur natif isolé derrière `PdfEngine`** : **PDFium aligné 16 Ko** (segments `LOAD` vérifiés à 16 384 o) via `io.legere:pdfiumandroid:2.0.3` (dernière stable Maven Central ; `Apache-2.0` wrapper + `BSD-3-Clause` PDFium ; total natif `arm64-v8a` ~4,94 Mio non compressé ; `guava:33.6.0-android` transitif élagué par R8) pour le rendu, le texte, la recherche, les liens et le sommaire dès le MVP, complété au J4 par un **fork local du wrapper** (ajout dans `pdfiumandroid.cpp`, à confirmer au J4) pour organiser, fusionner, découper, pivoter, extraire, annoter et enregistrer — jamais `barteksc/PdfiumAndroid` ni `WebView/pdf.js`. **QPDF** (sans distribution Android officielle) est reporté en « à décider au J4 » uniquement si AES-256 / compression / linéarisation s’avèrent indispensables.
2. **Blanc pur `#FFFFFF` fidèle face au lecteur natif Xiaomi** : le test terrain sur Xiaomi 15T Pro montre que **seul le lecteur PDF natif Xiaomi assombrit l’affichage** ; notre surface de rendu PDFium affiche un blanc `#FFFFFF` sans filtre en *Original pur*, complété par simple hygiène par `forceDarkAllowed = false`, `BRIGHTNESS_OVERRIDE_NONE` par défaut et **4 vrais thèmes de page** (*Original pur*, *Papier/Sépia*, *Sombre intelligent*, *Noir OLED* avec texte `#D8D8D8` anti-*smearing*).
3. **Rendu pyramidal par tuiles calibré 144 Hz / 520 dpi** : passe basse définition immédiate + tuiles fixes **512 × 512 px** à la densité pixel réelle, `BitmapPool` LRU borné, annulation agressive hors viewport et handle PDFium séparé pour la recherche afin qu’un PDF de 200 Mo / 1000 pages reste imperturbablement fluide.
4. **Navigation libre sans friction** : surface gestuelle `compose.foundation` maison (pinch-to-zoom continu 0,5× → 12× ancré au foyer, pan inertiel 2D, double-tap intelligent sur colonne, verrouillage horizontal en 1 tap, *auto-crop* des marges blanches, barre rapide à aperçu miniature, **pile d’historique « Retour p. X »** après tout lien interne ou saut).
5. **Texte, recherche et sommaire de premier ordre** : sélection/copie précise aux coordonnées de glyphes, recherche plein texte en streaming **insensible aux accents français** avec surlignage vectoriel exact, sommaire hiérarchique pliable et signets personnels.
6. **Ouverture instantanée depuis Cale et le système Android** : support irréprochable des URI `FileProvider` lecture seule (`ACTION_VIEW` depuis **Cale**, Brave, LocalSend) et des URI SAF persistantes (`takePersistableUriPermission`), avec **empreinte document rapide** (taille + 64 Ko début/fin) pour restaurer la position exacte (page + zoom + XY) même sur un URI éphémère.
7. **Écritures et caches strictement atomiques** : chaque vignette LRU, annotation ou export PDF passe par un fichier `.tmp` validé avant remplacement (ou *Enregistrer une copie* via `ACTION_CREATE_DOCUMENT` si source lecture seule) — **jamais d’écrasement destructif du PDF source**.
8. **Sécurité et vie privée absolues (zéro `INTERNET`)** : aucune permission réseau dans le manifeste, aucun service Google, zéro JavaScript PDF, confirmation explicite avant ouverture d’un lien externe dans Brave, plafonds stricts de dimensions/temps et isolation d’erreur par page face aux PDF malformés.
9. **Une boîte à outils locale « enhanced » sobre et interopérable** : concentrée sur les 90 % de besoins réels sur smartphone (annotations ISO 32000 lisibles dans **PdfCraft** sur PC, signature manuscrite, organisation visuelle de pages, fusion/découpe, images ↔ PDF ; AES-256 / compression / linéarisation à décider au J4), autour d’un unique socle natif (`libpdfium.so` + `libpdfiumandroid.so`, ~4,94 Mio non compressé en `arm64-v8a`), sans OCR imposé dans l’APK de base.
10. **Cohabitation fluide avec le setup Xiaomi et identité propre de la famille** : délégation naturelle à **Cale** (gestion fichiers), **Aves** (galerie/RAW), **Image Toolbox** (retouche/EXIF), **LocalSend** (transfert PC ↔ **PdfCraft**) et futur **Paperless-ngx** (archivage/OCR serveur), le tout dans une DA neuve `compose.foundation` sans Material 3 (hors ce qui est déjà pris par `FAMILLE.md` et Cale).

---

## Carte d’ensemble du futur projet

```mermaid
flowchart TD
    Audit["Audit complet (ce dossier)<br/>Socle HyperOS/144 Hz · GitHub · FMHY · Matrice"] --> J0["J0 — Cadrage & Direction artistique<br/>Nom · Métaphore · Planche HTML (DESIGN.md)<br/>Icône objet fait main + trait signature"]
    J0 --> MVP["MVP — J1 → J2 (v0.1 → v0.2)<br/>PDFium 2.0.3 (16 Ko) · Tuiles 144 Hz · Blanc pur<br/>4 thèmes · Gestes libres · Auto-crop · Pile retours<br/>Recherche streaming · Sommaire · Ouverture Cale"]
    MVP --> V1A["Lecture avancée — J3 (v0.3)<br/>Multi-onglets · Auto-crop pair/impair & manuel<br/>Double page · Mode Texte/Reflow · Photos préservées"]
    V1A --> V1B["Boîte à outils atomique — J4 (v0.4)<br/>PDFium seul (fork local wrapper) · Annotations & signature<br/>Organisation pages · Fusion/Découpe · Images ↔ PDF<br/>(AES-256 / compression / linéarisation : à décider au J4)"]
    V1B --> V2["Finition & Power-User — J5 (v1.0)<br/>AcroForm interactif · Comparaison côte à côte<br/>Suites validées au J4 · Moments · Recette"]
```
