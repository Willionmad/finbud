# Note de lot — Étape 4, lot 1 : dates et mois budgétaire, types métier du budget

*Branche `travail/e4-lot-1`, 31/12/2026. Validé par l'utilisateur le 31/12 (DA-037 et DA-038 acceptées) ; aucun test sur le Pixel (noyau pur).*

## En une phrase

FinBud sait maintenant **découper le temps en mois budgétaires** (du jour du salaire à la veille du suivant, 28 à 31
jours) et **compter les jours restants**, et le noyau a ses **types métier** (dépense, chèque, charge, revenu, projet,
versement) : les règles de calcul d'A23 pourront s'y appuyer aux lots 2 à 4.

## Le découpage de l'étape 4 (validé le 31/12)

| Lot | Contenu | h |
|---|---|---|
| 1 | Dates et mois budgétaire ; types métier | 5 |
| 2 | Charges, revenus, épargne prévue → B0 | 6 |
| 3 | Dépenses et paiements différés, part partagée, soldes du foyer en local | 6 |
| 4 | Moteur : reste à vivre, budget du jour, santé ; exemple d'Alex au centime | 6 |
| Clôture | Revue indépendante, fautes volontaires, note d'étape, journal | 3 |

## Réponses de l'utilisateur aux questions de l'étape (31/12) : toutes les recommandations acceptées

1. **B0** : seuls les dates, N, l'épargne prévue E et les jours du prorata sont figés le premier jour ; B0 est
   recalculé (une charge ajoutée a un effet immédiat) ; sa valeur du premier jour sert à 1.6 et au bilan.
2. **Premier mois au prorata** : les projets de l'onboarding comptent dès ce mois ; un versement n'est déduit qu'au-delà
   de **E entier** ; les revenus variables reçus ne sont pas réduits ; la santé se calcule sur le B0 réduit ; une
   dépense datée **avant l'installation** reste visible mais ne compte pas.
3. **Santé** : pourcentage entier arrondi au plus proche (moitié vers le haut) ; zone lue sur le pourcentage affiché
   (Sereine > 40, Vigilante 15 à 40, Alerte < 15 ; 40 % pile = Vigilante) ; reste négatif → 0 %, Alerte ; sans
   revenu (B0 + RV ≤ 0) → pas de pourcentage.
4. **Revenus fixes non mensuels** : comptés en entier dans le mois de leur date prévue, sans lissage ; fixe mensuel
   sans date → compté chaque mois ; non mensuel sans date → pas compté tant qu'il n'a pas de date.
5. **Centimes du lissage** : l'écart est réglé dans le rattrapage du mois du prélèvement (il peut être négatif de
   quelques centimes) ; mois mis de côté plafonnés à 3 ou 12.
6. **Épargne globale entre projets** : chaque part arrondie au plus proche, l'écart au projet de priorité 1
   (retrouve 85,82 / 51,50 / 34,33 € avec 50 / 30 / 20 % et Voyage Japon en priorité 1).
7. **Mensualité conseillée** : mois restants du mois en cours au mois de la date cible, compris ; arrondi au plus
   proche ; cible atteinte → 0 ; date cible dépassée → 0 avec un signal « échéance dépassée » ; cible sans date
   cible → part de l'épargne globale.
8. **Charge supprimée en cours de mois** : mensuelle → reste comptée si son prélèvement du mois est passé, sort sinon
   (et si elle n'a pas de date) ; lissée → sort sauf si prélevée ce mois-ci. **Soldes du foyer** en local au lot 3
   (la dette naît à la date d'achat) ; les remboursements ne touchent jamais le reste à vivre.

## Ce qui a été fait

1. **kotlinx-datetime 0.8.0** ajouté (version de `V2_24` C.3) et ses **empreintes** écrites (DA-035, 16 lignes,
   aucune pièce propre à Linux). Il demande kotlinx-serialization-core 1.6.2 pour compiler le code commun ; dans
   l'APK, c'est la 1.10.0 déjà présente qui sert. La 0.9.1 existe depuis le 22/12 : Renovate la proposera, avec ton
   accord dans son tableau de bord.
2. **`core:time`** (DA-037) :
   - `MoisBudgetaire` : le mois qui contient une date, pour un « jour de début » de 1 à 31 (salaire, quinzaine ou
     1er) ; jour absent du mois (31 en novembre) → dernier jour ; nombre réel de jours ; jours restants jour courant
     inclus ; jours du prorata du premier mois ; mois suivant et précédent ; nombre de mois jusqu'à une date (pour
     la mensualité des projets et le lissage des charges) ;
   - `Horloge` : la date du jour, dans le fuseau actuel du téléphone ; les règles, elles, reçoivent la date en
     paramètre et ne lisent jamais l'heure.
3. **`core:model`** (DA-038), fichier `Budget.kt` : profil du budget, dépense et paiement différé (chèque), charge,
   revenu, projet, versement, mois figé. Chaque type refuse une valeur impossible dès sa création.
4. **`CLAUDE.md`** : noms des branches et étiquettes pour toutes les étapes (`travail/e4-lot-N`, `e4-lot-N`),
   messages de commit et de fusion par fichier, commande de couverture de tout le noyau.

## Ce qui n'est PAS dans ce lot

Aucun calcul d'argent (lots 2 à 4) ; partage d'une dépense et rappel des chèques (lot 3) ; nom affiché d'un mois qui
chevauche deux mois civils (avec les écrans, étape 6). Rien sur le Pixel : le noyau est pur, aucun test sur le
téléphone n'est nécessaire.

## Vérifications

- `core:time` : **19 tests** (16 sur le mois budgétaire, 3 sur l'horloge), dont une **propriété** : pour chacun des 31
  jours de début, sur cinq ans, les mois se suivent sans trou ni chevauchement et durent 28 à 31 jours.
- `core:model` : **7 tests** de plus (types du budget).
- Couverture : **100 % des lignes** dans `core:time` et `core:model` (seuil bloquant : 95 %).
- `./gradlew --write-verification-metadata sha256 check assembleDebug assembleRelease bundleRelease assembleAndroidTest` :
  **tout vert** (tests, ktlint, detekt, Android Lint, couverture, couches, argent sans virgule, manifeste).
- Contenu de l'APK publié vérifié : kotlinx-datetime 0.8.0 seul en plus.
- **Faute volontaire** : jours restants comptés sans le jour courant → **4 tests rouges** ; code remis, tout vert.

## Glossaire

- **Mois budgétaire** : période d'un jour de salaire à la veille du suivant ; c'est le « mois » de tous les calculs.
- **Jour de début** : jour du mois civil où commence chaque mois budgétaire (jour du salaire, 1 ou 16).
- **Jours restants** : jours qui restent dans le mois budgétaire, aujourd'hui compris (le dernier jour : 1).
- **Prorata** : le premier mois, on ne compte que la part du budget qui correspond aux jours depuis l'installation.
- **Mois figé** : ce qui est fixé le premier jour du mois (dates, épargne prévue, jours du prorata).
- **Date de rattachement** : date qui range une dépense dans un mois (débit réel, sinon prévu, sinon achat).
- **Horloge injectée** : la date du jour est donnée au code de l'extérieur, pour que les tests puissent la choisir.
- **Fuseau horaire** : l'heure locale du lieu où se trouve le téléphone (Paris, Tokyo…).
- **Valeur immuable** : objet qu'on ne modifie jamais ; pour changer, on en crée un nouveau.
