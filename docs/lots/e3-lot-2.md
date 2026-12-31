# Note de lot — Étape 3, lot 2 : jetons et design system

*30/12/2026 · branche `travail/e3-lot-2` · étiquette `e3-lot-2` après validation.*

## En une phrase

FinBud a maintenant son apparence en code : les couleurs, la police et les briques d'écran de `V2_03`, dans les
4 modes (clair, sombre, et leur version daltonien), avec des contrôles qui refusent un contraste insuffisant, une
cible trop petite ou une information portée par la seule couleur.

## Ce qui a été fait

1. **Les jetons** (`designsystem/jetons/jetons-finbud.json`) : une seule source pour 34 couleurs, 16 styles de
   texte, 5 rayons et 15 tailles. Le code Kotlin en est **fabriqué automatiquement** à chaque construction, après
   calcul des **136 contrastes** (34 paires × 4 modes) : un seul contraste insuffisant arrête tout (DA-021).
   Le rapport est lisible dans `designsystem/build/rapports/contrastes.txt`.
2. **Les 4 modes** : Clair, Sombre, Clair daltonien, Sombre daltonien (palette d'Okabe et Ito pour les zones de
   santé, les dépenses et les revenus). Choix du thème prévu en trois valeurs : **Clair · Sombre · Automatique**.
   Pour l'instant l'application suit le réglage d'Android (Automatique) ; le réglage enregistré arrive au lot 3.
3. **La police Inter** embarquée dans l'application (aucun téléchargement), **chiffres de même largeur** sur tous
   les textes, pour que les montants restent alignés (DA-022, provenance dans `designsystem/POLICE_INTER.md`).
4. **Les composants de base** (`V2_03` §8) :
   - boutons (principal, secondaire, destructif, désactivé, avec icône), boutons-texte, boutons ronds de 48 dp avec
     pastille de nombre ;
   - en-tête avec retour ;
   - champ de saisie et sélecteur en forme de champ (« Choisir un type ▾ ») ;
   - interrupteur (avec coche quand il est activé), sélecteur segmenté (avec coche sur le choix actif) ;
   - étiquettes PARTAGÉ (icône deux personnes) / PERSO (cadenas) ;
   - lignes de dépense, revenu et charge (repère de **forme** : rond, triangle, carré) et lignes de navigation ;
   - barre d'onglets avec le bouton Scan surélevé ;
   - pavé numérique (montant avec virgule, ou code à 6 chiffres) ;
   - feuille modale du bas ;
   - état vide avec la Mascotte ;
   - **bandeau Reste à vivre** : montant, règle à 3 zones (hachures / pointillés / plein), galet de position, ligne
     « Santé : Sereine · 45 % du budget restant » avec icône, ligne « Aujourd'hui » et sa jauge, mode masqué
     (montants cachés, zone de santé toujours visible, US-ACC-27).
5. **La Mascotte** : un cadre en pointillés « Mascotte » en 3 tailles (S, M, L), à remplacer par les vraies images
   plus tard.
6. **240 captures de référence** (10 planches × 4 modes × 2 largeurs × 3 tailles de texte) comparées à chaque
   vérification (DA-023).
7. **L'heure et la batterie blanches sur fond clair** (remarque du lot 1) : corrigé, voir plus bas.
8. **Renovate** configuré (`renovate.json`) : propositions de mises à jour le lundi avant 9 h, groupées (Kotlin,
   Compose, Android, captures, actions GitHub), 3 jours d'attente après chaque sortie, **jamais de fusion
   automatique** ; les bibliothèques de sécurité (SQLCipher, BouncyCastle, cryptography-kotlin, Room,
   kotlinx-datetime) attendent ton accord dans le tableau de bord avant même d'être proposées.
9. `CLAUDE.md` : la branche d'un lot s'appelle désormais `travail/e3-lot-N` (le même nom pour une branche et une
   étiquette crée un conflit dans Git).

## La barre d'état (heure et batterie)

**Cause** : au lot 1, l'écran était toujours clair, mais Android choisissait la couleur des icônes du haut selon le
mode sombre **du téléphone**. Téléphone en mode sombre → icônes blanches… sur un écran blanc.
**Correction** : l'application suit maintenant le thème FinBud (clair ou sombre), et les icônes du haut et du bas
sont réglées d'après **le thème affiché**. La fenêtre a aussi un thème Android jour et un thème nuit, pour que le
fond soit déjà le bon pendant le démarrage (un test vérifie que cette couleur est bien celle du jeton « fond »).

## Accessibilité : ce qui est vérifié automatiquement

- **Contrastes AA** dans les 4 modes : 4,5:1 pour le texte, 3:1 pour les contours, icônes et graphismes.
- **Cibles tactiles** : chaque élément touchable mesure au moins **48 × 48 dp** (taille dessinée).
- **La couleur n'est jamais seule** : zone de santé écrite + icône + motif + position ; choix actif = rempli + coche
  + « sélectionné » pour TalkBack ; interrupteur = coche ; revenus = signe « + » et triangle ; PARTAGÉ / PERSO =
  icône + mot ; nombre de notifications lu avec la cloche (« Notifications, 3 non lues »).
- **Texte agrandi jusqu'à ×2** : rien ne se coupe au milieu d'un mot. Les éléments passent sur deux lignes ou
  s'empilent (sélecteur segmenté, lignes de dépense, ligne « Aujourd'hui »), et les libellés d'onglets
  rétrécissent légèrement.

## Preuve que les contrôles fonctionnent

Trois fautes glissées volontairement, toutes détectées puis retirées :

| Faute | Détectée par |
|---|---|
| Texte secondaire trop pâle (`#A8A29E`) | Construction arrêtée : 6 contrastes en échec (2,20:1 à 2,52:1), nommés |
| Boutons ronds à 47 dp | Capture « boutons » différente **et** test des cibles : « Retour : 47 × 47 dp » |
| Mot « Santé : Sereine » retiré (couleur seule) | 3 tests rouges (2 d'accessibilité + capture du bandeau) |

La deuxième faute a d'abord révélé un **test inutile** : il mesurait la zone de toucher, qu'Android agrandit
d'office à 48 dp, et ne pouvait donc jamais échouer. Il mesure maintenant la taille dessinée.

**Vérification complète** : `./gradlew check assembleDebug` vert ; 86 tests au total (dont 18 pour le design
system, 9 pour les jetons, 2 pour la couleur de la fenêtre).

## Écarts avec la maquette couleur (non modifiée)

| Élément | Maquette | Choix du lot | Pourquoi |
|---|---|---|---|
| Bouton Scan en mode sombre | cuivre `#C2410C`, icône blanche lumineuse | cuivre clair `#E07A45`, icône sombre `#1C1917` | Journal (A28) et `V2_03` font foi ; validé le 30/12 |
| Montant du bandeau | 36 px | 40 | `V2_03` §3 |
| Libellés de la règle (Alerte, Vigilante, Sereine) | 10 px | 11 | Taille minimale de `V2_03` |

## Décisions validées par l'utilisateur (31/12)

- **DA-021** : une seule source pour les jetons ; construction arrêtée si un contraste est insuffisant.
- **DA-022** : police Inter embarquée, chiffres de même largeur sur tous les textes.
- **DA-023** : 240 captures de référence dans Git, comparées à chaque vérification (seuil 0,1 %).

## Problèmes rencontrés

| Problème | Solution |
|---|---|
| Le test des cibles tactiles ne pouvait jamais échouer | Mesure de la taille dessinée au lieu de la zone de toucher |
| À ×2 sur 360 dp : « Automatique » coupé en « Automatiqu / e » | Le sélecteur segmenté empile ses choix quand ils ne tiennent pas côte à côte |
| À ×2 : titres de dépenses coupés (« Carrefo / ur ») | Les lignes passent sur deux étages dès que le texte est grossi de 30 % |
| À ×2 : libellés d'onglets qui débordent | Chaque onglet a une part égale et son libellé rétrécit pour tenir |
| Le dossier `captures/` est ignoré par Git | Références rangées dans `captures-de-reference/` |
| Champ de saisie : ancienne forme de Compose dépréciée | Passage à la forme actuelle (`TextFieldState`) avant que les écrans ne s'en servent |

## Vérifié sur le Pixel

Le 31/12/2026, sur le Pixel 10 Pro (`app.finbud.dev`), tests au doigt validés par l'utilisateur :
- heure et batterie **sombres** sur fond ivoire, téléphone en mode clair ;
- passage en mode sombre : écran vert nuit, heure et batterie **claires** ;
- taille de police maximale d'Android : rien de coupé ni de débordant sur l'écran provisoire (bandeau Reste à vivre).

CI GitHub verte sur la branche (captures comparées sous Linux sans écart), puis fusion dans `main`, étiquette `e3-lot-2`.

## Ce qui n'est pas fait (et pourquoi)

- **Calendrier, anneau des statistiques, carte et jauge de projet, bandeau du Coach** : construits avec leurs
  écrans (étapes suivantes), comme convenu.
- **Lignes « Thème » et « Mode daltonien » des Réglages (6.13) et choix enregistré** : lot 3.
- **Vraies images de la Mascotte** : plus tard ; le cadre en pointillés en tient la place et la taille.
- **Écran « Licences »** (doit afficher la licence de la police Inter) : avec les Réglages.
- **Captures enregistrées sous Windows** : si la CI Linux voit des écarts de rendu, on les enregistrera depuis la
  CI (à surveiller au premier envoi).

## Glossaire (nouvelles entrées)

| Terme | En clair | Exemple FinBud |
|---|---|---|
| **Jeton** (*design token*) | Une valeur de design nommée (couleur, taille, rayon), utilisée partout à la place d'un chiffre écrit à la main. | `texte2` = `#5F574E` en clair, `#A7B3AD` en sombre. |
| **Code généré** | Du code écrit par un programme à partir d'une source, jamais modifié à la main. | `JetonsFinBud.kt` est fabriqué depuis `jetons-finbud.json` à chaque construction. |
| **Contraste (WCAG)** | Le rapport de luminosité entre un texte et son fond ; 4,5:1 minimum pour bien lire (norme AA). | Texte principal sur fond ivoire : 16,50:1. |
| **Okabe et Ito** | Une palette de couleurs distinguable par les personnes daltoniennes. | En mode daltonien, « Alerte » passe du rose à l'orange `#E69F00`. |
| **Chiffres tabulaires** | Tous les chiffres ont la même largeur, comme sur un ticket de caisse. | « 1 111,11 € » et « 8 888,88 € » occupent exactement la même place. |
| **Police variable** | Un seul fichier de police qui contient toutes les graisses (fin, normal, gras…). | `inter_variable.ttf` sert du texte courant (400) au montant du bandeau (800). |
| **Capture de référence** | Une image « officielle » d'un composant ; toute différence future fait échouer les tests. | 24 images du bandeau : 4 modes × 2 largeurs × 3 tailles de texte. |
| **Robolectric** | Un faux Android qui tourne sur le PC, pour tester l'affichage sans téléphone. | Les 240 captures sont prises dans la CI, sans émulateur. |
| **dp** (*density-independent pixel*) | Une unité de taille qui donne la même taille physique sur tous les écrans. | Cible tactile minimale : 48 dp, soit environ 9 mm. |
| **Échelle de police** | Le réglage d'Android « Taille de la police », qui grossit tous les textes. | Testé de ×1 à ×2 : aucun mot n'est coupé. |
| **Barre d'état** | La bande du haut de l'écran : heure, batterie, réseau. | Icônes sombres sur thème clair, claires sur thème sombre. |
| **Sémantique** (TalkBack) | Ce que le lecteur d'écran annonce, en plus de ce qui est dessiné. | Le bandeau annonce « Santé du budget : Sereine, 45 % du budget restant ». |
| **Renovate** | Un robot qui propose les mises à jour des bibliothèques par des demandes de fusion. | Le lundi matin, groupées ; jamais fusionnées sans toi. |
