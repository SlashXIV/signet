# 02 — Benchmark GitHub : top dépôts PDF Android & boîtes à outils FOSS

> **Relevé chiffré effectué le 10 décembre 2026** via l’API GitHub (`https://api.github.com/repos/<owner>/<repo>`) : étoiles exactes, date `pushed_at`, langage dominant et licence SPDX (vérifiée directement dans le fichier `LICENSE` / `COPYING` lorsque l’API renvoie `NOASSERTION`). Les moteurs PDF non lus directement dans les fichiers de build sont explicitement marqués « non vérifié ».
>
> Retour au sommaire : [README.md](./README.md) · Précédent : [01-socle-technique-android.md](./01-socle-technique-android.md) · Suite : [03-catalogue-fmhy-radar.md](./03-catalogue-fmhy-radar.md)

---

## 1. Tableau chiffré des dépôts GitHub de référence (10/12/2026)

### 1.1 Lecteurs PDF, liseuses & bibliothèques Android FOSS

| Projet / Dépôt *(source étoiles & push : API GitHub 10/12/2026)* | Étoiles | Licence *(source)* | Langage / UI | Moteur PDF utilisé *(source)* | Dernier push | Rôle dans le benchmark |
|---|---|---|---|---|---|---|
| **[KOReader](https://github.com/koreader/koreader)** | **31 743** | AGPL-3.0 *(API GitHub)* | Lua / C (UI propre) | MuPDF + DjVuLibre *(moteur C interne non vérifié directement ; `K2pdfopt` vérifié dans [`README.md`](https://github.com/koreader/koreader/blob/master/README.md))* | 2026-12-10 | **Maître absolu de la navigation PDF** (auto-crop pair/impair, zoom colonne, pile de retours, reflow, gestes). |
| **[Readest](https://github.com/readest/readest)** | **27 208** | AGPL-3.0 *(API GitHub)* | TypeScript / Tauri | `pdfjs-dist` + `foliate-js` *([`package.json`](https://github.com/readest/readest/blob/main/apps/readest-app/package.json))* | 2026-12-10 | Référence UX multiplateforme (vue scindée, design moderne), mais stack WebView lourde sur Android. |
| **[Anx Reader](https://github.com/Anxcye/anx-reader)** | **9 399** | MIT *(API GitHub)* | Dart / Flutter | `flutter_inappwebview` + `foliate-js` / `pdfjs` *([`pubspec.yaml`](https://github.com/Anxcye/anx-reader/blob/main/pubspec.yaml))* | 2026-10-17 | Liseuse moderne riche en stats/notes, surtout orientée EPUB. |
| **[AndroidPdfViewer](https://github.com/DImuthuUpe/AndroidPdfViewer)** *(ex-`barteksc`)* | **8 474** | Apache-2.0 *(API GitHub)* | Java / Views | Ancien `PdfiumAndroid` *(description dépôt GitHub)* | 2025-11-07 | **Monument historique à ne plus reprendre tel quel** (Views legacy, forks fragmentés, 16 Ko cassé sur `barteksc`). |
| **[Saber](https://github.com/saber-notes/saber)** | **5 148** | GPL-3.0 *(API GitHub)* | Dart / Flutter | `pdfrx` + `pdf` + `printing` *([`pubspec.yaml`](https://github.com/saber-notes/saber/blob/main/pubspec.yaml))* | 2026-12-09 | Référence FOSS d’**annotation manuscrite et d’inversion intelligente** des PDF pour prise de notes. |
| **[LibreraReader](https://github.com/foobnix/LibreraReader)** | **5 142** | GPL-3.0-or-later *([`LICENSE.txt`](https://github.com/foobnix/LibreraReader/blob/master/LICENSE.txt) ; API : `NOASSERTION`)* | Java / C | MuPDF *(non vérifié directement dans les fichiers CMake/Gradle)* | 2026-12-10 | Liseuse Android ultra-complète (défilement fluide, mode musicien, recadrage), mais UI vieillissante et surchargée. |
| **[Episteme](https://github.com/Aryan-Raj3112/episteme)** | **1 585** | AGPL-3.0 *(API GitHub)* | **Kotlin / Compose** (KMP) | **`PdfiumAndroidKt` / PDFium** *([`README.md`](https://github.com/Aryan-Raj3112/episteme/blob/main/README.md))* | 2026-12-10 | **Preuve de concept moderne la plus proche de notre stack** : Compose, multi-onglets PDF, reflow, annotations encre, saveur F-Droid sans Google. |
| **[Paperless Mobile](https://github.com/astubenbord/paperless-mobile)** | **1 523** | GPL-3.0 *(API GitHub)* | Dart / Flutter | Client Paperless-ngx *(moteur rendu local non vérifié)* | 2026-11-30 | Client compagnon du serveur Paperless-ngx (déjà en watchlist perso) : bonne UX de métadonnées/tags, pas un lecteur autonome. |
| **[Book Story](https://github.com/Acclorite/book-story)** | **1 448** | GPL-3.0 *(API GitHub)* | Kotlin / Compose (M3) | Format `.pdf` listé ([`README.md`](https://github.com/Acclorite/book-story/blob/main/README.md)) ; **moteur PDF interne non vérifié** | 2026-11-05 | Belle liseuse Compose, orientée livres numériques (EPUB/FB2/TXT/HTML/MD). |
| **[afreakyelf/Pdf-Viewer](https://github.com/afreakyelf/Pdf-Viewer)** | **1 202** | MIT *(API GitHub)* | Kotlin / Compose + Views | Android `PdfRenderer` *(description dépôt GitHub : ~80 Ko)* | 2026-03-17 | Démontre la légèreté d’un wrapper `PdfRenderer`, mais aussi ses limites sur API 26–34 (pas de texte/recherche/liens natifs). |
| **[GrapheneOS PDF Viewer](https://github.com/GrapheneOS/PdfViewer)** | **1 081** | MIT *(API GitHub)* | Kotlin | **`pdf.js` dans WebView sandboxée** *([`README.md`](https://github.com/GrapheneOS/PdfViewer/blob/main/README.md))* | 2026-12-10 | Référence absolue en **sécurité / zéro permission**, mais rendu WebView moins réactif que PDFium natif et fonctions minimales. |
| **[MJ PDF](https://github.com/mudlej/mj_pdf)** *(miroir GitHub ; source [GitLab](https://gitlab.com/mudlej_android/mj_pdf_reader))* | **801** | GPL-3.0 *(API GitHub & [`LICENSE`](https://github.com/mudlej/mj_pdf/blob/main/LICENSE))* | Kotlin / Views | Fork interne `AndroidPdfViewer` + `PdfiumAndroid` *([`app/build.gradle`](https://gitlab.com/mudlej_android/mj_pdf_reader/-/raw/main/app/build.gradle))* | 2026-12-07 | **Référence pragmatique des utilisateurs Android FOSS** : rapide, zéro pub, mode texte, barre de défilement, recherche, liens, sans permission `INTERNET`. |
| **[Orion Viewer](https://github.com/max-kammerer/orion-viewer)** | **317** | GPL-3.0-or-later *([`LICENSE`](https://github.com/max-kammerer/orion-viewer/blob/master/LICENSE) ; API : `NOASSERTION`)* | Kotlin / C | **MuPDF** + DjVuLibre *([`README.md`](https://github.com/max-kammerer/orion-viewer/blob/master/README.md))* | 2026-12-10 | Pionnier Android du **recadrage manuel/auto** et de la navigation par colonnes/tuiles sur grands PDF académiques. |
| **[Fossify Documents](https://github.com/FossifyOrg/Documents)** | **262** | GPL-3.0 *(API GitHub)* | Kotlin / Compose (M3) | `com.github.naveensingh:android-pdfview` *([`libs.versions.toml`](https://github.com/FossifyOrg/Documents/blob/main/gradle/libs.versions.toml))* | 2026-12-09 | Jeune app Fossify (confidentialité stricte), encore très basique en navigation PDF. |
| **[Bouquet](https://github.com/GRizzi91/bouquet)** | **205** | Apache-2.0 *(API GitHub)* | Kotlin / Compose | Android `PdfRenderer` *(non vérifié dans le Gradle)* | 2026-10-22 | Exemple minimaliste de composant Compose sur `PdfRenderer`. |
| **[MuPDF Android Viewer](https://github.com/ArtifexSoftware/mupdf-android-viewer)** | **202** | AGPL-3.0 *(API GitHub)* | Java / C | **MuPDF** *(dépôt officiel Artifex)* | 2026-09-25 | Vitrine officielle Artifex : moteur très complet, mais interface minimale et build NDK/poids lourds. |
| **[Sav PDF Viewer Pro](https://github.com/Sav22999/sav-pdf-viewer-pro)** | **172** | GPL-3.0 *(API GitHub)* | Kotlin | PDFium (`libpdfium.so` / `libpdfiumandroid.so` dans [`app/build.gradle.kts`](https://github.com/Sav22999/sav-pdf-viewer-pro/blob/main/app/build.gradle.kts)) | 2026-12-06 | Lecteur léger et privé très apprécié sur F-Droid, mais navigation et fonctionnalités nettement plus simples. |
| **[PdfiumAndroidKt](https://github.com/johngray1965/PdfiumAndroidKt)** (`io.legere:pdfiumandroid` **2.0.3**) | **105** | **Apache-2.0** (wrapper) + **BSD-3-Clause** (PDFium) *([`LICENSE`](https://github.com/johngray1965/PdfiumAndroidKt/blob/main/LICENSE) ; API : `NOASSERTION`)* | **Kotlin + C++ JNI** | **PDFium** (`libpdfium.so` 4,52 Mio en `arm64-v8a`, vérifié) | 2026-11-10 | **Bibliothèque cœur recommandée** (dernière stable Maven Central : **`2.0.3`**, 26/07/2026 ; `3.0.x` en alpha). Risque mainteneur unique couvert par l’interface `PdfEngine`. |
| **[Aftergleam](https://github.com/jakobkreft/Aftergleam)** | **62** | GPL-3.0 *(API GitHub)* | Kotlin | Lecture/recherche/copie PDF ([`README.md`](https://github.com/jakobkreft/Aftergleam/blob/main/README.md)) ; **moteur interne non vérifié** | 2026-11-11 | Idées très pertinentes pour les articles académiques (retour après renvoi de bibliographie, figures). |

### 1.2 Boîtes à outils PDF FOSS (inspiration fonctionnelle pour le mobile)

| Projet / Dépôt *(source : API GitHub 10/12/2026)* | Étoiles | Licence *(source)* | Dernier push | Plateforme / Stack | Opérations clés pertinentes à transposer hors ligne sur mobile |
|---|---|---|---|---|---|
| **[Stirling-PDF](https://github.com/Stirling-Tools/Stirling-PDF)** | **98 577** | MIT (hors `app/proprietary/`, [`LICENSE`](https://github.com/Stirling-Tools/Stirling-PDF/blob/main/LICENSE) ; API : `NOASSERTION`) | 2026-12-10 | Web self-hosted (TS/Java) | Référence exhaustive de la boîte à outils : fusion, découpe, rotation, suppression, réorganisation, compression, filigrane, mots de passe, métadonnées, images ↔ PDF. |
| **[PdfCraft](https://github.com/storytold/pdfcraft)** *(✅ installé sur PC)* | **22 883** | Apache-2.0 *(API GitHub)* | 2026-12-10 | Desktop **Rust pur** | Lecteur/éditeur local ultra-rapide déjà adopté sur PC Windows : fixe l’exigence d’instantanéité et d’interopérabilité standard des annotations/éditions. |
| **[BentoPDF](https://github.com/alam00000/bentopdf)** | **16 667** | AGPL-3.0 *(API GitHub)* | 2026-12-09 | Web 100 % client-side | Prouve qu’une boîte à outils complète fonctionne 100 % localement sans serveur, avec une UX centrée sur l’action unique (*1 outil = 1 flux clair*). |
| **[PDF Arranger](https://github.com/pdfarranger/pdfarranger)** | **6 133** | GPL-3.0 *(API GitHub)* | 2026-12-03 | Desktop (Python / `pikepdf>=6`, [`setup.py`](https://github.com/pdfarranger/pdfarranger/blob/main/setup.py)) | **Modèle UX d’organisation de pages** : grille de vignettes où l’on réordonne, pivote, duplique, recadre, extrait ou fusionne visuellement des pages avant d’exporter. |
| **[QPDF](https://github.com/qpdf/qpdf)** (`v12.4.3`) | **5 653** | Apache-2.0 *(API GitHub)* | 2026-12-05 | Bibliothèque C++ | Moteur structurel de `pikepdf`. **Aucune distribution Android officielle** (compilation CMake/NDK + dépendances + JNI maison) : reporté en « à décider au J4 » pour AES-256 / compression / linéarisation. |
| **[PDFsam Basic](https://github.com/torakiki/pdfsam)** | **4 708** | AGPL-3.0 *(API GitHub)* | 2026-11-19 | Desktop Java | Découpe fine par plages (*« 1-3, 7, 12-15 »*), découpe toutes les N pages, fusion par signets ou intercalage pair/impair. |
| **[OSS-DocumentScanner](https://github.com/ossappscollective/OSS-DocumentScanner)** | **2 747** | MIT *(API GitHub)* | 2026-12-10 | Android / iOS (C++ / JS) | Scan caméra → redressement de perspective → filtre N&B/Contraste → export PDF propre. *(Complémentaire / délégable.)* |
| **[PDF4QT](https://github.com/JakubMelka/PDF4QT)** | **1 557** | MIT *(API GitHub)* | 2026-12-09 | Desktop C++ / Qt | **Comparaison visuelle de deux PDF** (diff texte/image) et inspection poussée. |
| **[Images-to-PDF](https://github.com/Swati4star/Images-to-PDF)** | **1 335** | GPL-3.0 *(API GitHub)* | 2026-01-08 | Android Java | Flux mobile historique de conversion d’images (photos/factures) en PDF avec marges, ordre, compression JPEG et mot de passe. |
| **[PDF Toolkit (`Pdf_Tools`)](https://github.com/Karna14314/Pdf_Tools)** | **738** | Apache-2.0 *(API GitHub)* | 2026-12-09 | Android Kotlin/Compose | Boîte à outils 100 % hors ligne utilisant `pdfbox-android:2.0.27.0` + `tesseract4android:4.9.0` en saveur F-Droid ([`app/build.gradle.kts`](https://github.com/Karna14314/Pdf_Tools/blob/main/app/build.gradle.kts)). |

---

## 2. Analyse détaillée des acteurs majeurs : forces, faiblesses et leçons

### 2.1 Les champions de la lecture et de la navigation libre

1. **KOReader (★ 31 743) — La référence absolue en confort de navigation**
   - *Ce qu’il réussit le mieux* : **auto-crop pair/impair** magistral, zoom intelligent sur les colonnes d’articles scientifiques, **pile d’historique de sauts** (retour immédiat après un lien de note ou de sommaire), défilement continu ou paginé, gestion fine du contraste/gamma pour scans pâles, gestes personnalisables.
   - *Points faibles* : interface héritée des liseuses e-ink (menus austères, look non natif Android, courbe d’apprentissage raide), pas d’édition/boîte à outils PDF.
   - *À reprendre* : l’auto-crop pair/impair, la pile de retour après lien interne, le zoom sur colonne et le réglage de contraste sur documents scannés.

2. **MJ PDF (★ 801 sur miroir GitHub, très populaire F-Droid) — L’équilibre simplicité / efficacité**
   - *Ce qu’il réussit le mieux* : ouverture instantanée depuis un gestionnaire de fichiers, **zéro permission `INTERNET`**, mode sombre dédié au PDF, mode Texte (extraction propre), recherche plein texte, barre de défilement rapide, liens cliquables, maintien de l’écran allumé, sélection de texte.
   - *Points faibles* : basé sur l’ancien stack `AndroidPdfViewer` (Android Views, architecture legacy), pas d’*auto-crop* avancé ni de vrais outils d’édition/organisation de pages, design utilitaire classique.
   - *À reprendre* : la rapidité d’ouverture depuis Cale, la légèreté cognitive de la barre de lecture, le mode Texte de secours et la transparence « zéro Internet ».

3. **Episteme (★ 1 585) — La preuve moderne Kotlin / Compose + `PdfiumAndroidKt`**
   - *Ce qu’il réussit le mieux* : valide concrètement en 2026 la viabilité de **`PdfiumAndroidKt` + Jetpack Compose** sur Android avec **multi-onglets PDF**, mode reflow, défilement auto, annotations à l’encre et surlignage, et séparation propre entre une saveur F-Droid 100 % libre et les extras propriétaires.
   - *Points faibles* : dispersé sur 10+ formats (EPUB, MOBI, FB2, DOCX, CBZ, ODT…), licence **AGPL-3.0**, interface Material classique.
   - *À reprendre* : le socle `PdfiumAndroidKt` + Compose et l’ergonomie des onglets multi-documents, mais en restant **100 % concentré sur le PDF** pour exceller sur chaque détail.

4. **LibreraReader (★ 5 142) & Orion Viewer (★ 317)**
   - *Ce qu’ils réussissent le mieux* : recadrage précis des marges, verrouillage horizontal lors du scroll vertical, mode double page paysage, mode musicien / défilement continu mains libres, rendu MuPDF très net.
   - *Points faibles* : interfaces datées, avalanche de réglages cryptiques (plus de 80 cases à cocher dans Librera), maintenance lourde de binaires MuPDF multi-architectures.
   - *À reprendre* : le **verrouillage horizontal**, le recadrage manuel de secours et le mode double page paysage — exposés dans une feuille de réglages lisible et sobre (`DESIGN.md`).

5. **GrapheneOS PDF Viewer (★ 1 081)**
   - *Ce qu’il réussit le mieux* : modèle de sécurité exemplaire (zéro permission réseau, isolation stricte face aux PDF malveillants, zéro stockage superflu).
   - *Points faibles* : `pdf.js` dans une WebView est nettement moins fluide à 144 Hz sur les gros PDF graphiques, consommation mémoire élevée au zoom fort, fonctionnalités très spartiates (pas d’auto-crop, pas de thèmes avancés, pas d’annotations).
   - *À reprendre* : la posture de sécurité (zéro JS PDF, zéro `INTERNET`, confirmation avant lien externe, isolation des pages malformées).

6. **Saber (★ 5 148)**
   - *Ce qu’il réussit le mieux* : **inversion intelligente du mode sombre** qui préserve la lisibilité des couleurs et des figures, fluidité du tracé manuscrit (signature/schéma) sur PDF.
   - *Points faibles* : Flutter (hors stack Kotlin/Compose), centré prise de notes manuscrites tablette/stylet plutôt que lecture quotidienne sur smartphone.
   - *À reprendre* : l’algorithme d’inversion intelligente respectueuse des teintes et le rendu propre d’une signature manuscrite vectorielle.

### 2.2 Les boîtes à outils PDF FOSS : leçons d’ergonomie mobile

7. **PDF Arranger (★ 6 133) & PDFsam (★ 4 708)**
   - *Leçon clé* : sur mobile comme sur PC, **90 % des besoins d’édition PDF** ne consistent pas à réécrire un paragraphe dans un PDF (opération fragile qui casse les polices), mais à **manipuler des pages** : supprimer une page blanche, pivoter un scan à l’envers, extraire 2 pages d’un contrat de 60 pages, fusionner 3 justificatifs, ou réordonner par glisser-déposer dans une grille de miniatures.

8. **Karna14314/Pdf_Tools (★ 738) — Retour d’expérience précieux sur Android**
   - *Leçon technique directe* : son [`app/build.gradle.kts`](https://github.com/Karna14314/Pdf_Tools/blob/main/app/build.gradle.kts) illustre trois réalités de terrain sur Android :
     1. embarquer **Tesseract OCR** (`tesseract4android:4.9.0`) alourdit l’APK (modèles linguistiques non négligeables ; surcoût exact non mesuré ici) ;
     2. **`PdfBox-Android`** (`2.0.27.0`) tire BouncyCastle avec des tables cryptographiques post-quantiques qu’il faut exclure au packaging (gain exact non vérifié) ;
     3. le dépôt Maven externe de **MuPDF** reste commenté dans leur Gradle (`NOTE: MuPDF requires custom repository setup`).

---

## 3. Synthèse des anti-patterns à bannir de notre app

| Anti-pattern observé | Exemples | Notre règle de conception |
|---|---|---|
| **Dépendre de `barteksc/AndroidPdfViewer` ou `PdfiumAndroid` 1.x** | Nombreux lecteurs Play Store / anciens dépôts | Utiliser uniquement un moteur natif maintenu **aligné 16 Ko** (`io.legere:pdfiumandroid:2.0.3` derrière l’interface `PdfEngine`). |
| **Rendu via WebView + `pdf.js`** | GrapheneOS Viewer, apps hybrides | Rendu natif C++ par tuiles sur `Canvas` Compose pour tenir **144 Hz** sans saccade ni surconsommation RAM. |
| **Voile sombre / inversion naïve des couleurs (`-1` RGB)** | Lecteur PDF natif Xiaomi, inversions brutes | Rendu `#FFFFFF` fidèle en *Original pur*, hygiène `forceDarkAllowed = false` et **4 vrais thèmes de page** maîtrisés. |
| **Labyrinthe de réglages cachés** | LibreraReader, KOReader | Exposer les 6 réglages quotidiens en accès direct (thème, défilement, auto-crop, verrou horizontal, luminosité, rotation) et ranger les options fines proprement. |
| **Fourre-tout multi-formats (EPUB/DOCX/CBZ/Audiobooks)** | Librera, Episteme, Moon+ | **Spécialisation 100 % PDF** : chaque geste, chaque tuile, chaque outil est optimisé pour le format PDF et rien d’autre. |
| **Écrasement direct du PDF source** | Éditeurs basiques | **Écriture atomique systématique** (`.tmp` → validation → remplacement ou *Enregistrer une copie* via SAF). |
| **APK obèse multi-ABI + OCR embarqué non demandé** | Outils tout-en-un non optimisés | Split `arm64-v8a` (poids final à mesurer au build Release J1, socle `libpdfium.so` = 4,52 Mio non compressé), OCR hors ligne jamais imposé dans l’APK de base. |
