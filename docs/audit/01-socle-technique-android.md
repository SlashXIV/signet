# 01 — Socle technique Android (API 26 → 37) & Xiaomi 15T Pro (HyperOS 4)

> **Cible matérielle et logicielle** : **Xiaomi 15T Pro** (HyperOS 4, Android 17 / API 37, écran OLED 144 Hz · 1280 × 2772 · **520 dpi**, sans root, stockage UFS 4.1), avec compatibilité descendante **minSdk 26** (Android 8.0) jusqu’à **targetSdk 37**, distribution F-Droid / GitHub Releases, **zéro service Google** et **zéro permission `INTERNET`**.
>
> Retour au sommaire : [README.md](./README.md) · Suite : [02-benchmark-github-top-repos.md](./02-benchmark-github-top-repos.md)

---

## 1. Comparatif approfondi des moteurs de rendu et de manipulation PDF FOSS

Sur Android, il n’existe **aucun moteur unique parfait** qui combine à la fois rendu ultra-rapide à 144 Hz, édition structurelle complète sans perte, licence permissive et poids plume. Un lecteur d’excellence sépare donc deux responsabilités distinctes :
1. **le moteur de rendu et d’inspection** (rasterisation par tuiles, texte, recherche, liens, sommaire, formulaires en lecture) ;
2. **le moteur de manipulation structurelle et d’écriture** (fusion, découpe, réordonnancement, rotation, compression, métadonnées, mots de passe, sauvegarde d’annotations).

### 1.1 Matrice comparative des moteurs FOSS (état vérifié au 10 décembre 2026)

| Moteur / Bibliothèque | Rôle principal | Licence (source) | Couverture spec PDF | Netteté 520 dpi & tuiles | Cadence 144 Hz | Poids APK (`arm64-v8a`) | Alignement pages **16 Ko** (API 35–37) | Maintenance & verdict |
|---|---|---|---|---|---|---|---|---|
| **Android `PdfRenderer`** (`android.graphics.pdf`) | Rendu basique système | AOSP / Apache-2.0 ([Android SDK](https://developer.android.com/reference/android/graphics/pdf/PdfRenderer)) | Moyenne (API 21–34) → Étendue en API 35+ (mots de passe, formulaires, recherche) | Bonne (via matrice de clip) | Bonne | **0 Mo** (OS) | Natif OS | **Insuffisant seul sur API 26–34** : pas de texte, pas de liens, pas de sommaire, pas de mots de passe avant API 35, une seule page ouverte à la fois (`IllegalStateException`). |
| **Jetpack `androidx.pdf`** (`pdf-viewer-fragment` / `pdf-compose`) | Visionneuse prête à l’emploi | Apache-2.0 ([AndroidX PDF](https://developer.android.com/jetpack/androidx/releases/pdf)) | Bonne (PDFium système isolé) | Bonne (rendu deux passes) | Moyenne (UI imposée) | Non vérifié | Natif OS | **À écarter comme moteur principal** : exige `minSdk 28` + SDK Extensions ≥ 13 pour certaines fonctions, UI figée incompatible avec `DESIGN.md` (`compose.foundation` sans M3), aucun contrôle fin sur les gestes libres, l’*auto-crop* ou les thèmes de rendu personnalisés. |
| **PDFium** via **`io.legere:pdfiumandroid`** (`PdfiumAndroidKt` **2.0.3**) | **Rendu + texte + liens + sommaire + suppression/sauvegarde** | **Apache-2.0** (wrapper, L. 1–16) + **BSD-3-Clause** (PDFium, L. 18–43) ([`LICENSE`](https://github.com/johngray1965/PdfiumAndroidKt/blob/main/LICENSE)) ; GitHub retourne `NOASSERTION` à cause de la concaténation | **Excellente** (moteur de Chrome/Android) | **Excellente** (`FPDF_RenderPageBitmapWithMatrix` exposé) | **Excellente** (C++ + API Coroutines `PdfiumCoreKt`) | **~4,94 Mio natif `arm64-v8a`** non compressé (`libpdfium.so` `4 738 808` o + `libpdfiumandroid.so` `441 096` o dans `pdfiumandroid-core-2.0.3.aar`) + dépendance transitive `com.google.guava:guava:33.6.0-android` en runtime ([POM 2.0.3](https://repo1.maven.org/maven2/io/legere/pdfiumandroid/2.0.3/pdfiumandroid-2.0.3.pom), hors services Google ; élaguée par R8, à mesurer au J1) | **Oui** (`LOAD` alignés à **16 384 o** vérifiés sur les deux `.so` `arm64-v8a`) | **Meilleur candidat (MVP → J4)**. Dernière stable Maven Central : **`2.0.3`** (26/07/2026, branche `3.0.x` en alpha `3.0.4-alpha01`, [metadata Maven](https://repo1.maven.org/maven2/io/legere/pdfiumandroid/maven-metadata.xml)). **Risque** : petit projet (~105 étoiles), un seul mainteneur → parade via notre interface `PdfEngine` (fork ou JNI maison). Ne jamais utiliser l’ancien `barteksc/PdfiumAndroid` (abandonné, cassé 16 Ko). |
| **MuPDF** (`com.artifex.mupdf:fitz`) | Rendu + texte + reflow + annotations + édition | **AGPL-3.0** ([`ArtifexSoftware/mupdf`](https://github.com/ArtifexSoftware/mupdf) / [`mupdf-android-viewer`](https://github.com/ArtifexSoftware/mupdf-android-viewer)) | **Excellente** (PDF, XPS, CBZ, EPUB, SVG ; annotations & AcroForm natifs) | **Excellente** | **Excellente** | Plus lourd que PDFium (polices embarquées ; taille `arm64-v8a` exacte **non vérifiée**) | Non vérifié sur l’artefact Maven | **Écarté uniquement pour son poids et la lourdeur de son build** (compilation C/NDK complexe + dépôt Maven externe Artifex ; contrainte constatée aussi dans `Karna14314/Pdf_Tools/app/build.gradle.kts`). *Note : la licence AGPL-3.0 n’est **pas** bloquante pour une application libre publiée sur GitHub.* |
| **QPDF** (`qpdf/qpdf` `v12.4.3`) | Manipulation structurelle, chiffrement AES-256, compression/linéarisation | **Apache-2.0** ([`qpdf/qpdf`](https://github.com/qpdf/qpdf), release `v12.4.3` du 05/12/2026) | **Excellente** (structure PDF, flux d’objets, AES-256, linéarisation) | N/A (pas de rasteriseur, **ne génère pas** les flux d’apparence `/AP` des annotations) | N/A | **Non vérifié** (aucun binaire Android fourni) | Dépend de notre compilation NDK | **Aucune distribution Android officielle** : l’intégrer impose de compiler QPDF + ses dépendances (`zlib`, `libjpeg-turbo`, backend crypto) en CMake/NDK et de maintenir un pont JNI maison. **Reporté en « à décider au J4 »** uniquement si chiffrement AES-256 / compression / linéarisation s’avèrent indispensables. |
| **PDFBox-Android** (`TomRoush/PdfBox-Android` `v2.0.27.0`) | Manipulation, annotations, formulaires, texte | **Apache-2.0** ([`TomRoush/PdfBox-Android`](https://github.com/TomRoush/PdfBox-Android)) | Bonne | N/A (rasterisation Java lente, à proscrire) | Lent sur gros PDF | Non vérifié en APK final (piège BouncyCastle post-quantique documenté dans [`Karna14314/Pdf_Tools/app/build.gradle.kts`](https://github.com/Karna14314/Pdf_Tools/blob/main/app/build.gradle.kts)) | Pur Java (compatible 16 Ko) | **Maintenance arrêtée / au ralenti** : dernière release `v2.0.27.0` le 02/01/2023, dernier push le 18/03/2024. Gourmand en tas JVM sur gros PDF. Non retenu. |
| **OpenPDF** (`LibrePDF/OpenPDF`) | Génération PDF | **`MPL-2.0 OR LGPL-2.1+`** ([`LICENSE.md`](https://github.com/LibrePDF/OpenPDF/blob/master/LICENSE.md)) | Création PDF uniquement | N/A | Rapide en écriture | Non vérifié | Pur Java | Actif (push 10/12/2026), redondant pour un usage mobile face à `android.graphics.pdf.PdfDocument` (AOSP, 0 Mo) ou PDFium. |
| **PoDoFo** (`podofo/podofo`) | Édition bas niveau, signatures | **LGPL-2.0** ([`COPYING.LGPL`](https://github.com/podofo/podofo/blob/master/COPYING.LGPL)) | Bonne | N/A | Rapide (C++) | Non vérifié (aucune distribution Android officielle) | Dépend d’une compilation NDK | Actif (push 09/12/2026), même charge de cross-compilation C++/NDK que QPDF avec des dépendances supplémentaires. Non retenu. |

### 1.2 Audit du code source de `johngray1965/PdfiumAndroidKt` (tag `2.0.3`)

Le dépôt [`johngray1965/PdfiumAndroidKt`](https://github.com/johngray1965/PdfiumAndroidKt) (tag `2.0.3`, identique à `main` au 10/12/2026) est un petit projet (~105 étoiles, un seul mainteneur principal). L’application devra impérativement encapsuler tous les appels derrière une interface interne `PdfEngine` dans `:core:pdf-render` afin de pouvoir basculer sur un fork ou un pont JNI maison sans toucher au reste du code.

L’inspection directe de [`pdfiumandroid/core/src/main/cpp/pdfiumandroid.cpp`](https://github.com/johngray1965/PdfiumAndroidKt/blob/2.0.3/pdfiumandroid/core/src/main/cpp/pdfiumandroid.cpp) et des wrappers Kotlin (`NativeDocument.kt`, `PdfDocument.kt`, `PdfDocumentKt.kt`, `NativePage.kt`, `PdfPage.kt`, `PdfTextPage.kt`) sur le tag `2.0.3` donne l’état exact des 10 familles de fonctions PDFium :

| Fonction / famille PDFium | Statut dans `PdfiumAndroidKt 2.0.3` | Preuve dans le code source (tag `2.0.3`) |
|---|---|---|
| **`FPDF_ImportPages`** | **Absente** *(à ajouter en JNI)* | En-tête présent dans `include/fpdf_ppo.h`, **aucun appel** dans `pdfiumandroid.cpp`. |
| **`FPDFPage_Delete`** | **Exposée** | `pdfiumandroid.cpp` L. 782–793 (appel L. 790) → `NativeDocument.kt` L. 62 → `PdfDocument.kt` L. 132 & `PdfDocumentKt.kt` L. 103 (`deletePage`). |
| **`FPDFPage_SetRotation`** | **Absente** *(à ajouter en JNI)* | Seule la lecture `FPDFPage_GetRotation` est appelée (`pdfiumandroid.cpp` L. 2065, 2471 → `PdfPage.kt` L. 125 `getPageRotation`). |
| **`FPDFPage_New`** *(+ `FPDF_CreateNewDocument`)* | **Absente** *(à ajouter en JNI)* | En-tête présent dans `include/fpdf_edit.h`, **aucun appel** dans `pdfiumandroid.cpp`. |
| **`FPDFAnnot_*` (création / édition)** | **Absente** *(à ajouter en JNI)* | En-tête présent dans `include/fpdf_annot.h`, **aucun appel** `FPDFAnnot_*` dans `pdfiumandroid.cpp` (seul le rendu des annotations existantes via le drapeau `FPDF_ANNOT` est actif). |
| **`FPDF_SaveAsCopy`** | **Exposée** | `pdfiumandroid.cpp` L. 901–919 (appel L. 915) → `NativeDocument.kt` L. 173 → `PdfDocument.kt` L. 246 & `PdfDocumentKt.kt` L. 191 (`saveAsCopy`). |
| **`FPDFText_*`** | **Exposée** *(très complète)* | `pdfiumandroid.cpp` L. 296, 971, 1834–1996, 2148–2243, 2395–2450 (`LoadPage`, `ClosePage`, `CountChars`, `GetText`, `GetUnicode`, `GetCharBox`, `GetCharIndexAtPos`, `CountRects`, `GetRect`, `GetBoundedText`, `GetFontSize`, `FindStart`/`Next`/`Prev`/`GetSchResultIndex`/`GetSchCount`/`FindClose`) → `PdfTextPage.kt` L. 74–227 & `PdfTextPageKt.kt`. |
| **`FPDFLink_*`** | **Exposée** | `pdfiumandroid.cpp` L. 1771, 2017–2050, 2251–2351 (`Enumerate`, `GetDest`, `GetAction`, `GetAnnotRect`, `LoadWebLinks`, `CloseWebLinks`, `CountWebLinks`, `GetURL`, `CountRects`, `GetRect`, `GetTextRange`) → `PdfPage.kt` L. 384 (`getPageLinks`) & `PdfTextPage.kt` L. 219 (`loadWebLink`). |
| **`FPDFBookmark_*`** | **Exposée** *(lecture)* | `pdfiumandroid.cpp` L. 846–899, 2130 (`GetFirstChild`, `GetNextSibling`, `GetTitle`, `GetDest`) → `NativeDocument.kt` L. 111–162 → `PdfDocument.kt` L. 234 & `PdfDocumentKt.kt` L. 161 (`getTableOfContents`). |
| **`FPDF_RenderPageBitmapWithMatrix`** | **Exposée** | `pdfiumandroid.cpp` L. 1365–1381 (appel L. 1380 via `fillAndRenderPage`, invoqué L. 1185, 1302, 1460, 1517, 1717) → `NativePage.kt` L. 157, 209 → `PdfPage.kt` L. 363–381 (`renderPageBitmap(bitmap, matrix, clipRect)`) & `PdfDocument.kt` L. 167–217 (`renderPages`). |

**Conséquence directe pour le projet** :
- **En MVP (J1–J3)** : `io.legere:pdfiumandroid:2.0.3` expose déjà **100 % des primitives de rendu par matrice/tuiles, texte, recherche, liens et sommaire** sans écrire une ligne de C++.
- **En V1 (J4)** : `pdfiumandroid-core-2.0.3.aar` fournissant `libpdfium.so` précompilé **sans module Prefab**, lier un `.so` séparé depuis un autre module serait fragile ; l’option la plus simple est un **fork local du wrapper** ajoutant `FPDF_CreateNewDocument`, `FPDF_ImportPages`, `FPDFPage_SetRotation`, `FPDFPage_New` et `FPDFAnnot_*` directement dans `pdfiumandroid.cpp` (publié en module local), ce qui couvre l’organisation de pages, la fusion/découpe, les annotations et l’enregistrement (`FPDF_SaveAsCopy` déjà prêt) **sans ajouter un second moteur C++ dans l’APK**.

### 1.3 Gestion mémoire sur gros PDF (200+ Mo / 1000+ pages) et *Tile Rendering* 520 dpi

Sur un **Xiaomi 15T Pro** (1280 × 2772 px à 520 dpi), une page A4 affichée plein écran occupe environ **1280 × 1810 px**. En zoom ×5 (fréquent sur un plan technique, une partition, un schéma ou un PDF double colonne), la page entière représenterait **6400 × 9050 px**, soit **231 Mo** en `ARGB_8888` pour une seule page : allouer un bitmap pleine page provoquerait un crash `OutOfMemoryError` immédiat.

L’architecture indispensable dans `:core:pdf-render` repose donc sur un **rendu pyramidal à deux passes + tuiles** :

```mermaid
flowchart LR
    Viewport["Viewport Compose<br/>(zoom, panXY, pages visibles)"] --> Pass1["Passe 1 : Base basse déf.<br/>(0,5× largeur écran, RGB_565)<br/>~0,6 Mo/page · < 8 ms"]
    Viewport --> Grid["Calcul des tuiles visibles<br/>(grilles 512 × 512 px + marge 1 tuile)"]
    Grid --> Cache["Cache mémoire LRU BitmapPool<br/>(budget borné ~64–96 Mo)"]
    Cache -- "Miss" --> Queue["File prioritaire annulable<br/>(LIFO sur le viewport courant)"]
    Queue --> Native["PDFium renderPageBitmap<br/>(sous-rectangle exact à l’échelle courante)"]
    Native --> Cache
    Cache --> Canvas["Compose Canvas + graphicsLayer<br/>(composition GPU 144 Hz sans recomposition)"]
```

Règles d’ingénierie à verrouiller dès le socle :
- **Jamais de bitmap pleine page au-delà de zoom 1,5×** : découpage automatique en tuiles fixes **512 × 512 px** (1 Mo par tuile en `ARGB_8888` ; à noter que la KDoc de `PdfPage.kt` L. 316 dans `PdfiumAndroidKt` avertit que `RGB_565` divise la RAM par deux mais coûte plus cher à rasteriser — privilégier `ARGB_8888` sur les tuiles interactives à 144 Hz).
- **Rendu à l’échelle pixel exacte (`densityDpi = 520`)** : ne jamais rasteriser en `dp` puis upscaler par Compose (source n° 1 de texte flou sur les écrans haute densité).
- **Annulation agressive** : dès que l’utilisateur scrolle ou zoome, toutes les tâches de tuiles sorties du viewport sont annulées via `Job.cancel()` avant de toucher au verrou natif PDFium.
- **Concurrence PDFium maîtrisée** : la bibliothèque C++ PDFium n’est **pas thread-safe sur un même `FPDF_DOCUMENT`**. Solutions propres : un dispatcher mono-thread dédié au rendu interactif (prioritaire) + un second descripteur/instance en lecture seule pour la recherche plein texte et les miniatures en arrière-plan, afin qu’une recherche sur 1000 pages ne fige jamais le rendu à 144 Hz.
- **Réutilisation de `Bitmap` (`BitmapPool`)** : éviter les pics du ramasse-miettes ART qui causent des micro-saccades (*jank*) sur un écran 144 Hz (budget image : **6,94 ms** par frame !).
- **Pages mémoire 16 Ko (Android 15–17)** : vérification systématique en CI (`readelf -l *.so` / contrôle AGP) que chaque binaire natif embarqué (`libpdfium.so` et tout pont JNI maison) est aligné sur `0x4000` (16 Ko). Pour limiter le poids APK, proposer un split `arm64-v8a` dédié au Xiaomi 15T Pro.

---

## 2. Résolution des irritants Xiaomi 15T Pro / HyperOS 4

### 2.1 Cause tranchée de l’assombrissement sur Xiaomi 15T Pro

Un test terrain direct sur le **Xiaomi 15T Pro** (HyperOS 4) a tranché la cause : **seul le lecteur PDF natif de Xiaomi assombrit l’affichage**, tandis que les autres lecteurs PDF installés sur le même téléphone affichent un blanc pur et lumineux.

La cause n’est donc **pas** une contrainte incontournable du système HyperOS ni de la dalle OLED, mais **le comportement propre du lecteur PDF natif de Xiaomi** (gestion interne de thème/contraste, filtre de rendu ou réglage de luminosité spécifique à cette application). Il n’existe par ailleurs aucune API Android permettant à une fenêtre de « déclarer son rendu » pour contourner la régulation matérielle APL d’une dalle OLED — et le test terrain confirme que le problème ne vient pas de là.

En concevant notre propre surface de rendu (rasterisation PDFium sur fond `#FFFFFF` pur sans filtre en mode *Original pur*), l’irritant disparaît par construction.

### 2.2 Hygiène technique pour un rendu fidèle, net et lumineux

Par simple hygiène défensive (afin d’éviter toute interférence future d’une option *Mode sombre par application* ou d’une surcharge involontaire de luminosité) :
- **Désactivation explicite du Force Dark** : `<item name="android:forceDarkAllowed">false</item>` dans `themes.xml` (`values/` et `values-night/`) et `view.isForceDarkAllowed = false` (API 29+) sur la vue racine Compose.
- **Profil colorimétrique fidèle** : rendu des tuiles PDF dans l’espace **sRGB** propre (`ColorSpace.Named.SRGB`).
- **Luminosité respectueuse du système par défaut** : `window.attributes.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE` (`-1f`) par défaut, avec un **curseur de luminosité dédié optionnel** dans la barre rapide du lecteur (activé uniquement à la demande, réinitialisable en un tap).
- **Contraste d’encadrement maîtrisé** : en mode *Original pur*, entourer la page blanche (`#FFFFFF`) d’un fond de plan de travail neutre défini en J0 avec un filet net, sans jamais teinter la page elle-même.

### 2.3 Les 4 vrais thèmes de lecture maîtrisés (au choix en 1 tap)

Le rendu de la **page PDF** est strictement découplé du thème Clair/Sombre de l’interface de l’app : on peut utiliser une interface sombre tout en lisant un PDF en *Original pur*, ou activer un thème de page dédié la nuit.

| Mode de page | Implémentation technique (GPU `ColorMatrix` / shader Compose, coût ~0 ms à 144 Hz) | Préservation photos/schémas | Usage idéal |
|---|---|---|---|
| **1. Original pur** *(défaut)* | Aucun filtre (`ColorFilter = null`), fond de page `#FFFFFF` pur avant rasterisation PDFium. | **100 % fidèle** | Lecture de jour, factures, schémas, plans, photos, documents couleur. |
| **2. Papier / Sépia** | Matrice colorimétrique multiplicative chaude (blanc `#FFFFFF` → papier chaud `#F6EFE0`, noir `#000000` → encre brun-noir `#241F18`), zéro voile gris. | Excellente (légère chaleur homogène) | Lecture longue en intérieur sans agression bleutée. |
| **3. Sombre intelligent** | **Option A (rapide, GPU)** : inversion de luminance + rotation de teinte de 180° (`Smart Invert` — inverse noir/blanc tout en gardant les couleurs de surlignage, graphiques et liens cohérentes : le bleu reste bleu, le rouge reste rouge !). **Option B (avancée, V1)** : détection des objets images PDF via PDFium (`FPDFPage_GetObject` / `FPDF_PAGEOBJ_IMAGE`) pour exclure leurs rectangles du filtre d’inversion afin de laisser les photos intactes ! | **Préservée** (teintes cohérentes en MVP, photos intactes en V1) | Lecture nocturne confortable sur documents mixtes (articles, cours, manuels). |
| **4. Noir OLED** | Même principe que *Sombre intelligent* avec point noir calé sur **`#000000` absolu** (pixels éteints sur la dalle OLED du Xiaomi 15T Pro) et texte gris doux `#D6D6D6` pour éviter le *smearing* violet OLED lors du défilement à 144 Hz. | Identique au Sombre intelligent | Lecture dans le noir total + économie maximale de batterie. |

> **Astuce OLED 144 Hz** : sur dalle AMOLED, un contraste `#FFFFFF` sur `#000000` crée un léger traînage sombre (*black smearing*) lors du scroll rapide. Caler le texte du mode Noir OLED autour de `#D8D8D8` (et proposer un réglage de contraste fin) supprime cet effet tout en gardant un rapport de contraste > 14:1.

---

## 3. Moteur de gestes et de navigation libre à 144 Hz

Pour effacer toute sensation de rigidité du lecteur Xiaomi natif, la surface de lecture est construite sur mesure avec `compose.foundation` (`Canvas` + `pointerInput`), sans `WebView` ni `ViewPager` rigide :

### 3.1 Physique tactile calibrée pour 144 Hz
- **Pinch-to-zoom continu centré sur le foyer** : facteur libre de **0,5× à 12×** (sans paliers forcés), ancré sur le centroïde exact des deux doigts, avec léger rebond élastique (`SpringSpec`) uniquement si l’on dépasse les bornes min/max.
- **Pan inertiel (fling) 2D naturel** : utilisation de `VelocityTracker` + `exponentialDecay` sur X et Y simultanément, interrompu instantanément au moindre effleurement (`down`).
- **Verrouillage horizontal (*Horizontal Lock*)** : lorsqu’on lit en mode ajusté à la largeur (ou après *auto-crop*), un verrou optionnel (activable en 1 tap ou par seuil d’angle de glissement) empêche la page de dériver légèrement à gauche/droite quand le pouce scrolle verticalement.
- **Double-tap intelligent** :
  1. sur un PDF multi-colonnes (article scientifique, journal), détection de la boîte englobante de la colonne ou du bloc de texte sous le point touché (via `PdfTextPage` / rectangles de texte) → zoom fluide centré exactement sur la largeur de la colonne ;
  2. à défaut (page scannée), cycle configurable *Ajuster largeur* ↔ *Zoom 2× centré sur le tap* ↔ *Page entière* (ou retour au recadrage *auto-crop*).
- **Détection de bord de page** : en mode page par page zoomé, atteindre le bord droit/bas résiste légèrement avant de tourner la page au geste suivant (évite les changements de page accidentels pendant qu’on lit une zone zoomée).
- **Zones tactiles optionnelles & boutons volume** : tap sur les bords gauche/droit pour avancer/reculer d’une page (désactivable), tap central pour masquer/afficher les barres de contrôle (*mode immersif*), et défilement optionnel par boutons Volume +/-.

### 3.2 Modes d’affichage et sens de lecture
- **Vertical continu** *(défaut naturel mobile)* : pages enchaînées avec un fin espacement configurable, défilement libre sans arrêt forcé.
- **Horizontal continu** : ruban horizontal continu (utile pour les planches larges ou présentations).
- **Page par page (*snap*)** : verrouillage net page par page (vertical ou horizontal).
- **Double page (paysage / grand écran)** : affichage côte à côte avec bascule *« Page de couverture seule »* (pour ne pas décaler les doubles pages d’un livre ou magazine).
- **Sens de lecture** : Gauche → Droite (standard) ou **Droite → Gauche** (manga, bandes dessinées japonaises, documents arabes/hébreux), mémorisé **par document**.

### 3.3 Recadrage automatique des marges blanches (*Auto-crop*)
Indispensable sur téléphone (écran 6,8" ratio allongé vs pages A4 à grandes marges) :
- **Méthode rapide et universelle** (fonctionne sur PDF vectoriels **et** scannés) : rasterisation miniature basse résolution (~250 px de large) d’un échantillon de pages (ou de la page courante) → balayage de luminance des 4 bords avec seuil adaptatif (pour ignorer un léger grain de scan) → calcul d’une `NormalizedCropRect(left, top, right, bottom)` + marge de respiration de 2 %.
- **Modes d’auto-crop** :
  - *Désactivé* ;
  - *Par page* (idéal si les marges varient) ;
  - *Uniforme pair / impair* (idéal pour les livres scannés aux marges intérieures asymétriques — le standard popularisé par KOReader et Orion Viewer) ;
  - *Manuel* (poignées de recadrage ajustables si un en-tête ou numéro de page parasite l’auto-détection).

### 3.4 Reprise exacte de lecture
Chaque document persiste en Room : `pageIndex`, `zoomScale`, `normalizedOffsetX`, `normalizedOffsetY`, `scrollMode`, `pageTheme`, `autoCropMode`, `readingDirection`, `lastOpenedAt`. À la réouverture, la restauration s’applique **avant le premier rendu visible** (zéro saut visuel de la page 1 vers la page 142).

---

## 4. Texte, recherche, liens, sommaire, chiffrement & formulaires

### 4.1 Extraction et sélection de texte fiable
- PDFium expose `FPDFText_LoadPage` / `FPDFText_GetCharBox` / `FPDFText_GetBoundedText` (wrapper `PdfTextPageKt` dans `PdfiumAndroidKt`).
- **Sélection tactile fluide** : appui long sur un mot → calcul de son rectangle exact en coordonnées PDF → projection inverse en coordonnées écran → deux poignées manipulables pour étendre la sélection (avec loupe ou décalage au-dessus du doigt), suivies d’une barre contextuelle rapide (*Copier*, *Rechercher dans le PDF*, *Surligner* en V1, *Partager le texte*).
- **Mode texte / *Reflow*** (V1) : extraction structurée par paragraphes/lignes pour lire un PDF dense sur mobile avec police et taille librement ajustables (y compris à 200 % d’accessibilité `DESIGN.md`).

### 4.2 Recherche plein texte rapide (sans bloquer l’UI à 144 Hz)
- Exécution en `Flow<SearchProgress>` sur `Dispatchers.Default` via un handle PDFium dédié en lecture seule.
- **Streaming progressif** : les résultats s’affichent au fil de la découverte dès la première seconde (pas d’attente de la fin d’un livre de 1000 pages), avec compteur tabulaire `tnum` (*« 3 / 47 »*), liste des extraits en contexte et saut instantané vers chaque occurrence.
- **Surlignage exact** : `FPDFText_FindStart` / `FPDFText_GetRect` renvoie les rectangles exacts de chaque occurrence (y compris sur un mot coupé en fin de ligne), dessinés directement en overlay vectoriel sur le `Canvas` Compose (occurrence active distincte des autres).
- **Normalisation intelligente** : option *Ignorer la casse* (par défaut) et *Ignorer les accents* (crucial en français : chercher `resume` trouve `résumé` et `Résumé`).

### 4.3 Table des matières, signets et pile d’historique des liens
- **Sommaire (*Outline*)** : lecture de l’arbre de signets PDF (`getTableOfContents()`), affichage en tiroir/feuille hiérarchique pliable avec recherche dans le sommaire et mise en évidence de la section courante.
- **Liens internes + pile de retour (*Jump History Stack*)** :
  - Toute navigation non séquentielle (clic sur un lien interne de sommaire, renvoi de note de bas de page, référence de figure, saut via barre de recherche ou « Aller à la page ») empile `(pageIndex, zoom, offsetX, offsetY)` dans une pile bornée (ex. 50 entrées) dans `:core:domain`.
  - Une puce discrète **« Retour p. 14 »** apparaît aussitôt (et le geste Retour système peut dépiler l’historique de sauts avant de quitter le document, configurable). C’est l’un des manques les plus criants des lecteurs mobiles basiques.
- **Liens externes (zéro permission `INTERNET`)** :
  - Les URL (`http://`, `https://`, `mailto:`) sont détectées localement dans les annotations de lien PDF (`FPDFLink_GetAction`).
  - L’app ne télécharge **jamais** rien elle-même : elle affiche une petite feuille de confirmation montrant l’URL complète (protection anti-phishing / liens masqués) puis délègue au navigateur système (Brave) via `Intent(Intent.ACTION_VIEW, uri)`.

### 4.4 Chiffrement, formulaires AcroForm et annotations standard
- **Mots de passe** : détection d’erreur `FPDF_ERR_PASSWORD` → feuille de saisie protégée (zéro stockage en clair du mot de passe en base, optionnellement conservé uniquement en mémoire le temps de la session). Support AES-128 / AES-256 / RC4 natif en lecture via PDFium (chiffrement AES-256 en écriture à décider au J4).
- **Formulaires AcroForm** :
  - Lecture native des valeurs déjà remplies dès le MVP (PDFium avec `FPDF_ANNOT`).
  - Remplissage interactif (champs texte, cases à cocher, boutons radio, listes déroulantes) + aplatissement optionnel en V1/V2.
- **Annotations standard PDF (ISO 32000)** :
  - Rendu fidèle des annotations existantes (surlignages, notes, tampons, tracés d’encre) dès le MVP grâce au drapeau `FPDF_ANNOT`.
  - Création/édition/suppression d’annotations standard (interoperables avec **PdfCraft** sur PC, Okular, Acrobat, Firefox) en V1 : jamais de format propriétaire caché uniquement dans une base locale si l’utilisateur choisit d’enregistrer dans le PDF.

---

## 5. Accès fichiers, ouverture externe & sûreté des données

### 5.1 Ouverture instantanée depuis **Cale** et le système Android

L’inspection du code de **Cale** (`C:\Users\ifrim\dev\cale\core\fs\src\main\java\com\gabrielifrim\cale\core\fs\AndroidFileLauncher.kt`, L. 65–69 et L. 119–120) confirme qu’il lance les visionneuses externes avec un `Intent.ACTION_VIEW`, une URI `content://com.gabrielifrim.cale.fileprovider/...` et le seul drapeau `FLAG_GRANT_READ_URI_PERMISSION`. Les navigateurs (Brave), clients mail et messageries (Signal, WhatsApp, LocalSend) procèdent de la même manière.

Deux familles d’URI doivent donc être gérées impeccablement sans jamais planter :

| Origine de l’URI | Exemple | Persistable (`takePersistableUriPermission`) ? | Modifiable en place ? | Comportement attendu de notre app |
|---|---|---|---|---|
| **`FileProvider` temporaire** (Cale, Brave, LocalSend, messageries) | `content://com.gabrielifrim.cale.fileprovider/...` | **Non** (appeler `takePersistableUriPermission` lève `SecurityException`) | **Non** (lecture seule) | 1. Ouverture directe sur `ParcelFileDescriptor` (mode `"r"`) si seekable, ou copie tamponnée atomique dans le cache privé si flux non seekable (ex. pièce jointe mail). 2. Calcul d’une **empreinte rapide** (SHA-256 de `taille + 64 Ko début + 64 Ko fin`) pour retrouver la page, le zoom et les signets même si Cale rouvre le fichier demain sous une autre session. 3. En cas d’annotation/édition : proposer *« Enregistrer une copie »* via `ACTION_CREATE_DOCUMENT` (SAF). |
| **SAF persistant** (`ACTION_OPEN_DOCUMENT` / `ACTION_OPEN_DOCUMENT_TREE`) | `content://com.android.externalstorage.documents/document/...` | **Oui** (`FLAG_GRANT_PERSISTABLE_URI_PERMISSION`) | **Oui** (si `FLAG_GRANT_WRITE_URI_PERMISSION` accordé et document non lecture seule) | Stockage de l’URI persistante en Room pour l’historique *Récents* / *Favoris* / *Bibliothèque*, avec vérification de validité à la réouverture et ré-écriture atomique sécurisée en cas de modification. |

> **Remarque importante sur `Intent-filter`** : déclarer `ACTION_VIEW` pour `application/pdf` (schémas `content` et `file`) ainsi que `ACTION_SEND` / `ACTION_SEND_MULTIPLE` (utile en V1 pour recevoir plusieurs images depuis **Aves** ou **Cale** afin de créer un PDF en un geste).

### 5.2 Cache LRU disque et mémoire à écriture atomique
- **Cache mémoire** (`LruCache` borné à ~12–15 % de la RAM classe d’application, plafonné autour de 64–96 Mo sur le Xiaomi 15T Pro) pour les tuiles haute définition du viewport courant.
- **Cache disque** (`cacheDir/thumbs/` et `cacheDir/metadata/`) borné strictement (ex. 100 Mo par défaut, purgeable en 1 tap dans les réglages) : chaque vignette WebP est écrite dans `<key>.tmp`, `fsync` puis `renameTo(<key>.webp)` — **aucune vignette corrompue** si l’app est tuée par HyperOS.

### 5.3 Modifications et exports PDF strictement atomiques
Règle absolue (identique à la philosophie de **Cale**) : **ne jamais écraser un PDF source directement en flux ouvert**.
1. Toute opération d’écriture (annotation, fusion, découpe, rotation, compression, mot de passe) écrit d’abord dans un fichier temporaire privé `work/<uuid>.pdf.tmp`.
2. **Vérification post-écriture obligatoire** : réouverture rapide du `.tmp` avec PDFium pour confirmer que le fichier est valide et contient le nombre de pages attendu.
3. Remplacement atomique ou copie vérifiée vers le `DocumentFile` / `ParcelFileDescriptor` cible (avec gestion explicite des conflits de nom, espace disque libre vérifié en amont, et bouton *Annuler* propre qui supprime le `.tmp` sans laisser de déchet).
4. En cas de sauvegarde sur l’original via SAF : conservation d’une sauvegarde de secours temporaire jusqu’à confirmation de la fermeture propre du flux cible.

### 5.4 Robustesse face aux PDF malformés et bombes mémoire
Un lecteur PDF expose un parseur C++ natif à des fichiers arbitraires (téléchargés sur le web ou reçus par messagerie) :
- **Validation des dimensions de page** : rejeter/plafonner toute page déclarant une MediaBox aberrante (ex. 100 000 × 100 000 pt) avant tout calcul de tuile ou allocation `Bitmap`.
- **Plafonds stricts** : taille maximale d’une tuile (512 × 512 px), plafond de mémoire de rendu simultané, timeout sur le rendu d’une page pathologique (si une page vectorielle de 500 000 chemins met > 5 s, afficher un état d’erreur propre sur cette page sans bloquer le reste du document).
- **Isolation d’erreur par page** : une page corrompue dans un PDF de 300 pages affiche une carte d’erreur explicite (*« Page 42 illisible — flux PDF endommagé »*, conforme `DESIGN.md` § 8 bis) sans empêcher la lecture des 299 autres pages.
- **Zéro exécution JavaScript PDF** : désactiver systématiquement tout support JS embarqué dans les formulaires/actions PDF (surface d’attaque nulle).
- **Zéro permission `INTERNET`** : même en cas de contenu PDF malveillant contenant des URI externes (`GoToR`, `SubmitForm`, `URI`), aucune requête réseau ne peut techniquement partir de l’application.
