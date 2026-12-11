# Feuille de route — Signet

> Application Android 100 % hors ligne de lecture et de manipulation PDF, centrée sur l’excellence du visionnage à 144 Hz / 520 dpi et la navigation libre.  
> Planche de direction artistique validée : [docs/j0/planche.html](./j0/planche.html) · Audit complet : [docs/audit/README.md](./audit/README.md).

## Tableau d’avancement

| Jalon | Version | Livré | Preuve |
|---|---|---|---|
| **J0 — Cadrage & DA** | — | Audit 5 fichiers, nom **Signet**, métaphore **L’atelier de reliure** (ruban vertical prune), palettes calculées (`check_palettes.py`), polices OFL vérifiées `U+202F`, icône Variante B retenue, planche autonome. | `check_palettes.py` vert (WCAG 2.x, Machado 2009, ΔE famille ≥ 12) ; `planche.html` vérifiée sans requête réseau. |
| **J1 — Socle & moteur de lecture pur** | `v0.1.0` | Projet multi-modules (`:app`, `:core:domain`, `:core:ui`, `:core:pdf-render`), DA maison sans Material 3, icône Variante B + splash, `PdfEngine` sur PDFium `2.0.3`, tuiles 512 px à densité réelle, pinch-to-zoom & pan inertiel 144 Hz, 4 thèmes de page (`#FFFFFF` intact), ouverture `ACTION_VIEW` (Cale) & SAF, reprise exacte. | Ligne Gradle verte (`testDebugUnitTest :core:domain:test checkHardcodedUiText lintDebug assembleDebug`) ; APK release universel `20 382 030` o (`19,44 Mio`, `arm64-v8a` seul ≈ `7,0 Mio`, R8 élague la quasi-totalité de Guava hors `com.google.common.cache` retenu par la règle ProGuard de `pdfiumandroid`, 0 permission `INTERNET`) ; `llvm-readelf -l` = `0x4000` (16 Ko) sur les 4 `.so` `arm64-v8a` ; AVD `Xiaomi_15T_Pro` (`520 dpi`) : PDF 1 000 pages (`7,42 Mio`) ouvert et fluide, `27 500/27 500` px `#FFFFFF` `(255,255,255)` en *Original pur*, reprise exacte vérifiée (`p. 3 / 1000 · 240 %`) après `force-stop`, `ui.py check` et `matrice.sh` verts sur chaque écran. |
| **J2 — Navigation libre d’excellence (MVP)** | `v0.2.0` | Correction pipeline tuiles (`visibleTileKeys` + `NonCancellable`), défilement vertical continu multi-pages (défaut) + mode page par page, verrou horizontal, double-tap colonne, *auto-crop*, barre rapide à aperçu miniature, saut de page, pile « Retour p. X », liens internes & liens externes confirmés, sommaire filtrable, signets & favoris/récents en Room v1 (`MigrationTest` + schéma exporté), grille miniatures (cache LRU disque atomique `.tmp` → `rename`), recherche streaming sans accents FR, sélection/copie texte, mots de passe jamais stockés, luminosité optionnelle, « garder l’écran allumé », partage & impression système. | Ligne Gradle verte (`testDebugUnitTest :core:domain:test checkHardcodedUiText lintDebug assembleDebug`), 0 nouvel avertissement lint ; `:core:data:connectedDebugAndroidTest` (`MigrationTest` v1) vert ; APK release universel `20 784 264` o (`19,82 Mio`, `arm64-v8a` seul ≈ `7,4 Mio`, 0 `INTERNET`, `llvm-readelf -l` = `0x4000` sur les 4 `.so`) ; AVD `Xiaomi_15T_Pro` sur PDF 1 000 pages (`6,35 Mio`) : `gfxinfo` défilement continu = `15 / 356` images lentes (`4,21 %`, 0 `Missed Vsync`, 0 `Slow bitmap uploads`), lien interne `p. 1 → p. 142` puis `Retour p. 1`, recherche sans accents `verification` → `vérification` p. 142, signet p. 500 + favori + reprise exacte p. 142 vérifiés après réinstallation, cache disque `.webp` atomique vérifié, `ui.py check` et `matrice.sh` verts sur Accueil, Lecteur, Sommaire, Signets, Recherche, Miniatures et Réglages. |
| **J3 — Lecture avancée & Multi-documents** | `v0.3.0` | Multi-onglets persistés, *auto-crop* pair/impair & manuel, double page paysage, mode Texte/*Reflow*, contraste/gamma scans, préservation photos en Sombre malin. | — |
| **J4 — Boîte à outils PDF locale atomique** | `v0.4.0` | Fork local du wrapper PDFium (à confirmer), organisation visuelle de pages, fusion/découpe, Images ↔ PDF, annotations ISO 32000 & signature manuscrite. Décision fin J4 : QPDF pour AES-256 / compression / linéarisation. | — |
| **J5 — Finition, V2 & 1.0** | `v1.0.0` | Formulaires AcroForm, comparaison côte à côte, moments signatures, recette terrain `docs/RECETTE.md`, README illustré. | — |

## Reprise (prochaine session)

- **État** : **J2 (`v0.2.0`) livré et tagué localement**, prêt pour relecture.
- **Note `.gitignore`** : `docs/` reste **volontairement suivi par git** jusqu’à la publication (à ajouter à `.gitignore` juste avant la mise en ligne du dépôt public, conformément à `ANDROID.md` § 8).
- **Dossier projet** : `C:\Users\ifrim\dev\audit-pdf-android` conservé tel quel jusqu’au renommage par l’auteur.
- **Prochaine étape** : après relecture du J2, engager **J3 (`v0.3.0`)** — lecture avancée et multi-documents (multi-onglets persistés, *auto-crop* pair/impair & manuel, double page paysage, mode Texte/*Reflow*, contraste/gamma scans, préservation photos en Sombre malin).

## Journal des décisions

| Date | Décision | Raison |
|---|---|---|
| 10/12/2026 | Nom **Signet** (`com.gabrielifrim.signet`) | Ruban marque-page cousu dans la reliure ; collision F-Droid `dev.digitalgrease.signet` hors domaine PDF, acceptable pour une app personnelle. |
| 10/12/2026 | Métaphore **L’atelier de reliure** recentrée sur le ruban vertical | Le ruban porte l’identité (signets, retour de saut, moments) ; la page PDF `#FFFFFF` reste immaculée en *Original pur*. |
| 10/12/2026 | Palette prune dominant (`#743496` / `#DF96EE`) + bronze/laiton (`#533F0D` / `#ACA490`) + fond d’icône `#6B248C` | Tous les contrastes WCAG 2.x, distances daltonisme Machado 2009 (≥ 8) et distances famille OKLab (≥ 12 contre les 34 couleurs prises, dont Cale et Hora) prouvés par `docs/j0/check_palettes.py`. |
| 10/12/2026 | Polices OFL **Source Serif 4 / Source Sans 3 / Source Code Pro** | Vérification binaire `cmap` : `Newsreader` et `Spline Sans Mono` ne contenaient pas `U+202F` ; les trois polices Source couvrent 100 % des glyphes français dont `U+202F`. |
| 10/12/2026 | Icône **Variante B — livre ouvert en diptyque** | Choisie par l’auteur ; ruban vertical prune nettement séparé du fin filet horizontal signature laiton clair dessous. |
| 10/12/2026 | Moteur PDF **`io.legere:pdfiumandroid:2.0.3`** derrière `PdfEngine` | Dernière stable Maven Central, segments `LOAD` alignés à 16 384 o sur `libpdfium.so` et `libpdfiumandroid.so`, isolation du risque mainteneur unique via `PdfEngine`, fork local envisagé au J4 (sans Prefab). |
| 10/12/2026 | Persistance des réglages et positions via `DataStore` Preferences en J1 | Dépendance déjà dans la stack de référence (`ANDROID.md` § 2), évite d’introduire Room prématurément avant les tables signets/récents du J2. |
| 11/12/2026 | Migration des récents, favoris et signets vers Room `2.8.5` (`:core:data`) | Schéma v1 exporté en JSON dans `core/data/schemas/` et validé par `MigrationTest` dès la première version ; réglages conservés dans DataStore. |
| 11/12/2026 | Second descripteur PDFium lecture seule (`pfd.dup()`) + tuiles `NonCancellable` | La recherche en flux sur 1 000 pages et les miniatures ne bloquent jamais le verrou de rendu 144 Hz ; une tuile terminée en natif est toujours mise en cache. |

## Hors périmètre

- Services Google (Play Services, ML Kit, Firebase), permission `INTERNET`, compte utilisateur, télémétrie, cloud.
- Formats non PDF (EPUB, MOBI, DOCX, CBZ), édition de paragraphes dans le flux PDF, scan caméra OpenCV (délégué à OSS Document Scanner / Aves).
