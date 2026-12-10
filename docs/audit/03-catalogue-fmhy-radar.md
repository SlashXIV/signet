# 03 — Catalogue `fmhy-radar` & analyse des références closed-source

> **Sources recoupées le 10 décembre 2026** :
> - cache local `fmhy-radar` : `C:\Users\ifrim\dev\fmhy-radar\data\cache\mobile.md` (L. 596–652, 827–862), `file-tools.md` (L. 219–275), `wide\reading.md` (L. 91–122) ;
> - inventaire personnel : `C:\Users\ifrim\dev\fmhy-radar\ai-context\inventaire-decisions.md` + `docs\setup\01-guide-habitudes-setup.md` ;
> - métriques GitHub (étoiles, licence, dernier push) : API GitHub (`https://api.github.com/repos/<owner>/<repo>`) interrogée le 10/12/2026.
>
> Retour au sommaire : [README.md](./README.md) · Précédent : [02-benchmark-github-top-repos.md](./02-benchmark-github-top-repos.md) · Suite : [04-matrice-features-et-roadmap-maison.md](./04-matrice-features-et-roadmap-maison.md)

---

## 1. Recensement exhaustif `fmhy-radar` (Android & multiplateforme)

### 1.1 Entrées étoilées `⭐` (recommandations prioritaires FMHY)

| Outil FMHY | Rubrique & ligne cache FMHY | Licence / Source *(API GitHub 10/12/2026)* | Statut inventaire perso | Ce que la communauté FMHY retient | Enseignement pour notre app maison |
|---|---|---|---|---|---|
| ⭐ **Librera** | `mobile.md` L. 830 (`Android Reading`) | FOSS (GPL-3.0-or-later, [`LICENSE.txt`](https://github.com/foobnix/LibreraReader/blob/master/LICENSE.txt)) · [GitHub](https://github.com/foobnix/LibreraReader) (★ 5 142 · push 2026-12-10) | Baseline | Ultra-paramétrable, recadrage PDF, défilement vertical fluide, zéro compte, fonctionne 100 % hors ligne. | Reprendre les vraies trouvailles ergonomiques (verrou horizontal, auto-crop, mode continu fluide) avec une interface contemporaine lisible. |
| ⭐ **Moon+ Reader** | `mobile.md` L. 831 (`Android Reading`) | Propriétaire freemium · [moondownload.com](https://www.moondownload.com/) | Baseline | Gestes rapides sur les bords (luminosité glissée sur le bord gauche), thèmes poussés, défilement très doux. | Étudier le confort gestuel (glissement luminosité optionnel, reprise exacte) sans ses pubs ni sa lourdeur freemium. |
| ⭐ **ReadEra** | `mobile.md` L. 832 (`Android Reading`) | Propriétaire gratuit sans pub (Pro payant) · [readera.org](https://readera.org/) | Baseline | **Référence de fluidité perçue** sur Android : ouverture instantanée, recadrage auto des marges propre, multi-documents en écran scindé, zéro pub, zéro inscription. | **Étalon UX à égaler puis dépasser** en open source, avec en plus la boîte à outils locale et notre DA maison. |
| ⭐ **KOReader** | `wide\reading.md` L. 96 (`Ebook Readers`) | FOSS (AGPL-3.0) · [GitHub](https://github.com/koreader/koreader) (★ 31 743 · push 2026-12-10) | Non suivi | Roi incontesté de la lecture PDF technique : auto-crop pair/impair, zoom colonne, pile d’historique de sauts, mode reflow. | Reprendre toute son intelligence de navigation dans une ergonomie tactile Android 144 Hz native. |
| ⭐ **Readest** | `wide\reading.md` L. 95 (`Ebook Readers`) | FOSS (AGPL-3.0) · [GitHub](https://github.com/readest/readest) (★ 27 208 · push 2026-12-10) | Non suivi | Vue parallèle de deux documents, surlignages propres, esthétique soignée. | Retenir l’idée de **comparaison côte à côte** (V2) sur une stack native Compose plutôt que WebView. |
| ⭐ **Sumatra PDF** | `wide\reading.md` L. 98 (`Ebook Readers`) | FOSS (GPL-3.0) · [GitHub](https://github.com/sumatrapdfreader/sumatrapdf) (★ 18 176 · push 2026-12-10) | Non suivi | Vitesse de démarrage légendaire, interface totalement effacée devant le document, onglets multiples. | Philosophie d’ouverture **instantanée** : le document s’affiche d’abord, les barres s’effacent d’un tap. |
| ⭐ **Stirling-PDF** | `file-tools.md` L. 256 (`Offline PDF Toolkits`) | MIT (hors `app/proprietary/`, [`LICENSE`](https://github.com/Stirling-Tools/Stirling-PDF/blob/main/LICENSE)) · [GitHub](https://github.com/Stirling-Tools/Stirling-PDF) (★ 98 577 · push 2026-12-10) | Baseline | Catalogue complet d’opérations PDF hors cloud (fusion, découpe, rotation, compression, protection, images ↔ PDF). | Sert de checklist pour sélectionner les **8 à 10 opérations vraiment utiles sur smartphone**. |
| ⭐ **BentoPDF** (+ **ihatepdf**) | `file-tools.md` L. 235–236 (`Online PDF Toolkits`) | FOSS (AGPL-3.0) · [GitHub](https://github.com/alam00000/bentopdf) (★ 16 667 · push 2026-12-09) | Baseline | Zéro envoi serveur, flux d’outils directs sans friction. | Inspirer des écrans d’outils directs (*choisir → aperçu → exporter atomiquement*). |
| ⭐ **PDF24** | `file-tools.md` L. 257 (`Offline PDF Toolkits`) | Propriétaire gratuit · [pdf24.org](https://www.pdf24.org/) | Baseline | Simplicité d’accès à la fusion, compression et réorganisation de pages sur Windows. | Même principe de clarté sur mobile, mais 100 % FOSS et natif Android. |

### 1.2 Entrées non étoilées (`--wide`) & outils connexes pertinents

| Outil FMHY (`--wide`) | Rubrique & ligne cache FMHY | Licence / Source *(API GitHub 10/12/2026)* | Statut inventaire perso | Pertinence pour notre audit |
|---|---|---|---|---|
| **MJ PDF** | `mobile.md` L. 850 (`Android Reading`) | FOSS (GPL-3.0) · [GitHub](https://github.com/mudlej/mj_pdf) (★ 801 · push 2026-12-07) | Non suivi | Lecteur PDF pur de référence sur F-Droid : léger, mode texte, recherche, liens, zéro `INTERNET`. |
| **Sav PDF Viewer Pro** | `mobile.md` L. 849 (`Android Reading`) | FOSS (GPL-3.0) · [GitHub](https://github.com/Sav22999/sav-pdf-viewer-pro) (★ 172 · push 2026-12-06) | Non suivi | Visionneuse PDF minimaliste et privée (PDFium), très légère mais limitée en navigation avancée. |
| **Episteme Reader** | `mobile.md` L. 645 & 844 | FOSS (AGPL-3.0) · [GitHub](https://github.com/Aryan-Raj3112/episteme) (★ 1 585 · push 2026-12-10) | Non suivi | Lecteur Kotlin/Compose récent utilisant `PdfiumAndroidKt` avec multi-onglets PDF et annotations. |
| **PDF Toolkit** (`Pdf_Tools`) | `mobile.md` L. 628 (`Android File Tools`) | FOSS (Apache-2.0) · [GitHub](https://github.com/Karna14314/Pdf_Tools) (★ 738 · push 2026-12-09) | Non suivi | Seule boîte à outils PDF Android purement hors ligne listée dans `Android File Tools` sur FMHY : prouve le vide sur le créneau *lecteur d’excellence + boîte à outils soignée*. |
| **OSS Document Scanner** (+ OpenScan) | `mobile.md` L. 643 (`Android Text Tools`) | FOSS (MIT) · [GitHub](https://github.com/ossappscollective/OSS-DocumentScanner) (★ 2 747 · push 2026-12-10) | Non suivi | Spécialiste du scan caméra avec redressement de perspective : à garder comme app dédiée/déléguée plutôt que d’embarquer un pipeline de vision par ordinateur dans notre lecteur (surcoût APK OpenCV exact non vérifié). |
| **Paperless Mobile** | `mobile.md` L. 646 (`Android Text Tools`) | FOSS (GPL-3.0) · [GitHub](https://github.com/astubenbord/paperless-mobile) (★ 1 523 · push 2026-11-30) | **🔖 Watchlist** *(Paperless-ngx, `inventaire-decisions.md` L. 111)* | Futur classement serveur/NAS de factures OCR : notre app PDF en sera un excellent compagnon local d’ouverture/inspection. |
| **Aftergleam** | `mobile.md` L. 854 (`Android Reading`) | FOSS (GPL-3.0) · [GitHub](https://github.com/jakobkreft/Aftergleam) (★ 62 · push 2026-11-11) | Non suivi | Pensé pour les articles scientifiques (renvois internes, confort de lecture). |
| **Book Story** | `mobile.md` L. 842 (`Android Reading`) | FOSS (GPL-3.0) · [GitHub](https://github.com/Acclorite/book-story) (★ 1 448 · push 2026-11-05) | Non suivi | Liseuse EPUB Compose soignée (orientée livres numériques). |
| **Anx Reader** | `mobile.md` L. 847 & `reading.md` L. 106 | FOSS (MIT) · [GitHub](https://github.com/Anxcye/anx-reader) (★ 9 399 · push 2026-10-17) | Non suivi | Liseuse multiplateforme Flutter orientée livres numériques. |
| **PDF Arranger** | `file-tools.md` L. 261 (`Offline PDF Toolkits`) | FOSS (GPL-3.0) · [GitHub](https://github.com/pdfarranger/pdfarranger) (★ 6 133 · push 2026-12-03) | Non suivi | Modèle UX de manipulation visuelle par grille de pages (pivoter, trier, extraire, fusionner). |
| **PDF4QT** / **Sioyek** | `file-tools.md` L. 258 / `reading.md` L. 99 | MIT ([PDF4QT](https://github.com/JakubMelka/PDF4QT), ★ 1 557, push 2026-12-09) / GPL-3.0 ([Sioyek](https://github.com/ahrm/sioyek), ★ 10 074, push 2026-12-10) | Non suivi | *Sioyek* inspire la navigation ultra-rapide par portails/signets/historique de sauts ; *PDF4QT* inspire la comparaison de documents. |
| **PdfCraft** *(Tendances Rust)* | `fmhy-radar search pdf` | FOSS (Apache-2.0) · [GitHub](https://github.com/storytold/pdfcraft) (★ 22 883 · push 2026-12-10) | **✅ Installé PC** *(`inventaire-decisions.md` L. 57)* | Déjà le lecteur/éditeur PDF principal sur ton PC Windows : garantit la cohérence d’un écosystème 100 % hors ligne PC ↔ Xiaomi via **LocalSend** / **SyncThing**. |
| **Dangerzone** | `file-tools.md` L. 274 (`PDF Conversion Tools`) | FOSS (AGPL-3.0) · [GitHub](https://github.com/freedomofpress/dangerzone) (★ 5 872 · push 2026-12-09) | Non suivi | Rappelle la dangerosité des PDF malveillants : conforte nos garde-fous stricts (zéro JS PDF, zéro `INTERNET`, isolation par page). |

---

## 2. Cohabitation avec le setup existant (`inventaire-decisions.md`)

L’inventaire du **Xiaomi 15T Pro** et du **PC Windows** trace des frontières nettes qui évitent tout doublon :

| Outil déjà installé / suivi | Rôle dans ton setup | Interaction directe avec notre future app PDF |
|---|---|---|
| **Cale** *(app maison)* | Gestionnaire de fichiers 100 % hors ligne | **Point d’entrée principal** : un tap sur un `.pdf` dans Cale ouvre instantanément notre app via `ACTION_VIEW` (`FileProvider` lecture seule) avec reprise de position exacte par empreinte. |
| **Aves** | Galerie photo / RAW Leica 50 MP / EXIF | **Synergie directe** : partage multi-images depuis Aves (`ACTION_SEND_MULTIPLE`) → création d’un PDF propre en 2 taps ; et export de pages PDF en PNG/WebP consultable aussitôt dans Aves (réindexation `MediaStore`). |
| **Image Toolbox** | Retouche, compression photo, nettoyage EXIF | On délègue la retouche photo avancée (filtres, redimensionnement fin) à Image Toolbox avant assemblage si besoin. |
| **LocalSend** | Transfert Wi-Fi local PC ↔ Xiaomi | Bouton *Partager* natif depuis le lecteur ou après export/fusion pour envoyer le PDF directement vers le PC (et inversement ouvrir instantanément un PDF reçu de **PdfCraft** sur le PC). |
| **PdfCraft** *(PC Windows)* | Lecteur/éditeur PDF Rust principal sur PC | **Interopérabilité standard ISO 32000** obligatoire : les annotations, signets, rotations et formulaires enregistrés sur téléphone doivent s’ouvrir proprement dans PdfCraft sur PC (et réciproquement). |
| **Paperless-ngx** *(Watchlist Vague 3)* | Futur archivage/OCR serveur auto-hébergé | Renforce l’idée de ne **pas** transformer notre lecteur mobile en usine OCR lourde : le gros OCR batch sur archives appartient au serveur/PC (`OCRmyPDF` / `Paperless-ngx`). |
| **Brave** | Navigateur principal (avec uBO + HaGeZi) | Délégation propre des liens externes présents dans un PDF après confirmation explicite (zéro `INTERNET` dans notre app). |

---

## 3. Dissection des grandes références closed-source : ce qu’elles réussissent et ce qui les gâche

Comprendre pourquoi **ReadEra**, **Xodo**, **Moon+ Reader**, **Foxit**, **Adobe Acrobat** et **PDFgear** restent cités ou utilisés au quotidien permet de capturer tout leur confort de lecture sans jamais importer leurs défauts.

### 3.1 ReadEra — L’étalon de fluidité et de sobriété
- **Ce qu’il réussit le mieux** :
  - **Ouverture quasi instantanée** sans écran d’accueil intrusif ni popup de compte.
  - **Recadrage automatique des marges** très naturel (supprime les marges blanches d’un A4 en 1 tap pour maximiser la taille du texte sur smartphone).
  - **Navigation sans friction** : barre de défilement bas de page réactive, saut de page rapide, retour arrière après un clic sur un lien interne, ouverture de plusieurs documents en parallèle (*Multi-document*).
  - **Thèmes de lecture propres** (*Jour*, *Sépia*, *Nuit*, *Console*) sans voile gris involontaire.
- **Ce qui le gâche / limites** : closed-source, fonctions avancées verrouillées derrière ReadEra Premium (synchro, polices, citations étendues), aucune boîte à outils PDF (pas de fusion, découpe, rotation, compression ni remplissage de formulaires).

### 3.2 Xodo — La référence historique en annotation et productivité PDF
- **Ce qu’il réussit le mieux** :
  - **Rendu ultra-net** au zoom profond et moteur de tuiles rapide sur les gros plans/cours universitaires.
  - **Annotations standard PDF fidèles** (surlignage fluide sur sélection texte, soulignement, notes collantes, signature manuscrite, remplissage AcroForm) directement enregistrées dans le fichier PDF.
  - **Vue grille de miniatures** permettant de réordonner, pivoter ou supprimer des pages en quelques secondes.
  - **Mode sombre avec préservation configurable** et mode *Reflow* efficace.
- **Ce qui le gâche** : dérive progressive vers un modèle **abonnement agressif**, incitations cloud/compte permanentes, télémétrie, APK lourd (taille exacte Play Store non vérifiée) et fonctionnalités autrefois gratuites passées derrière un paywall.

### 3.3 Moon+ Reader — La maîtrise des micro-gestes de lecture
- **Ce qu’il réussit le mieux** :
  - **Contrôle de luminosité par glissement sur le bord gauche** de l’écran (sans ouvrir le panneau système) — très apprécié la nuit, à proposer en **option désactivable** pour ne jamais gêner le geste Retour système Android.
  - **Défilement continu ultra-doux** et réglage très fin des contrastes / fonds nocturnes OLED.
- **Ce qui le gâche** : publicités dans la version gratuite, interface datée et surchargée de menus, moteur PDF moins spécialisé que ses fonctions EPUB.

### 3.4 Adobe Acrobat Reader & Foxit PDF Editor — Les géants alourdis
- **Ce qu’ils réussissent bien** :
  - **Mode Liquid / Reflow** (Adobe) sur les documents longs en portrait.
  - **Compatibilité maximale** sur les formulaires AcroForm complexes et les signatures visuelles.
  - **Recherche et commentaires** bien intégrés à la page.
- **Ce qui les gâche** :
  - **Poids élevé** (taille APK exacte non vérifiée), démarrage lent, popups d’abonnement/IA incessants, cloud forcé (Adobe Document Cloud), permissions invasives.
  - **Avertissement FMHY spécifique sur Foxit** (`file-tools.md` L. 259, renvoie vers [`foxit-critical.md`](https://github.com/fmhy/edit/blob/main/docs/.vitepress/notes/foxit-critical.md)) : historique de pratiques intrusives / télémétrie / upsell agressif qui disqualifie son usage quotidien dans un setup respectueux de la vie privée.

### 3.5 PDFgear — L’ergonomie moderne « outil rapide »
- **Ce qu’il réussit bien** : interface épurée pour enchaîner lecture + signature rapide + organisation de pages sans se perdre dans des sous-menus.
- **Ce qui le gâche** : closed-source, dépendance à des composants cloud/IA poussés au premier plan, incertitude sur la pérennité du modèle gratuit.

---

## 4. Bilan du passage au crible `fmhy-radar`

Le constat est limpide : sur Android en décembre 2026, il existe un **angle mort majeur** entre :
- des **lecteurs FOSS minimalistes** (*MJ PDF*, *Sav PDF Viewer*, *GrapheneOS*, *Fossify Documents*) fiables et privés mais privés de navigation libre poussée (auto-crop pair/impair, double-tap colonne, pile de retours, thèmes OLED intelligents, multi-onglets) et sans outils de pages ;
- des **liseuses multi-formats** (*KOReader*, *Librera*, *Episteme*) puissantes mais soit austères/datées, soit dispersées sur 10 formats au lieu d’exceller sur le PDF ;
- des **géants propriétaires** (*ReadEra*, *Xodo*, *Adobe*, *Foxit*) qui réussissent certains gestes de confort mais imposent closed-source, paywalls, cloud, publicités ou télémétrie.

Il n’existe **aucune application Android FOSS, 100 % hors ligne (zéro `INTERNET`), en Kotlin/Compose sans Material générique**, qui réunisse :
1. une **excellence absolue du visionnage à 144 Hz / 520 dpi** (zéro assombrissement du lecteur natif, 4 vrais thèmes, zoom/tuiles ultra-nets, auto-crop, double-tap colonne, pile de retours, recherche streaming) ;
2. une **boîte à outils PDF locale ciblée et atomique** (annotations standard, organisation de pages, fusion/découpe, images ↔ PDF, compression, mots de passe).

C’est exactement le périmètre que structure le fichier [04-matrice-features-et-roadmap-maison.md](./04-matrice-features-et-roadmap-maison.md).
