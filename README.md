# Signet

Lecteur et atelier PDF pour Android, 100 % hors ligne : aucune permission Internet, aucun service Google.

## Lire
- Défilement continu fluide, zoom net par tuiles, double page en paysage, mode Texte (police jusqu’à 200 %).
- Sommaire, signets, miniatures, saut de page avec « Retour p. X », liens internes et externes (après confirmation).
- Recherche insensible aux accents, sélection et copie de texte.
- Thèmes de page : Original pur (`#FFFFFF` intact), Sombre malin qui préserve les photos, contraste pour les scans.
- Onglets persistants : chaque document rouvre à sa position.
- PDF protégés par mot de passe : le mot de passe n’est jamais stocké.

## Modifier (le PDF d’origine n’est jamais touché)
- Extraire, supprimer, découper par plages.
- **Organiser** : nouvel ordre, suppression et rotation des pages.
- **Fusionner** plusieurs PDF.
- **Signer** : signature tracée au doigt, apposée dans la page.
- Images → PDF, export de pages en PNG ou WebP.
- Toute écriture est atomique et annulable ; les résultats sont dans « Mes exports ».

## Construire
```sh
export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"
./gradlew testDebugUnitTest :core:domain:test checkHardcodedUiText lintDebug assembleDebug
```
Le module `:core:pdf-edit` compile une petite bibliothèque native (NDK 28.2, CMake 3.31) qui
appelle les fonctions d’édition déjà présentes dans PDFium.

## Licences
Code de Signet : voir le dépôt. PDFium (BSD-3-Clause) et PdfiumAndroidKt (Apache-2.0) via
`io.legere:pdfiumandroid:2.0.3`. Polices Source Serif 4, Source Sans 3, Source Code Pro (OFL).
