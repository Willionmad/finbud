# Note de lot — Étape 4, lot 2 : charges, revenus, épargne prévue → B0

*Branche `travail/e4-lot-2` (partie de `travail/e4-lot-1`), 31/12/2026. Validé par l'utilisateur le 31/12 (DA-039 acceptée).
Aucun test sur le Pixel (noyau pur).*

## En une phrase

Le noyau sait maintenant calculer **B0, le budget libre du mois** : revenus fixes − charges (lissées, avec
rattrapage) − épargne prévue des projets ; l'exemple d'Alex donne **1 544,86 €** au centime.

## Ce qui a été fait (module `core:domain`)

1. **Charges** (`Charges.kt`) : équivalent mensuel (261,06 € par trimestre → 87,02 € ; 180 € par an → 15,00 €),
   **rattrapage** le mois du prélèvement (174,04 € pour l'assurance auto prélevée trop tôt, 105,00 € en mars pour
   l'assurance habitation), rattrapage annoncé dès la saisie (6.9), charge ajoutée en cours de mois (effet immédiat),
   charge supprimée (gardée si déjà prélevée), charge « à préciser ». Total d'Alex : **883,49 €**.
2. **Revenus** (`Revenus.kt`) : fixes comptés dès le 1er jour, variables reçus à leur date, « + x € à venir » ;
   salaire versé en avance resté dans son mois ; revenus trimestriels et annuels entiers dans leur mois.
3. **Épargne** (`Epargne.kt`) : partage de l'épargne globale (**85,82 · 51,50 · 34,33 €**), mensualité conseillée
   (Voiture **333,33 €** puis **242,42 €**), épargne prévue **171,65 €**, projet créé en cours de mois (compte le mois
   suivant), cible atteinte, date dépassée, dépassement des versements (**100 €** de trop → déduits).
4. **B0** (`BudgetLibre.kt`) : `RF − C − E` = **1 544,86 €** en novembre comme en décembre.
5. **Dates qui reviennent** (`Echeances.kt`) : chaque date calculée depuis la date connue, sans glissement.

## Choix à signaler (détail dans DA-039)

- Un **revenu variable daté d'avant l'installation** ne compte pas le premier mois, comme une dépense d'avant
  l'installation (ta réponse 2 étendue aux revenus, par symétrie).
- Un **revenu fixe mensuel** compte une fois par mois, même quand le calendrier place deux dates ou aucune dans le
  mois (mois qui commencent le 29, 30 ou 31) ; une **charge mensuelle** aussi.
- Projets de l'onboarding : ceux **créés au plus tard le jour de l'installation**.
- Partage de l'épargne : si l'écart rendait négatif le projet de priorité 1 (très petites sommes), il va à la plus
  grosse part.

## Ce qui n'est PAS dans ce lot

Prorata du premier mois, reste à vivre, budget du jour, santé (lot 4) ; dépenses, chèques, part partagée (lot 3).

## Vérifications

- **43 tests** dans `core:domain` (familles 4, 5 et 6 de `V2_13` §8), dont une **propriété** : 5 000 partages
  d'épargne tirés au hasard, total toujours exact, aucune part négative, ordre sans effet.
- Couverture : **100 % des lignes** de `core:domain`.
- **Fautes volontaires** : rattrapage supprimé → 4 tests rouges ; mensualité tronquée au lieu d'arrondie → d'abord
  **non détectée** (les exemples de `V2_13` tombent juste dans les deux cas), d'où un test ajouté (1 000 € sur 6 mois
  = 166,67 €), qui la détecte.
- `./gradlew check assembleDebug` : **tout vert** (tests, ktlint, detekt, Android Lint, couverture, couches, argent sans
  virgule, manifeste). Aucune bibliothèque ajoutée, donc aucune empreinte à écrire.

## Glossaire

- **B0 (budget libre)** : revenus fixes − charges − épargne prévue ; ce qu'on peut dépenser dans le mois avant toute
  dépense.
- **Équivalent mensuel** : part d'une charge trimestrielle ou annuelle mise de côté chaque mois (÷ 3, ÷ 12).
- **Rattrapage** : ce qu'il faut encore déduire le mois d'un prélèvement quand on n'a pas pu tout mettre de côté avant.
- **Épargne prévue (E)** : somme des mensualités des projets, fixée le premier jour du mois.
- **Mensualité conseillée** : ce qu'il faut verser chaque mois pour atteindre la cible à la date cible.
- **Dépassement** : ce qui est versé aux projets au-delà de l'épargne prévue ; il baisse le reste à vivre.
- **Date connue (ancre)** : la date saisie d'un prélèvement ou d'un revenu, d'où l'on déduit les suivantes.
