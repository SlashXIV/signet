# Proposition de décision — Fork local du wrapper PDFium (`PdfiumAndroidKt 2.0.3`)

> **Objet** : préparer la décision de l’auteur pour activer la seconde moitié du jalon J4 (fusion, réordonnancement, rotation, annotations ISO 32000, signature manuscrite) ainsi que la préservation exacte des photos en niveaux de gris en mode Sombre malin / Noir OLED.  
> **État actuel (`v0.4.0`)** : **aucun fork créé**. L’application reste sur l’artefact Maven Central `io.legere:pdfiumandroid:2.0.3` et livre la partie J4 réalisable sans fork (extraction, suppression, découpe par plages, Images → PDF, export PNG/WebP).

---

## 1. Constat binaire vérifié sur `libpdfium.so` (`pdfiumandroid-core:2.0.3`)

L’inspection de la table dynamique des symboles (`llvm-readelf --dyn-syms -W libpdfium.so`, NDK `28.2.13676358`) sur l’artefact Maven `pdfiumandroid-core-2.0.3.aar` (`arm64-v8a/libpdfium.so`, `4 738 808` octets) prouve que **100 % des fonctions C nécessaires sont déjà compilées et exportées dans `libpdfium.so`** :

| Famille de fonctionnalités débloquées | Fonctions C PDFium vérifiées `PRESENT` dans `libpdfium.so` | En-tête PDFium |
|---|---|---|
| **Fusion & réordonnancement sans perte** | `FPDF_CreateNewDocument`, `FPDF_ImportPages`, `FPDF_ImportPagesByIndex`, `FPDF_SaveAsCopy` *(déjà exposé)* | `fpdf_edit.h`, `fpdf_ppo.h`, `fpdf_save.h` |
| **Création et rotation de pages** | `FPDFPage_New`, `FPDFPage_Delete` *(déjà exposé)*, `FPDFPage_SetRotation`, `FPDFPage_GetRotation` *(déjà exposé)*, `FPDFPage_GenerateContent` | `fpdf_edit.h` |
| **Annotations ISO 32000 & signature manuscrite** | `FPDFPage_CreateAnnot`, `FPDFPage_RemoveAnnot`, `FPDFPage_GetAnnotCount`, `FPDFPage_GetAnnot`, `FPDFPage_CloseAnnot`, `FPDFAnnot_SetColor`, `FPDFAnnot_SetRect`, `FPDFAnnot_AppendAttachmentPoints` *(surlignage / soulignement)*, `FPDFAnnot_AddInkStroke` *(signature & dessin libre)*, `FPDFAnnot_SetStringValue` *(notes)*, `FPDFAnnot_SetAP` | `fpdf_annot.h` |
| **Préservation exacte des photos (y compris noir & blanc)** | `FPDFPage_CountObjects`, `FPDFPage_GetObject`, `FPDFPageObj_GetType` (`FPDF_PAGEOBJ_IMAGE = 3`), `FPDFPageObj_GetBounds` | `fpdf_edit.h` |

**Conséquence majeure** : il n’est **pas nécessaire de recompiler PDFium depuis les sources Chromium** (GN/Ninja). Le fork local réutilise directement les binaires `libpdfium.so` précompilés (ou les binaires officiels `bblanchon/pdfium-binaries` BSD-3-Clause) et ne recompile que la fine couche JNI `libpdfiumandroid.so`.

---

## 2. Appels JNI exacts à ajouter dans le wrapper

Seules **17 méthodes natives** supplémentaires sont à exposer dans `pdfiumandroid.cpp` (environ `280–360` lignes de C++ défensif, toutes sous le même verrou `FPDF` existant) :

1. **Documents & pages (`NativeDocument`)** :
   - `nativeCreateNewDocument(): Long` → `FPDF_CreateNewDocument()`
   - `nativeImportPagesByIndex(destDocPtr: Long, srcDocPtr: Long, pageIndices: IntArray, insertIndex: Int): Boolean` → `FPDF_ImportPagesByIndex(...)` *(couvre à la fois la fusion de N PDF et le réordonnancement complet sans perte de vecteurs, de polices ni de liens)*
   - `nativeNewPage(docPtr: Long, pageIndex: Int, widthPt: Double, heightPt: Double): Long` → `FPDFPage_New(...)`
2. **Rotation & contenu (`NativePage`)** :
   - `nativeSetPageRotation(pagePtr: Long, rotationQuarterTurns: Int)` → `FPDFPage_SetRotation(page, rotation)` (`0..3` = `0°/90°/180°/270°`)
   - `nativeGenerateContent(pagePtr: Long): Boolean` → `FPDFPage_GenerateContent(page)`
3. **Annotations standard PDF (`NativeAnnot`)** :
   - `nativeCreateAnnot(pagePtr: Long, subtype: Int): Long` → `FPDFPage_CreateAnnot` (`FPDF_ANNOT_HIGHLIGHT`, `UNDERLINE`, `STRIKEOUT`, `TEXT`, `INK`, `FREETEXT`)
   - `nativeRemoveAnnot(pagePtr: Long, index: Int): Boolean` → `FPDFPage_RemoveAnnot`
   - `nativeGetAnnotCount(pagePtr: Long): Int` / `nativeGetAnnot(pagePtr: Long, index: Int): Long` / `nativeCloseAnnot(annotPtr: Long)`
   - `nativeAnnotSetRect(annotPtr: Long, left: Float, bottom: Float, right: Float, top: Float): Boolean`
   - `nativeAnnotSetColor(annotPtr: Long, type: Int, r: Int, g: Int, b: Int, a: Int): Boolean`
   - `nativeAnnotAppendAttachmentPoints(annotPtr: Long, quadPoints: FloatArray): Boolean`
   - `nativeAnnotAddInkStroke(annotPtr: Long, pointsXY: FloatArray): Int`
   - `nativeAnnotSetStringValue(annotPtr: Long, key: String, valueUtf16Le: ByteArray): Boolean`
4. **Inspection des objets image (`NativePage`)** :
   - `nativeGetImageObjectBounds(pagePtr: Long): FloatArray` → boucle native C++ sur `FPDFPage_CountObjects` / `FPDFPage_GetObject` / `FPDFPageObj_GetType == FPDF_PAGEOBJ_IMAGE` / `FPDFPageObj_GetBounds`, retournant directement les rectangles normalisés `[l, t, r, b, …]` en un seul passage JNI (0 allocation par objet côté Kotlin).

---

## 3. Construction (NDK / CMake), réutilisation de `libpdfium.so` et alignement 16 Ko

### Architecture de build proposée
- **Module local** : `:third-party:pdfium-android` (ou fork git suivi en sous-module / dossier local dédié) remplaçant la dépendance Maven `io.legere:pdfiumandroid:2.0.3`.
- **Réutilisation de `libpdfium.so`** :
  - Les 4 binaires `libpdfium.so` (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`) et les en-têtes `include/*.h` proviennent de la release `2.0.3` (ou d’une release taguée et vérifiée par SHA-256 de [`bblanchon/pdfium-binaries`](https://github.com/bblanchon/pdfium-binaries)).
  - `CMakeLists.txt` importe `libpdfium.so` en `SHARED IMPORTED` et compile uniquement `libpdfiumandroid.so` (NDK déjà présent sur le poste : `28.2.13676358`, temps de build C++ < 5 s).
- **Alignement 16 Ko (Android 15–17)** :
  - `libpdfium.so` (`2.0.3`) est déjà vérifié à `p_align = 0x4000` (`16 384` o) sur `arm64-v8a` et `x86_64`.
  - Pour `libpdfiumandroid.so`, imposer explicitement dans `CMakeLists.txt` :
    ```cmake
    target_link_options(pdfiumandroid PRIVATE "-Wl,-z,max-page-size=16384")
    ```
  - Vérification systématique par `llvm-readelf -l` dans la chaîne de contrôle (identique à J1–J4).

---

## 4. Licence réelle du wrapper (vérification du `NOASSERTION` GitHub)

GitHub affiche `NOASSERTION` sur [`johngray1965/PdfiumAndroidKt`](https://github.com/johngray1965/PdfiumAndroidKt) uniquement parce que son fichier [`LICENSE`](https://github.com/johngray1965/PdfiumAndroidKt/blob/2.0.3/LICENSE) concatène deux textes de licences dans un seul fichier (non reconnu automatiquement par le détecteur `Licensee`) :

1. **Lignes 1–16** : **Apache License 2.0** (wrapper Kotlin/JNI `PdfiumAndroidKt`, dérivé du wrapper historique Android) ;
2. **Lignes 18–43** : **BSD-3-Clause** (bibliothèque C++ `PDFium`, Google / Chromium).

**Verdict juridique & F-Droid** :
- **100 % compatible** avec un fork local, une distribution libre sur GitHub et F-Droid (aucune contamination copyleft, obligation limitée à la conservation des mentions de copyright Apache-2.0 et BSD-3-Clause dans un fichier `NOTICE` / `LICENSE` du module).
- **Point F-Droid à anticiper** : si une publication officielle sur le dépôt principal F-Droid est souhaitée plus tard, F-Droid exige de compiler `libpdfium.so` depuis les sources (ou d’utiliser un dépôt IzzyOnDroid / GitHub Releases pour les binaires précompilés). Pour l’usage personnel et GitHub Releases, la réutilisation des `.so` vérifiés par SHA-256 est immédiate et reproductible.

---

## 5. Impact poids APK et maintenance

| Critère | État actuel (`pdfiumandroid:2.0.3` Maven) | Avec fork local `:third-party:pdfium-android` |
|---|---|---|
| **`libpdfium.so` (`arm64-v8a`)** | `4 738 808` o | **Inchangé (`+0` o)** |
| **`libpdfiumandroid.so` (`arm64-v8a`)** | `441 096` o | **~`470–485` Ko (`+25 à +45` Ko)** |
| **Dépendance transitive Guava** | `com.google.guava:guava:33.6.0-android` (105 classes `cache.*` conservées par ProGuard) | **Supprimable** (remplacement par `android.util.LruCache` → **gain net sur `classes.dex`**) |
| **Bilan poids APK net** | `19,87 Mio` universel (`~7,4 Mio` `arm64-v8a`) | **Quasi identique voire légèrement inférieur** |
| **Risque mainteneur unique (`johngray1965`)** | Dépendance directe à un dépôt ~105 étoiles | **Maîtrisé** : mise à jour de `libpdfium.so` découplée du code Kotlin/JNI, protégée par nos tests instrumentés d’intégrité |
| **Charge de maintenance** | Nulle | Faible (~300 lignes de C++ stables ; API C publique PDFium très stable dans le temps ; 1 mise à jour `libpdfium.so` par an si besoin de correctifs CVE) |

---

## 6. Ce que le fork débloque au-delà du J4

1. **J4 complet (boîte à outils locale atomique)** :
   - **Fusion de plusieurs PDF** (`FPDF_CreateNewDocument` + `FPDF_ImportPagesByIndex`) sans perte de qualité vectorielle ;
   - **Organisation visuelle des pages** (réordonnancement par glisser-déposer et **rotation 90°/180°/270°** via `FPDFPage_SetRotation`) ;
   - **Annotations standard ISO 32000** (surlignage, soulignement, barré, note textuelle) et **signature manuscrite / dessin libre** (`FPDFAnnot_AddInkStroke`) lisibles dans tout lecteur PDF externe.
2. **Qualité de lecture J3 renforcée** :
   - **Préservation exacte des photos en Sombre malin / Noir OLED**, y compris les **photographies en niveaux de gris pur et schémas bitmap monochromes**, grâce aux boîtes exactes retournées par `FPDFPageObj_GetType == FPDF_PAGEOBJ_IMAGE` + `FPDFPageObj_GetBounds` (remplaçant l’heuristique colorimétrique `PhotoRegionDetector` sur les pages qui contiennent des objets image).
3. **Hors périmètre du fork (décision distincte si besoin réel)** :
   - Chiffrement **AES-256**, recompression de flux d’objets et linéarisation web restent hors PDFium (exigeraient QPDF en NDK, à n’envisager que si le besoin terrain apparaît).

---

## 7. Recommandation pour décision de l’auteur

- **Option recommandée — Valider le fork local du wrapper JNI** (réutilisation de `libpdfium.so` 16 Ko, +~35 Ko de colle JNI, retrait de Guava, tests d’intégrité aller-retour) pour livrer la suite du J4 (fusion, réordonnancement, rotation, annotations, signature, photos N&B).
- **Alternative sans fork** — Rester sur `io.legere:pdfiumandroid:2.0.3` et s’en tenir au périmètre livré dans `v0.4.0` (extraction, suppression, découpe, Images → PDF, export PNG/WebP), en passant directement au J5 (finition et recette terrain).
