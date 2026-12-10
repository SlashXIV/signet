# J0 — Étape B1 : Propositions de noms et de métaphores

> **Date** : 10 décembre 2026  
> **Références respectées** : `C:\Users\ifrim\dev\atelier\DESIGN.md` (§ 1, 3, 3 bis, 4, 7, 8, 8 bis), `FAMILLE.md` (aucune métaphore, police ni couleur dominante déjà prise) et exclusions de **Cale** (*La cale et le manifeste*, `Archivo` / `Schibsted Grotesk` / `Azeret Mono`, `#A6DC50` / `#5AC2EE`, dossier entrouvert).  
> **Contrainte centrale de l’app** : en mode *Original pur*, la page PDF reste **`#FFFFFF` absolu** et n’est jamais teintée ; la direction artistique vit **autour** (plan de travail, barres, feuilles, miniatures, recherche).

---

## 1. Trois propositions de noms

Les trois pistes ci-dessous comptent 1 à 2 syllabes, se prononcent naturellement en français et s’inscrivent dans la lignée matérielle de la famille (*Dromos*, *Topo*, *Brut*, *Kalos*, *Popote*, *Hora*, *Cale*).  
*(Pistes écartées dès la recherche de collisions : **Verso** — lecteur PDF/CBZ Android existant + `tjek/verso-android` ; **Lutrin** — `myxomatom/LutrinPDF`, lecteur PDF Kotlin/Compose Android ; **Marge** — confusion phonétique/graphique avec « merge PDF » ; **Rame** — jeu de mots fâcheux avec « ramer » pour une app 144 Hz.)*

| Nom | Syllabes / sens métier | Cohérence famille | Contre-test du nom (`DESIGN.md` § 3 bis) | Recherche de collision sourcée (10/12/2026) |
|---|---|---|---|---|
| **Liasse** | **1 syllabe** (`/ljas/`) — ensemble ordonné de feuillets prêts à lire, feuilleter, annoter, réordonner ou fusionner. | Frère direct de **Cale**, **Brut** et **Socle** (nom concret d’une syllabe). | Remplacer le nom par un lecteur générique casserait le lien direct avec la pile de feuilles manipulables (recadrage, miniatures, fusion/découpe au J4). Ne se confond ni avec un explorateur générique (*Cale*) ni avec une liseuse de romans. | **F-Droid** ([`search.f-droid.org/?q=Liasse`](https://search.f-droid.org/?q=Liasse)) : **0 résultat**. **GitHub** (`Liasse pdf`, `Liasse android`) : **0 résultat** ; `Liasse in:name` : 3 micro-dépôts ≤ ★ 1 hors Android/PDF (`wallforfry/liasse` ★ 1, outil MCP). **Web** : aucune app PDF Android connue. |
| **Plioir** | **2 syllabes** (`/pli.waʁ/`) — outil de relieur (os ou buis) qui ouvre à plat, lisse, plie et marque les feuillets sans abîmer le papier. | Même registre d’objet artisanal quotidien que **Popote**, **Topo** et **Cale**. | Évoque immédiatement le geste physique précis sur la feuille (ouvrir sans gêne, marquer un signet, réordonner/extraire). Impossible à confondre avec un utilitaire système ou une app cloud. | **F-Droid** ([`search.f-droid.org/?q=Plioir`](https://search.f-droid.org/?q=Plioir)) : **0 résultat**. **GitHub** (`Plioir in:name`, `Plioir pdf`, `Plioir android`) : **0 résultat absolu**. **Web** : aucune app PDF Android connue. |
| **Vélin** | **2 syllabes** (`/ve.lɛ̃/`) — papier fin, très lisse et blanc pur sans vergures, sur lequel l’encre reste parfaitement nette. | Doux, typographique, 2 syllabes comme **Dromos**, **Topo**, **Kalos**, **Hora**. | Répond frontalement à l’irritant n° 1 (retrouver un blanc net `#FFFFFF` sans voile gris). Légèrement plus proche du monde « papier » de *Topo* sur le plan lexical, bien que la DA visuelle s’en distingue totalement. | **F-Droid** ([`search.f-droid.org/?q=Velin`](https://search.f-droid.org/?q=Velin)) : **0 résultat**. **GitHub** (`Velin pdf`, `Velin android`) : **0 résultat** ; `Velin in:name` : `moeru-ai/velin` ★ 79 (templating prompts Vue/React, hors mobile/PDF). **Web** : aucune app PDF Android connue. |

---

## 2. Trois métaphores neuves

Toutes les polices ci-dessous sont **100 % inédites dans la famille**, en **licence OFL** vérifiée dans `google/fonts/ofl/<police>/OFL.txt` avec sous-ensembles `latin` et `latin-ext` vérifiés dans `METADATA.pb` (couvrant les accents français, `’` et `« »` ; la présence exacte du glyphe `U+202F` dans la table `cmap` binaire des TTF sera vérifiée au téléchargement avant l’étape B2).

Tous les contrastes WCAG 2.x et les distances daltonisme (simulation **Machado 2009**, sévérité 1, ΔE OKLab × 100) ont été **calculés par script Python** (`check_palettes.py`) et respectent `DESIGN.md` § 4 : texte ≥ **7:1**, texte secondaire et accents ≥ **4,5:1**, bordures/éléments graphiques ≥ **3:1**, texte sur accent ≥ **7:1**, et ΔE OKLab protan/deutan ≥ **8** entre les couleurs qui codent une donnée.

---

### Métaphore 1 — La table lumineuse *(le contrôle de bon à tirer)*

- **Caractère** : *tendu, optique, chirurgical*.
- **L’idée en une phrase** : La page PDF `#FFFFFF` repose comme un feuillet sur une table lumineuse de contrôle d’imprimerie, entourée d’un plan de travail calme où de fins repères de coupe et une réglette de contrôle guident la lecture sans jamais mordre sur le document.
- **Comment elle se lit dans le lecteur** :
  - *Plan de travail* : verre dépoli froid (`#ECEFF4`) en clair ou chambre noire ardoise (`#0F1118`) en sombre — la page `#FFFFFF` s’y détache net, bordée d’un filet fin (et de 4 repères d’angle discrets lorsque l’*auto-crop* est actif).
  - *Barres* : flottantes fines façon réglette optique (folio tabulaire `142 / 380`, bascule des 4 thèmes en 1 tap, puce « Retour p. 14 » ancrée en bas).
  - *Miniatures* : planche-contact d’imposition à ratios exacts, bordure complète d’accent iris sur la page courante (aucune carte imbriquée).
  - *Recherche* : ruban d’extraits ancré au bas du plan de travail, surlignage vectoriel ocre/ambre distinct des accents de contrôle.
- **Trio de polices OFL (toutes variables, `google/fonts/ofl/`)** :
  - *Affiche* : **`Sora`** (`Sora[wght].ttf`, OFL)
  - *Texte* : **`DM Sans`** (`DMSans[opsz,wght].ttf`, OFL)
  - *Chiffres tabulaires & folios* : **`Red Hat Mono`** (`RedHatMono[wght].ttf`, OFL)
- **Palette de départ (territoire neuf : Iris profond + Vert optique)** :

| Jeton | Clair (« Verre dépoli ») | Contraste vs Fond / Surface | Sombre (« Chambre noire ») | Contraste vs Fond / Surface |
|---|---|---|---|---|
| Fond plan de travail (`bg`) | `#ECEFF4` | — | `#0F1118` | — |
| Surface barres/feuilles (`surf`) | `#F7F8FB` | — | `#181C26` | — |
| Page PDF (*Original pur*) | `#FFFFFF` *(fixe)* | — | `#FFFFFF` *(fixe)* | — |
| Texte principal (`text`) | `#121520` | **15,79:1** / **17,14:1** | `#EEF0F6` | **16,55:1** / **14,95:1** |
| Texte secondaire (`text2`) | `#464C5E` | **7,42:1** / **8,05:1** | `#A8B0C4` | **8,68:1** / **7,84:1** |
| Accent action (`accent` — Iris) | `#4F36B8` | **7,14:1** / **7,75:1** (`onAccent` `#FFFFFF` : **8,23:1**) | `#B3A1FF` | **8,49:1** / **7,67:1** (`onAccent` `#110E24` : **8,51:1**) |
| Accent état / recadrage (`accent2`) | `#0F645B` | **6,08:1** / **6,60:1** | `#5ED1C3` | **10,22:1** / **9,23:1** |
| Sémantique recherche (`search`) | `#994200` | **5,81:1** / **6,31:1** | `#F2B157` | **10,06:1** / **9,09:1** |
| Filet / bordure (`border`) | `#727B90` | **3,68:1** / **3,99:1** | `#68728A` | **3,92:1** / **3,54:1** |

*Daltonisme calculé (Machado 2009, sévérité 1, ΔE OKLab × 100 — seuil ≥ 8)* :
- Clair : `accent/accent2` protan **18,5** / deutan **17,1** ; `accent/search` **26,8** / **28,6** ; `accent2/search` **9,9** / **12,3**.
- Sombre : `accent/accent2` protan **14,7** / deutan **11,3** ; `accent/search` **24,6** / **25,8** ; `accent2/search` **13,3** / **14,7**.

- **2 moments possibles** :
  1. *Cadrage d’auto-crop* : quatre repères d’angle (équerres fines) glissent (`Enter`, 500 ms) pour épouser la zone utile de la page, puis s’estompent pour laisser la lecture libre.
  2. *Rappel de saut interne* : après un clic sur un lien interne ou un résultat de recherche, la puce « Retour p. 14 » se déplie depuis le bas (`Transition`) et un fin filet iris souligne brièvement la destination.
- **Idée d’objet pour l’icône (canevas 108, cercle sûr 66, sans lettre)** : un **feuillet blanc `#FFFFFF` cadré par deux équerres optiques fines** (ou une **loupe compte-fils posée en biais sur un feuillet lumineux**), sur fond ardoise nocturne `#121520`, souligné par le **petit filet horizontal iris `#B3A1FF`**.

---

### Métaphore 2 — L’atelier de reliure *(le cahier cousu)*

- **Caractère** : *éditorial, artisanal, posé*.
- **L’idée en une phrase** : Chaque PDF se lit comme un cahier relié posé sur un établi calme — un ruban marque-page signale les repères, les feuillets restent blancs et nets, et la vue grille sert de table de montage pour pivoter ou assembler des pages au J4.
- **Comment elle se lit dans le lecteur** :
  - *Plan de travail* : pierre de lin neutre (`#EFEFE9`) en clair ou feutre sapin-noir profond (`#101512`) en sombre, laissant la feuille `#FFFFFF` respirer sans reflet ni teinte.
  - *Barres* : sobriété éditoriale, titre en empattement vif, ruban de signet discret en tête de page pour marquer/retrouver une page d’un tap.
  - *Miniatures* : cahiers posés côte à côte sur l’établi avec encoche de signet visible sur les pages marquées.
  - *Recherche* : fiches d’extraits généreusement interlignées où le terme trouvé ressort en ocre vif.
- **Trio de polices OFL (toutes variables, `google/fonts/ofl/`)** :
  - *Affiche* : **`Newsreader`** (`Newsreader[opsz,wght].ttf`, OFL)
  - *Texte* : **`Source Sans 3`** (`SourceSans3[wght].ttf`, OFL)
  - *Chiffres tabulaires & folios* : **`Spline Sans Mono`** (`SplineSansMono[wght].ttf`, OFL)
- **Palette de départ (territoire : Vert sapin de reliure + Ruban prune)** :

| Jeton | Clair (« Établi de lin ») | Contraste vs Fond / Surface | Sombre (« Reliure de nuit ») | Contraste vs Fond / Surface |
|---|---|---|---|---|
| Fond plan de travail (`bg`) | `#EFEFE9` | — | `#101512` | — |
| Surface barres/feuilles (`surf`) | `#F8F8F4` | — | `#19211C` | — |
| Page PDF (*Original pur*) | `#FFFFFF` *(fixe)* | — | `#FFFFFF` *(fixe)* | — |
| Texte principal (`text`) | `#161B17` | **15,12:1** / **16,39:1** | `#EDF1EE` | **16,18:1** / **14,44:1** |
| Texte secondaire (`text2`) | `#465048` | **7,27:1** / **7,89:1** | `#A6B5AA` | **8,62:1** / **7,69:1** |
| Accent action (`accent` — Sapin) | `#0E5D50` | **6,74:1** / **7,30:1** (`onAccent` `#FFFFFF` : **7,78:1**) | `#62CFA8` | **9,67:1** / **8,63:1** (`onAccent` `#0A1F18` : **9,01:1**) |
| Accent signet (`accent2` — Prune) | `#743496` | **6,80:1** / **7,38:1** | `#D09CF2` | **8,54:1** / **7,62:1** |
| Sémantique recherche (`search`) | `#965400` | **5,10:1** / **5,53:1** | `#F2AF5C` | **9,72:1** / **8,67:1** |
| Filet / bordure (`border`) | `#758077` | **3,56:1** / **3,86:1** | `#65786B` | **3,91:1** / **3,49:1** |

*Daltonisme calculé (Machado 2009, sévérité 1, ΔE OKLab × 100 — seuil ≥ 8)* :
- Clair : `accent/accent2` protan **15,2** / deutan **11,4** ; `accent/search` **8,7** / **14,6** ; `accent2/search` **23,4** / **23,3**.
- Sombre : `accent/accent2` protan **16,2** / deutan **11,2** ; `accent/search` **9,3** / **11,1** ; `accent2/search` **22,6** / **22,1**.

- **2 moments possibles** :
  1. *Ruban signet* : au tap sur Signet, un fin ruban vertical glisse doucement depuis le bord supérieur droit (`Release`, rebond léger) + haptique `confirm()`.
  2. *Rotation / extraction de feuillet* : dans la grille de miniatures (J4), la page pivote à 90° en `graphicsLayer` (`Transition`) sans saccade ni recréation de layout.
- **Idée d’objet pour l’icône (canevas 108, cercle sûr 66, sans lettre)** : un **plioir de relieur posé en biais sur deux feuillets blancs empilés** (ou un **cahier ouvert muni d’un ruban marque-page prune**), sur fond sapin-noir `#101D17`, au-dessus du **petit filet horizontal signature**.

---

### Métaphore 3 — Le marbre de presse *(le gabarit typographique)*

- **Caractère** : *dense, rigoureux, graphique*.
- **L’idée en une phrase** : L’interface s’efface comme le marbre neutre d’un typographe — surface grise anthracite totalement neutre qui maximise la lisibilité du blanc `#FFFFFF`, rayons serrés, compteurs tabulaires au millimètre et commandes directes sans ornement.
- **Comment elle se lit dans le lecteur** :
  - *Plan de travail* : gris minéral neutre (`#ECECEF` en clair, fonte `#111114` en sombre) sans aucune dominante chaude ni froide, afin que les photos et schémas couleur du PDF paraissent exactement fidèles.
  - *Barres* : réglette compacte à rayons emboîtés serrés (4–6 dp), filets nets de 1 dp, compteur de page en `RollingDigits`.
  - *Miniatures* : planche d’imposition dense à numérotation folio fixe dans le coin inférieur.
  - *Recherche* : barre inférieure directe avec compteur roulant (`03 / 47`) et navigation précédent/suivant au pouce.
- **Trio de polices OFL (toutes variables, `google/fonts/ofl/`)** :
  - *Affiche* : **`Familjen Grotesk`** (`FamiljenGrotesk[wght].ttf`, OFL)
  - *Texte* : **`Work Sans`** (`WorkSans[wght].ttf`, OFL)
  - *Chiffres tabulaires & folios* : **`Inconsolata`** (`Inconsolata[wdth,wght].ttf`, OFL)
- **Palette de départ (territoire neuf : Améthyste d’encre + Vert-de-gris)** :

| Jeton | Clair (« Calque perle ») | Contraste vs Fond / Surface | Sombre (« Fonte mate ») | Contraste vs Fond / Surface |
|---|---|---|---|---|
| Fond plan de travail (`bg`) | `#ECECEF` | — | `#111114` | — |
| Surface barres/feuilles (`surf`) | `#F7F7F9` | — | `#1B1B20` | — |
| Page PDF (*Original pur*) | `#FFFFFF` *(fixe)* | — | `#FFFFFF` *(fixe)* | — |
| Texte principal (`text`) | `#141418` | **15,58:1** / **17,17:1** | `#F0F0F4` | **16,58:1** / **15,09:1** |
| Texte secondaire (`text2`) | `#494955` | **7,52:1** / **8,29:1** | `#AEAEBC` | **8,60:1** / **7,83:1** |
| Accent action (`accent` — Améthyste) | `#6E2C8A` | **7,45:1** / **8,21:1** (`onAccent` `#FFFFFF` : **8,79:1**) | `#D098F0` | **8,47:1** / **7,70:1** (`onAccent` `#1B0D24` : **8,35:1**) |
| Accent verrou/état (`accent2`) | `#1F685C` | **5,58:1** / **6,15:1** | `#6FD1BF` | **10,37:1** / **9,43:1** |
| Sémantique recherche (`search`) | `#8F4600` | **5,85:1** / **6,45:1** | `#F0B45A` | **10,22:1** / **9,30:1** |
| Filet / bordure (`border`) | `#757584` | **3,84:1** / **4,24:1** | `#6C6C7D` | **3,66:1** / **3,33:1** |

*Daltonisme calculé (Machado 2009, sévérité 1, ΔE OKLab × 100 — seuil ≥ 8)* :
- Clair : `accent/accent2` protan **16,8** / deutan **11,2** ; `accent/search` **21,7** / **21,6** ; `accent2/search` **10,3** / **10,9**.
- Sombre : `accent/accent2` protan **15,1** / deutan **9,3** ; `accent/search` **23,6** / **22,8** ; `accent2/search` **12,4** / **13,6**.

- **2 moments possibles** :
  1. *Verrouillage horizontal* : à l’activation du verrou, deux fins filets verticaux se resserrent brièvement sur les bords de la page (`Enter`) + haptique `tick()`, confirmant que le défilement est calé dans l’axe.
  2. *Saut de folio rapide* : au glissement de la barre de défilement, la vignette d’aperçu suit le pouce en direct avec numéro de page animé en `RollingDigits`.
- **Idée d’objet pour l’icône (canevas 108, cercle sûr 66, sans lettre)** : une **liasse de trois feuillets décalés vus de face** (feuillet supérieur `#FFFFFF` pur, deux feuillets décalés en retrait gris-améthyste, petit coin replié net), sur fond fonte `#15141A`, au-dessus du **petit filet horizontal améthyste `#D098F0`**.

---

## 3. Ma recommandation *(archive B1)*

Je recommande **Liasse** associé à **La table lumineuse** (M1) : **Liasse** claque en une syllabe à côté de **Cale** et **Brut** sans aucune collision F-Droid/GitHub, et **La table lumineuse** sert directement la priorité n° 1 de l’app — mettre la page `#FFFFFF` en majesté avec une précision optique à 144 Hz et un territoire chromatique **Iris** (`#4F36B8` / `#B3A1FF`) 100 % inédit dans toute ta famille d’apps.  
*(Si tu préfères un toucher plus éditorial et moins optique, l’association **Plioir** + **L’atelier de reliure** est une seconde piste très forte, avec zéro collision absolue et une icône objet immédiatement reconnaissable.)*

---

## 4. Décision retenue par l’auteur & corrections validées avant B2

- **Nom retenu** : **Signet** (`applicationId` : `com.gabrielifrim.signet`) — le ruban marque-page cousu dans la reliure d’un livre.
  - *Collision consignée* : une application F-Droid porte déjà le nom « Signet » (`dev.digitalgrease.signet`, vérification d’appels contre les deepfakes, AGPL-3.0, hors domaine PDF — source : [`https://search.f-droid.org/?q=signet`](https://search.f-droid.org/?q=signet)). Acceptable pour une application personnelle.
- **Métaphore retenue** : **L’atelier de reliure (M2), recentrée sur le ruban signet** — le ruban vertical est l’élément porteur de l’identité (marquer une page, revenir à une page après un lien interne, moments signatures), le cahier et l’établi forment le décor calme autour de la page `#FFFFFF` jamais teintée.
- **Polices vérifiées (`cmap` binaire + `OFL.txt`)** :
  - L’inspection binaire des tables `cmap` a montré que `SourceSans3.ttf` couvre `U+202F` (espace fine insécable, 0 glyphe manquant), mais que `Newsreader.ttf` et `SplineSansMono.ttf` **ne contiennent pas `U+202F`**.
  - Remplacement validé dans la même veine éditoriale OFL (superfamille Adobe, absente de `FAMILLE.md` et Cale, `OFL.txt` vérifié dans `google/fonts/ofl/`) :
    - *Affiche* : **`Source Serif 4`** (`SourceSerif4[opsz,wght].ttf`, 918 glyphes, `U+202F` présent, 0 manquant) ;
    - *Texte* : **`Source Sans 3`** (`SourceSans3[wght].ttf`, 1 615 glyphes, `U+202F` présent, 0 manquant) ;
    - *Chiffres tabulaires & folios* : **`Source Code Pro`** (`SourceCodePro[wght].ttf`, 1 334 glyphes, `U+202F` présent, 0 manquant).
- **Correction des collisions de couleurs avec la famille (`ΔE OKLab ≥ 12,0`)** :
  - Le vert sapin (`#0E5D50` / `#62CFA8`) et le fond `#101D17` étaient trop proches de Socle (`#085A66`), Kalos (`#3CCB98`), Brut (`#2FC7A3`) et Cale (`#11261B`).
  - **Prune devient l’accent dominant (le ruban)** : `#743496` en clair (`7,85:1` sous `#FFFFFF`, `ΔE = 12,91` vs Hora Midi `#2448A8`) et **`#DF96EE`** en sombre (micro-glissement par rapport à `#D09CF2`, qui tombait à `ΔE = 10,47` face à Hora Nocturne `#8FB8FF` ; `#DF96EE` atteint **`ΔE = 13,00`** contre toute la famille tout en gardant un contraste `8,62:1` avec `#1B0D24`).
  - **Second accent (non vert, non sarcelle, non pétrole)** : **Bronze de tranchefile** `#533F0D` en clair / **Laiton patiné** `#ACA490` en sombre (rôle : verrou horizontal, auto-crop, états).
  - **Sémantique recherche** : **Lie-de-vin** `#885677` en clair / **Orchidée vive** `#D14BCA` en sombre.
  - **Fond d’icône** : **Velours prune `#6B248C`** (`ΔE = 13,40` contre toutes les 34 couleurs de la famille, y compris Popote `#4B1F45`, Hora `#1D2B5C`, Cale `#11261B`, Socle `#0B2228`).

### Sortie exacte de `uv run --no-project python -I docs/j0/check_palettes.py`

```text
=== 1. FOND D'ICÔNE SIGNET vs FAMILLE (seuil ΔE OKLab >= 12,0) ===
  iconBg #6B248C | min ΔE = 13.40 vs Hora Midi (#2448A8)
  iconBg #6B248C vs page #FFFFFF :  9.31:1

=== 2. PALETTES SIGNET : CONTRASTES WCAG 2.x, DALTONISME & FAMILLE ===

[Atelier_Clair]
  text     #19151E | vs bg #EFECE7: 15.27:1 | vs surf #F8F6F2: 16.67:1 (seuil >= 7.0:1)
  text2    #4E4656 | vs bg #EFECE7:  7.63:1 | vs surf #F8F6F2:  8.33:1 (seuil >= 4.5:1)
  accent   #743496 | vs bg #EFECE7:  6.66:1 | vs surf #F8F6F2:  7.28:1 (seuil >= 4.5:1)
  accent2  #533F0D | vs bg #EFECE7:  8.55:1 | vs surf #F8F6F2:  9.33:1 (seuil >= 4.5:1)
  search   #885677 | vs bg #EFECE7:  4.89:1 | vs surf #F8F6F2:  5.34:1 (seuil >= 4.5:1)
  border   #7A7284 | vs bg #EFECE7:  3.90:1 | vs surf #F8F6F2:  4.26:1 (seuil >= 3.0:1)
  onAccent #FFFFFF vs accent #743496:  7.85:1 (seuil >= 7.0:1)
  famille  accent   #743496 | min ΔE = 12.91 vs Hora Midi (#2448A8) (seuil >= 12.0)
  famille  accent2  #533F0D | min ΔE = 13.57 vs Socle pétrole clair (#085A66) (seuil >= 12.0)
  famille  search   #885677 | min ΔE = 12.52 vs Topo orange clair (#96490C) (seuil >= 12.0)
  CVD      accent  vs accent2 | protan ΔE = 21.65 | deutan ΔE = 19.39 (seuil >= 8.0)
  CVD      accent  vs search  | protan ΔE = 11.94 | deutan ΔE = 11.96 (seuil >= 8.0)
  CVD      accent2 vs search  | protan ΔE = 16.98 | deutan ΔE = 16.36 (seuil >= 8.0)

[Atelier_Sombre]
  text     #F0ECF4 | vs bg #121016: 16.20:1 | vs surf #1C1822: 14.97:1 (seuil >= 7.0:1)
  text2    #AFA6BA | vs bg #121016:  8.09:1 | vs surf #1C1822:  7.47:1 (seuil >= 4.5:1)
  accent   #DF96EE | vs bg #121016:  8.76:1 | vs surf #1C1822:  8.09:1 (seuil >= 4.5:1)
  accent2  #ACA490 | vs bg #121016:  7.62:1 | vs surf #1C1822:  7.04:1 (seuil >= 4.5:1)
  search   #D14BCA | vs bg #121016:  5.01:1 | vs surf #1C1822:  4.63:1 (seuil >= 4.5:1)
  border   #6F667A | vs bg #121016:  3.47:1 | vs surf #1C1822:  3.21:1 (seuil >= 3.0:1)
  onAccent #1B0D24 vs accent #DF96EE:  8.62:1 (seuil >= 7.0:1)
  famille  accent   #DF96EE | min ΔE = 13.00 vs Hora Nocturne (#8FB8FF) (seuil >= 12.0)
  famille  accent2  #ACA490 | min ΔE = 12.06 vs Kalos glucides (#BA841C) (seuil >= 12.0)
  famille  search   #D14BCA | min ΔE = 12.39 vs Kalos lipides (#D45A80) (seuil >= 12.0)
  CVD      accent  vs accent2 | protan ΔE = 14.02 | deutan ΔE = 12.41 (seuil >= 8.0)
  CVD      accent  vs search  | protan ΔE = 17.39 | deutan ΔE = 13.43 (seuil >= 8.0)
  CVD      accent2 vs search  | protan ΔE = 22.25 | deutan ΔE = 15.19 (seuil >= 8.0)

TOUS LES SEUILS (WCAG 2.x, MACHADO 2009, FAMILLE ΔE >= 12) SONT VALIDÉS.
```
