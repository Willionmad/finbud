# Note de clôture — Étape 4 (noyau métier A23)

*Branche `travail/e4-cloture` (partie de `main` après la fusion du lot 4), 31/12/2026. Corrections de la revue
demandées par l'utilisateur le 31/12 (toutes les recommandations acceptées). Fiche DA-042 acceptée le 31/12.*

## En une phrase

Les règles de calcul du budget (A23, `V2_13`) sont codées dans le noyau, sans rien d'Android : l'exemple de
référence tombe **au centime** (690,68 € de reste à vivre, 89,58 € par jour, 45 % « Sereine »), la couverture du
noyau dépasse 95 %, l'argent reste en centimes entiers, et une revue indépendante a été faite puis corrigée.

## Critères de sortie (`V2_24` §I.2)

| Critère | Résultat |
|---|---|
| Règles A23 codées dans le noyau, pur, sans Android | Oui : `core:time`, `core:model`, `core:domain` |
| Exemple de référence au centime | 690,68 € · 89,58 €/jour · 45 % Sereine |
| Couverture du noyau ≥ 95 % (lignes et branches, bloquant) | `core:money` 98,6 % ; `core:time`, `core:model`, `core:domain` 100 % |
| Argent en centimes entiers, jamais de virgule | Tâche `verifierArgentSansVirgule` verte |

## Bilan de l'étape 4

| Lot | Contenu | Étiquette |
|---|---|---|
| 1 | Dates (kotlinx-datetime), mois budgétaire, horloge, types métier du budget | `e4-lot-1` |
| 2 | Charges (lissage, rattrapage, suppression), revenus, épargne prévue → B0 | `e4-lot-2` |
| 3 | Dépenses et chèques, part partagée, « déjà engagé », soldes du foyer | `e4-lot-3` |
| 4 | Moteur : reste à vivre, budget du jour, santé, prorata | `e4-lot-4` |
| Clôture | Revue indépendante et ses corrections, essai sur le Pixel | `e4-cloture` |

Décisions de l'étape : DA-037 à DA-042. Les 8 questions de calcul de `V2_13` ont été tranchées par l'utilisateur le
31/12 (note du lot 1).

## Ce qui a été fait à la clôture

1. **Revue indépendante** du noyau de l'étape 4 (agent séparé, lecture seule), comparée à `V2_13`, A23 et aux
   8 réponses. Tous les exemples de `V2_13` refaits à la main tombent juste. **11 défauts** trouvés (1 élevé,
   3 moyens, 7 faibles), aucun dans l'exemple de référence. **Tous traités** (DA-042) :
   - le salaire saisi avec sa « prochaine date » compte dès le mois de son ajout (sans cela, un budget de novembre
     à −281,37 € au lieu de 411,96 €) ;
   - un revenu supprimé garde ce qui était déjà reçu ;
   - le premier mois, un rattrapage de charge sort en entier, hors du prorata ;
   - garde-fous : versements d'avant l'installation, doublons, date d'avant l'installation, versement du jour,
     report et rappel des chèques, budget conseillé jamais négatif, montants plafonnés à 1 milliard d'euros ;
   - le changement de montant d'une charge lissée en cours de cycle est **reporté à l'étape 6** (il faut garder
     l'ancien montant dans la base).
2. **Tests** : 12 ajoutés et 3 renforcés (la santé est maintenant comparée à un calcul indépendant ; février de 28 et
   29 jours, salaire le 31 et changement d'année vus par le moteur). **Six fautes volontaires** glissées dans les
   corrections : chacune fait passer au moins un test au rouge.
3. **Essai rapide sur le Pixel** (nouvelle bibliothèque de dates dans l'application) : installé par-dessus FinBud Dev,
   données gardées ; tests au doigt de l'utilisateur, tout bon ; journal du téléphone : 2 ouvertures en moins de
   0,4 s, **aucun plantage, aucune erreur**. Pas de tests automatiques sur le téléphone (ils effacent les données ;
   rien d'Android n'a changé).
4. Cette note et la fiche DA-042 (acceptée le 31/12).

## Ce qui reste (noté pour plus tard)

- **Étape 6 (base de données)** :
  - garder l'ancien montant et la date du changement d'une charge lissée (rattrapage exact) ;
  - figer le mois une fois, le premier jour, et le recalculer au changement de mois (à minuit) ; le moteur refuse un
    jour hors du mois figé ;
  - si le mois est figé après le 1er, les projets modifiés entre-temps changent E.
- **Étape 9 et 10 (comptes, foyer)** : l'identité « moi » ; une dépense devra connaître son auteur, sinon les dépenses
  personnelles des autres membres entreraient dans mon budget.
- **Écrans (étapes 5 et suivantes)** : nom du mois de « Déjà engagé pour [mois] » ; date d'ajout et de suppression des
  revenus (3.4, 6.10, 6.11).
- L'écart d'arrondi de l'épargne globale va au projet de priorité 1 même s'il n'utilise pas sa part : un centime au
  plus, sans effet.

## Vérifications

- **168 tests** dans le noyau (156 à la fin du lot 4 + 12), tous verts ; couverture ci-dessus.
- `./gradlew check assembleDebug` : **tout vert**. Aucune bibliothèque ajoutée à la clôture.

## Glossaire

- **Revue indépendante** : relecture du code par un autre agent, qui ne l'a pas écrit et ne peut rien modifier.
- **Date d'ajout d'un revenu** : jour où il a été saisi ; un salaire mensuel compte dès ce mois-là.
- **Plafond de saisie** : plus grand montant accepté (1 milliard d'euros), pour qu'une faute de frappe énorme ne fasse
  pas planter un calcul.
- **Faute volontaire** : erreur glissée exprès dans le code pour vérifier qu'un test la repère, puis retirée.
