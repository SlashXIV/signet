# 04 — Matrice de fonctionnalités, architecture & feuille de route maison

> **Alignement** : règles `C:\Users\ifrim\dev\atelier\ANDROID.md` (AGP 9.4.1, Kotlin 2.4.21, Compose BOM 2026.09.00, API 26 → 37, `:core:domain` JVM pur, F-Droid / zéro Google, zéro permission `INTERNET`), `DESIGN.md` (`compose.foundation` sans Material 3, planche HTML préalable, palettes testées OKLab/WCAG, accès 200 % / TalkBack) et `FAMILLE.md` (+ cohabitation **Cale**, **Aves**, **Image Toolbox**, **LocalSend**).
>
> Retour au sommaire : [README.md](./README.md) · Précédent : [03-catalogue-fmhy-radar.md](./03-catalogue-fmhy-radar.md)

---

## 1. Matrice consolidée des fonctionnalités

Légende des décisions :
- **MVP** : indispensable dès la première version quotidienne (excellence absolue du visionnage et de la navigation libre).
- **V1** : confort de lecture avancé + cœur des outils PDF locaux « enhanced ».
- **V2** : fonctions power-user avancées.
- **Optionnel** : à trancher uniquement si le besoin terrain se confirme.
- **Délégué** : laissé à une app déjà installée (**Cale**, **Aves**, **Image Toolbox**, **LocalSend**, **Brave**, **Paperless-ngx**) via `Intent`.
- **Hors périmètre** : volontairement exclu pour préserver la vitesse, la sobriété et la fiabilité.

### Bloc A — Priorité absolue : visionnage, rendu fidèle & navigation libre

| Fonctionnalité | Références clés | Décision maison | Précision d’implémentation |
|---|---|---|---|
| **Rendu haute netteté 520 dpi par tuiles 144 Hz** (passe aperçu + tuiles 512 × 512 px sans OOM) | Xodo, Episteme, PdfiumAndroidKt | **MVP** | `BitmapPool` LRU borné, zéro allocation pleine page au-delà de 1,5×, annulation agressive des tuiles hors viewport. |
| **Blanc pur fidèle (vs lecteur natif Xiaomi)** (`forceDarkAllowed = false`, sRGB, `BRIGHTNESS_OVERRIDE_NONE`) | Test terrain Xiaomi 15T Pro | **MVP** | Seul le lecteur natif Xiaomi assombrit ; rendu `#FFFFFF` direct sans filtre en *Original pur* + hygiène anti-Force-Dark. |
| **4 thèmes de lecture maîtrisés** (*Original pur*, *Papier/Sépia*, *Sombre intelligent*, *Noir OLED*) | ReadEra, Saber, Moon+ | **MVP** *(exclusion photos en V1)* | Filtre GPU 0 ms en MVP (inversion + rotation teinte 180° en *Sombre intelligent*, texte `#D8D8D8` anti-*smearing* en *Noir OLED*) ; préservation sélective des objets images PDFium en V1. |
| **Pinch-to-zoom continu (0,5× → 12×) & pan inertiel 2D** centré foyer | ReadEra, Xodo | **MVP** | Physique Compose maison (`VelocityTracker` + `exponentialDecay`), interruption instantanée au toucher. |
| **Double-tap intelligent** (ajustement colonne / bloc de texte ou cycle ajustement largeur ↔ zoom 2×) | KOReader, ReadEra | **MVP** | Détection de boîte de texte via `PdfTextPage` sur PDF vectoriels, repli propre zoom 2× centré sur scans. |
| **Modes de défilement** : vertical continu, horizontal continu, page par page (*snap*), double page (paysage + option couverture) | KOReader, Librera, ReadEra | **MVP** *(double page en V1)* | Mémorisé par document ou globalement au choix. |
| **Sens de lecture G→D et D→G (manga)** | KOReader, Mihon | **MVP** | Par document, inversant aussi les tap-zones et la barre de progression. |
| **Verrouillage horizontal (*Horizontal Lock*)** | Librera, KOReader | **MVP** | Bascule en 1 tap pour éliminer toute dérive latérale lors du défilement vertical au pouce. |
| **Recadrage automatique des marges blanches (*Auto-crop*)** | ReadEra, KOReader, Orion | **MVP** *(pair/impair & manuel en V1)* | Détection rapide de boîte englobante en MVP ; mode uniforme pair/impair + poignées manuelles en V1. |
| **Barre de défilement rapide avec aperçu miniature** + **saut direct à la page** | MJ PDF, ReadEra, Xodo | **MVP** | Chiffres tabulaires `tnum` (`142 / 380`), vignette instantanée au glissement du curseur. |
| **Liens internes + pile d’historique « Retour p. X »** | KOReader, Sioyek, ReadEra | **MVP** | Pile bornée dans `:core:domain` (liens internes, sommaire, recherche, saut de page) + puce de retour immédiate. |
| **Liens externes sécurisés** (aperçu URL + délégation navigateur) | GrapheneOS, MJ PDF | **MVP** | Zéro permission `INTERNET` : confirmation puis `ACTION_VIEW` vers Brave. |
| **Table des matières (*Outline* PDF)** hiérarchique pliable | Tous | **MVP** | Avec recherche dans le sommaire et mise en évidence de la section courante. |
| **Signets personnels** (page + libellé libre) | ReadEra, KOReader | **MVP** | Persistés en Room par empreinte document (fonctionne même pour un fichier ouvert depuis Cale). |
| **Vue grille de miniatures** (navigation visuelle rapide) | Xodo, PDF Arranger | **MVP** | Miniatures WebP en cache disque LRU atomique ; sert aussi de base à l’organisation de pages en V1. |
| **Recherche plein texte rapide en streaming** (insensible casse & accents, extraits en contexte, surlignage exact) | MJ PDF, Xodo | **MVP** | Handle PDFium séparé sur `Dispatchers.Default`, résultats progressifs sans jamais figer le scroll 144 Hz. |
| **Sélection et copie de texte** (poignées précises, recherche/partage du texte) | MJ PDF, Xodo | **MVP** | Coordonnées exactes via `PdfTextPageKt`, barre contextuelle sobre. |
| **Reprise exacte** (page + zoom + position XY + réglages du doc) | ReadEra, KOReader | **MVP** | Restaurée avant la première frame visible ; basée sur empreinte rapide + URI SAF. |
| **Ouverture instantanée `ACTION_VIEW` (Cale, Brave, LocalSend) & SAF** | Cale, MJ PDF | **MVP** | Gestion irréprochable des URI `FileProvider` lecture seule et des URI SAF persistantes (`takePersistableUriPermission`). |
| **PDF protégés par mot de passe** (ouverture AES-128/256/RC4) | Tous | **MVP** | Mot de passe conservé en mémoire vive uniquement le temps de la session. |
| **Curseur de luminosité dédié optionnel** + **« Garder l’écran allumé »** | Moon+, MJ PDF | **MVP** | Désactivé par défaut (`BRIGHTNESS_OVERRIDE_NONE`), activable en 1 tap ; glissement bord gauche désactivé par défaut pour respecter le geste Retour Android. |
| **Mode immersif** (tap central masque barres), tap-zones optionnelles & défilement par boutons Volume | KOReader, MJ PDF | **MVP** | Accessibilité garantie : aucun geste caché obligatoire (`DESIGN.md` § 8). |
| **Partage & impression système** (`PrintManager` / `PrintDocumentAdapter`) | Android natif | **MVP** | Partage direct vers **LocalSend** ou impression native sans permission réseau. |
| **Écran bibliothèque léger** : *Récents*, *Favoris*, *Dossiers épinglés SAF* | ReadEra, MJ PDF | **MVP** | Ouverture directe depuis Cale reste ultra-rapide (zéro écran intermédiaire quand lancé via `ACTION_VIEW`). |
| **Multi-documents / Onglets persistés** | Episteme, Sumatra PDF | **V1** | Basculer instantanément entre 2–5 PDF ouverts (ex. un cours + un formulaire + une annexe) sans perdre zoom ni position. |
| **Mode Texte / *Reflow*** (lecture fluide taille police libre) | MJ PDF, Episteme, Adobe | **V1** | Extraction structurée par paragraphes pour lire un PDF dense à 150–200 % de police sans zoom horizontal. |
| **Réglage de contraste / gamma** (pour scans pâles) | KOReader | **V1** | Utile sur vieux cours/documents scannés peu contrastés. |
| **Comparaison côte à côte** (deux PDF en écran scindé / bascule rapide) | Readest, PDF4QT | **V2** | Paysage côte à côte ou bascule synchronisée en portrait. |

### Bloc B — Outils PDF locaux « enhanced » (100 % hors ligne & atomiques)

| Fonctionnalité | Références clés | Décision maison | Précision d’implémentation |
|---|---|---|---|
| **Annotations standard PDF** : surlignage, soulignement, barré, note texte | Xodo, Episteme, PdfCraft | **V1 (J4)** | Conformes ISO 32000 via pont JNI `FPDFAnnot_*` + `FPDF_SaveAsCopy` sur **PDFium seul** (interopérables avec **PdfCraft** sur PC) ; sauvegarde atomique (copie SAF si ouvert en lecture seule depuis Cale). |
| **Dessin libre & signature manuscrite** (avec coffre local de 1–3 signatures vectorielles réutilisables) | Saber, Xodo, PDFgear | **V1 (J4)** | Tracé `/Ink` enregistré via PDFium (`FPDFAnnot_*` + `FPDF_SaveAsCopy`) pour signer un contrat/attestation hors ligne. |
| **Organisation visuelle des pages** (réordonner par glisser-déposer, pivoter 90°/180°, supprimer, dupliquer, extraire des pages) | PDF Arranger, Xodo | **V1 (J4)** | Réutilise la grille de miniatures + **PDFium seul** (`FPDF_ImportPages`, `FPDFPage_SetRotation`, `FPDFPage_Delete`, `FPDF_SaveAsCopy`). |
| **Fusion & découpe de PDF** (ordre libre, plages `1-3, 7, 12-15`, éclater toutes les N pages) | Stirling-PDF, PDFsam, Pdf_Tools | **V1 (J4)** | **PDFium seul** (`FPDF_CreateNewDocument`, `FPDF_ImportPages`, `FPDF_SaveAsCopy`), zéro ré-encodage des pages. |
| **Images → PDF** (depuis SAF ou `ACTION_SEND_MULTIPLE` d’**Aves** / **Cale**) & **Export de pages → PNG/WebP** | Images-to-PDF, Stirling-PDF | **V1 (J4)** | Choix taille de page (A4 / Ajusté image), marges ; création via `android.graphics.pdf.PdfDocument` (AOSP) ou PDFium (`FPDFPage_New`) ; export vers `Pictures/` avec réindexation `MediaStore` pour **Aves**. |
| **Remplissage de formulaires AcroForm** (texte, cases, radios, listes, aplatissement optionnel) | Xodo, Adobe | **V1 / V2** | Lecture native en MVP ; édition interactive + enregistrement atomique en V2. |
| **Chiffrement AES-256, compression & linéarisation** *(+ édition avancée de métadonnées)* | Stirling-PDF, QPDF | **À décider au J4** | Déverrouillage en lecture (PDFium) dès le MVP. En écriture, ces 3 fonctions excèdent PDFium seul et exigeraient QPDF (compilation C++/NDK + JNI maison) : à trancher au J4 selon le besoin réel, comme nouvelle dépendance à valider (`ANDROID.md` § 1). |
| **OCR hors ligne (Tesseract)** | Pdf_Tools, OCRmyPDF | **Optionnel (V2) / Évaluation honnête ci-dessous** | Voir analyse coût/bénéfice dédiée en § 2. |
| **Scan caméra avec redressement de perspective** | OSS-DocumentScanner | **Délégué** | App dédiée (**OSS Document Scanner**) ou appareil photo Xiaomi → **Aves** → *Images → PDF* dans notre app (évite d’embarquer un pipeline OpenCV lourd ; surcoût exact non vérifié). |
| **Retouche photo avancée / nettoyage EXIF** | Image Toolbox | **Délégué** | Déjà installé sur le Xiaomi 15T Pro. |
| **Archivage serveur, indexation RAG / OCR batch** | Paperless-ngx, Open WebUI | **Délégué / Hors périmètre** | Watchlist NAS/PC ; hors rôle d’une app mobile hors ligne. |
| **Édition de texte dans le flux PDF** (modifier les paragraphes d’un PDF compilé) | Adobe Acrobat Pro, Foxit | **Hors périmètre** | Fragile (polices sous-ensemblées cassées, mise en page détruite) et hors besoin quotidien mobile. |
| **Formats EPUB / MOBI / DOCX / Audiobooks / Cloud / IA** | Librera, Episteme, Adobe | **Hors périmètre** | Spécialisation 100 % PDF assumée, zéro `INTERNET`, zéro compte. |

---

## 2. Évaluation honnête de l’OCR hors ligne sur mobile

Faut-il embarquer un moteur OCR (Tesseract 5 via `tesseract4android`, Apache-2.0) dans notre app ?

| Critère | Constat technique |
|---|---|
| **Poids APK / stockage** | Embarquer `tesseract4android` (`4.9.0`, vu dans [`Karna14314/Pdf_Tools/app/build.gradle.kts`](https://github.com/Karna14314/Pdf_Tools/blob/main/app/build.gradle.kts)) ajoute les bibliothèques natives Tesseract/Leptonica **et** les modèles linguistiques `.traineddata` (`fra` + `eng`, disponibles en versions `tessdata_fast` ou `tessdata_best`) — **surcoût exact en Mo sur `arm64-v8a` non mesuré ici**, mais nettement supérieur au socle PDFium seul. |
| **Vitesse & batterie** | Traitement CPU page par page sur rasterisation haute densité (temps exact par page sur Dimensity 9400+ **non vérifié**) : adapté à quelques pages ponctuelles, inadapté à un gros document scanné. |
| **Qualité vs usages réels** | Utile ponctuellement sur un texte imprimé droit, plus faible sur manuscrits ou tableaux complexes. Sur PC tu disposes déjà de **ShareX OCR** (`Win+Maj+S`, `01-guide-habitudes-setup.md` L. 13) et **Paperless-ngx** est en watchlist pour l’archivage serveur (`inventaire-decisions.md` L. 111). |
| **Verdict honnête** | **Ne jamais embarquer les modèles OCR dans l’APK de base.** En **V2 optionnelle** uniquement, on peut envisager `tesseract4android` avec import manuel des fichiers `.traineddata` depuis **Cale** (toujours **zéro permission `INTERNET`**). |

---

## 3. Architecture modulaire Kotlin / Compose cible (`ANDROID.md`)

Reprise stricte de la structure éprouvée de **Dromos**, **Topo** et **Cale** (`build-logic/convention`, versions centralisées dans `gradle/libs.versions.toml`, `:core:domain` 100 % JVM pur, `compose.foundation` **sans Material 3**, contrôle `checkHardcodedUiText`, tests de contraste `PaletteContrastTest`) :

```mermaid
flowchart LR
    App[":app<br/>Hilt · Navigation · ACTION_VIEW/SEND<br/>PrintDocumentAdapter · WorkManager local"] --> Features[":feature:*<br/>reader · library · search<br/>thumbnails · organizer · tools · settings"]
    Features --> UI[":core:ui<br/>compose.foundation (sans M3)<br/>thème · mouvement · icônes au trait"]
    Features --> Domain[":core:domain (JVM pur)<br/>ViewportMath · TileGridPlanner · AutoCropSolver<br/>JumpHistoryStack · PageRangeParser · SearchNormalize"]
    App --> Data[":core:data<br/>Room (récents, positions, signets, onglets)<br/>DataStore (réglages) · Cache LRU atomique"]
    App --> Render[":core:pdf-render<br/>PdfEngine interface · PdfiumEngine (2.0.3)<br/>BitmapPool · TileScheduler · TextExtractor"]
    App --> Edit[":core:pdf-edit (J4)<br/>PdfEditor interface · Fork local du wrapper PDFium<br/>AtomicPdfWriter (recommandation à confirmer au J4)"]
    Render --> Domain
    Edit --> Domain
    Data --> Domain
```

### Ce qui vit en JVM pur dans `:core:domain` (testé en < 2 s sans émulateur)
- **`ViewportMath`** : transformations coordonnées PDF ↔ écran, zoom ancré sur le foyer, bornage pan, calcul double-tap sur colonne.
- **`TileGridPlanner`** : découpage d’une page zoomée en tuiles 512 × 512 px + calcul de priorité LIFO et d’éviction.
- **`AutoCropSolver`** : détection de boîte englobante, agrégation pair/impair, marge de respiration, garde-fous sur pages blanches ou noires.
- **`JumpHistoryStack`** : pile bornée de retour après liens internes / recherche / sommaire.
- **`PageRangeParser`** : parseur strict d’expressions de découpe (`1-3, 7, 12-15`, détection de doublons/hors bornes).
- **`SearchNormalizer`** : normalisation Unicode NFD / suppression des diacritiques français et correspondance exacte des indices de caractères.
- **`DocumentFingerprint`** : calcul d’empreinte rapide (taille + 64 Ko début + 64 Ko fin) pour reconnaître un PDF même depuis un URI `FileProvider` éphémère de Cale.

---

## 4. Bibliothèques FOSS candidates (licences, 16 Ko & impact APK)

| Brique | Bibliothèque retenue | Licence *(source)* | Alignement **16 Ko** | Impact APK (`arm64-v8a`) | Notes / vigilance |
|---|---|---|---|---|---|
| **Rendu, texte, recherche, liens, sommaire, suppression & sauvegarde** | **`io.legere:pdfiumandroid:2.0.3`** ([`PdfiumAndroidKt`](https://github.com/johngray1965/PdfiumAndroidKt), dernière stable Maven Central du 26/07/2026 ; `3.0.x` en alpha) | **Apache-2.0** (wrapper, L. 1–16) + **BSD-3-Clause** (PDFium, L. 18–43) ([`LICENSE`](https://github.com/johngray1965/PdfiumAndroidKt/blob/main/LICENSE) ; API GitHub : `NOASSERTION`) | **Oui** (`LOAD` alignés à **16 384 o** vérifiés par lecture ELF sur `libpdfium.so` et `libpdfiumandroid.so`) | **~4,94 Mio natif `arm64-v8a`** non compressé (`libpdfium.so` `4 738 808` o + `libpdfiumandroid.so` `441 096` o) + transitif `com.google.guava:guava:33.6.0-android` en runtime ([POM 2.0.3](https://repo1.maven.org/maven2/io/legere/pdfiumandroid/2.0.3/pdfiumandroid-2.0.3.pom)) | **Dépendances transitives** : le POM tire `pdfiumandroid-api`, `pdfiumandroid-core`, `kotlin-stdlib 2.4.10` et `guava:33.6.0-android` (pas un service Google, mais du poids : R8 l’élague, à mesurer sur l’APK réel au J1). **Risque** : petit dépôt (~105 étoiles), un seul mainteneur → isolation derrière `PdfEngine`. |
| **Édition J4 : organiser, fusionner, découper, pivoter, extraire, annoter** | **PDFium seul** — **fork local du wrapper** (ajout dans `pdfiumandroid.cpp`, publié en module local ; recommandation à confirmer au J4) | **Apache-2.0 / BSD-3-Clause** | **Oui** (réutilise `libpdfium.so` + `libpdfiumandroid.so` compilé à 16 Ko) | **~0 Mo de binaire tiers supplémentaire** *(pas de second moteur C++)* | `pdfiumandroid-core-2.0.3.aar` livrant `libpdfium.so` **sans module Prefab**, lier un `.so` séparé depuis un autre module serait fragile ; étendre `pdfiumandroid.cpp` dans un fork local du wrapper (ajout de `FPDF_CreateNewDocument`, `FPDF_ImportPages`, `FPDFPage_SetRotation`, `FPDFPage_New`, `FPDFAnnot_*`) est l’option la plus simple et fiable. |
| **Création Images → PDF légère** | `android.graphics.pdf.PdfDocument` (AOSP) ou PDFium (`FPDFPage_New` + `FPDFImageObj_LoadJpegFile`) | AOSP / Apache-2.0 / BSD-3 | Natif OS / Oui | **0 Mo** | Le chemin PDFium (`FPDFImageObj_LoadJpegFile`) permet d’embarquer les JPEG sans ré-encodage destructif. |
| **Chiffrement AES-256, compression & linéarisation *(à décider au J4)*** | **`QPDF`** (`qpdf/qpdf` `v12.4.3`) — **non intégré avant décision explicite au J4** | **Apache-2.0** ([`qpdf/qpdf`](https://github.com/qpdf/qpdf)) | Dépend de notre build NDK | **Non vérifié** *(aucune distribution Android officielle)* | **Effort réel chiffré** : cross-compilation CMake/NDK de QPDF + dépendances (`zlib`, `libjpeg-turbo`, backend crypto) + pont JNI maison ≈ **3 à 5 jours** de mise en place puis maintenance continue à chaque montée NDK/QPDF. QPDF ne génère pas les flux d’apparence des annotations. À ne proposer comme nouvelle dépendance (`ANDROID.md` § 1) que si le besoin terrain se confirme au J4. |
| **Stack Android standard** | Compose `foundation`, Room, DataStore, Hilt, Coroutines, Serialization (`ANDROID.md` § 2) | Apache-2.0 | Natif | **À mesurer au build Release J1** *(non vérifié a priori)* | **Sans Material 3**, zéro Play Services, zéro `INTERNET`. |

**Impact poids APK (`arm64-v8a`, R8 `minify` + `shrinkResources`)** : le socle natif `arm64-v8a` total pèse **~4,94 Mio** non compressé (`libpdfium.so` `4 738 808` o + `libpdfiumandroid.so` `441 096` o), complété en runtime par `guava:33.6.0-android` que R8 élague. Le poids exact de l’APK Release final sera mesuré dès le jalon J1 (aucun second moteur C++ n’est ajouté au J4 tant que QPDF reste non retenu).

---

## 5. Feuille de route en jalons (J0 → J5)

| Jalon | Version cible | Périmètre livré | Critère de sortie / preuve |
|---|---|---|---|
| **J0 — Cadrage & DA** | — | Choix du nom, métaphore unique, palettes testées, typographie OFL, **planche HTML validée** (`DESIGN.md`), propositions d’**icône objet fait main intégrant le trait horizontal signature**, création `ROADMAP.md` / `CONVENTIONS.md` / `CLAUDE.md`. | Planche HTML validée par l’auteur + arbitrages techniques figés. |
| **J1 — Socle & Moteur de lecture pur** | `v0.1.0` | Projet multi-modules (`build-logic`, `libs.versions.toml`, `checkHardcodedUiText`, CI), système UI maison (`:core:ui` sans M3), icône adaptative + monochrome, `:core:pdf-render` (`PdfEngine` + `io.legere:pdfiumandroid:2.0.3` + tuiles 512 px 520 dpi + hygiène `forceDarkAllowed=false` / `BRIGHTNESS_OVERRIDE_NONE`), ouverture `ACTION_VIEW` (Cale) & SAF, pinch-to-zoom / pan inertiel 144 Hz, 4 thèmes de lecture, reprise exacte. | Ouverture fluide d’un PDF 200 Mo / 1000 pages sur AVD `Xiaomi_15T_Pro` (520 dpi), blanc `#FFFFFF` vérifié, poids APK Release mesuré, `matrice.sh` + `ui.py check` verts, `PaletteContrastTest` vert. |
| **J2 — Navigation libre d’excellence (MVP complet)** | `v0.2.0` | Double-tap intelligent colonne, verrou horizontal, *auto-crop* des marges, barre rapide avec aperçu miniature, saut de page, **pile d’historique « Retour p. X »**, liens internes/externes sécurisés, sommaire (*outline*), signets perso, grille de miniatures (cache LRU atomique), recherche plein texte streaming (accents FR), sélection/copie de texte, mots de passe, curseur luminosité optionnel, « garder écran allumé », impression & partage, écran Récents/Favoris. | Tests JVM `:core:domain` complets, recette complète sur Xiaomi 15T Pro (APK release GitHub). **L’app remplace dès ici 100 % du lecteur natif Xiaomi.** |
| **J3 — Lecture avancée & Multi-documents** | `v0.3.0` | Multi-onglets persistés, *auto-crop* uniforme pair/impair + recadrage manuel, mode double page (paysage + couverture), mode Texte / *Reflow* (accessibilité 200 %), réglage contraste/gamma scans, préservation sélective des photos en mode Sombre intelligent. | Passage `matrice.sh` (police 200 % + sombre) et test de fluidité 144 Hz (`gfxinfo`). |
| **J4 — Boîte à outils PDF locale atomique (V1)** | `v0.4.0` | Module `:core:pdf-edit` sur **PDFium seul** (**fork local du wrapper** ajoutant les appels manquants dans `pdfiumandroid.cpp`, à confirmer au J4 + écriture atomique `.tmp` vérifiée) : organisation visuelle des pages (réordonner, pivoter, supprimer, extraire), fusion & découpe par plages, Images → PDF (dont partage depuis **Aves**) & export pages → PNG/WebP, annotations standard (surlignage, soulignement, barré, notes) & signature manuscrite réutilisable. *Décision à prendre en fin de J4 : ajout éventuel de QPDF pour AES-256 / compression / linéarisation.* | Tests d’intégrité PDF round-trip (réouverture PDFium + vérification dans **PdfCraft** sur PC), zéro corruption en cas d’annulation. |
| **J5 — Finition, V2 Power-User & 1.0** | `v1.0.0` | Formulaires AcroForm interactifs, comparaison côte à côte, suites éventuelles décidées au J4 (chiffrement AES-256 / compression / linéarisation ; OCR Tesseract à modèles importés manuellement), moments signatures (`DESIGN.md` § 6), recette terrain complète `docs/RECETTE.md`, README illustré (`design/screenshots/*.webp`). | Recette terrain validée sur Xiaomi 15T Pro, 0 warning lint, release `v1.0.0` signée. |

---

## 6. Rappels pour le futur J0 (Direction Artistique & Famille)

À ne pas démarrer maintenant — simplement verrouillés pour le J0 afin de ne rien réutiliser de `FAMILLE.md` ni de **Cale** :
- **Déjà pris à éviter absolument** :
  - *Métaphores* : la ligne/parcours (Dromos), le topo papier & encre (Topo — attention à ne pas refaire « encre sur papier de topo » !), le chemin du signal (Brut), la graduation (Kalos), la mise en place/bol (Popote), le fichier d’index (FMHY Radar), l’étagère CoverFlow (Socle), **la cale et le manifeste de cargaison (Cale)**.
  - *Polices* : Syne, Big Shoulders Display, Barlow Condensed, Bricolage Grotesque, Fraunces, Space Grotesk, **Archivo** ; Manrope, Instrument Sans, Hanken Grotesk, Inter, Public Sans, Plus Jakarta Sans, **Schibsted Grotesk** ; IBM Plex Mono, Share Tech Mono, Martian Mono, JetBrains Mono, Fira Code, **Azeret Mono**.
  - *Accents* : corail `#EE6055`, orange topo `#C46A1C`/`#F2A65A`, ambre `#FFB238`, jade `#3CCB98`, safran `#F2A516`, aubergine `#4B1F45`, cobalt `#1A45B8`/`#76ACFF`, pétrole `#085A66`/`#45CEDB`, cramoisi `#C9204D`/`#E85B7B`, **lichen `#A6DC50` & acier `#5AC2EE` (Cale)**.
- **Préférence icône actée** : un **vrai objet fait main** (pas une simple lettre) intégrant le **petit trait horizontal signature** de la famille, dans le canevas 108 / cercle sûr 66 avec couches adaptatives + `ic_launcher_monochrome`.

---

## 7. Arbitrages clés à trancher avant le J0

Voici les **4 décisions structurantes** à valider ensemble avant d’ouvrir le J0 :

1. **Moteur de rendu PDF** :
   - *Recommandation* : **PDFium via `io.legere:pdfiumandroid:2.0.3`** (dernière stable Maven Central du 26/07/2026 ; `3.0.x` en alpha), licence `Apache-2.0` (wrapper) + `BSD-3-Clause` (PDFium), aligné **16 Ko** (segments `LOAD` vérifiés à 16 384 o sur `libpdfium.so` et `libpdfiumandroid.so`, total natif **~4,94 Mio** non compressé en `arm64-v8a` ; `guava:33.6.0-android` transitif élagué par R8 et mesuré au J1), isolé derrière notre interface `PdfEngine` pour couvrir le risque mainteneur unique (~105 étoiles).
   - *Alternative* : **MuPDF** (très complet mais écarté uniquement pour son **poids** et la **lourdeur du build NDK / dépôt externe** ; l’AGPL-3.0 n’est pas bloquante pour une app libre sur GitHub).
2. **Moteur d’édition / manipulation PDF (J4 / V1)** :
   - *Recommandation (à confirmer au J4)* : **PDFium seul** via un **fork local du wrapper** (ajout de `FPDF_CreateNewDocument`, `FPDF_ImportPages`, `FPDFPage_SetRotation`, `FPDFPage_New`, `FPDFAnnot_*` dans `pdfiumandroid.cpp`, publié en module local, car l’AAR ne fournit pas de module Prefab) — pour organiser, fusionner, découper, pivoter, extraire, annoter et enregistrer (`FPDFPage_Delete` et `FPDF_SaveAsCopy` déjà présents) **sans second moteur C++**.
   - *À décider au J4* : **chiffrement AES-256, compression et linéarisation**. QPDF n’ayant **aucune distribution Android officielle** (compilation CMake/NDK + dépendances `zlib`/`libjpeg-turbo`/crypto + pont JNI maison ≈ 3 à 5 jours + maintenance, et sans génération de flux d’apparence `/AP`), son ajout ne sera proposé en nouvelle dépendance (`ANDROID.md` § 1) que si ces besoins sont réellement confirmés au J4.
3. **Priorité entre J3 (lecture avancée) et J4 (outils PDF)** :
   - Confirmer qu’on livre d’abord un **lecteur quasi irréprochable en J1 → J2 → J3** (qui remplace dès J2 le lecteur Xiaomi au quotidien), avant d’intégrer le fork local du wrapper PDFium en **J4**.
4. **OCR hors ligne (Tesseract)** :
   - *Recommandation* : **hors APK de base** (pour garder une app légère autour du seul `libpdfium.so`), éventuellement proposé en **V2 optionnelle** via import manuel de fichiers `.traineddata` depuis Cale (zéro permission `INTERNET`).
