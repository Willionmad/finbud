# Note de lot — Étape 4, lot 4 : le moteur du budget

*Branche `travail/e4-lot-4` (partie de `main` après la fusion des lots 1 à 3), 31/12/2026. Validé par l'utilisateur
le 31/12 (DA-041 acceptée). Aucun test sur le Pixel (noyau pur).*

## En une phrase

Le noyau assemble maintenant tous les morceaux en **un seul calcul**, celui de l'accueil : pour Alex le 23/11, il
donne exactement **690,68 € de reste à vivre, 89,58 € par jour et 45 % « Sereine »**, comme `V2_13` §1.

## Ce qui a été fait

1. **Les données du budget** regroupées en un seul objet (profil, charges, revenus, projets, versements, dépenses).
2. **Le mois figé** (`figerLeMois`) : calculé une fois le premier jour du mois (dates, épargne prévue, jours du
   prorata, B0 de ce jour-là).
3. **L'état du budget** (`etatDuBudget`), recalculé à chaque fois :
   - reste à vivre = B0 (au prorata le premier mois) + revenus variables reçus − dépenses − part partagée
     − versements au-delà de l'épargne prévue ;
   - budget du jour = reste (sans les achats du jour) ÷ jours restants, jamais en dessous de 0 ;
   - « budget du mois dépassé de X € » quand le reste est négatif ;
   - santé en pourcentage entier et sa zone (Sereine, Vigilante, Alerte), ou aucune santé sans revenu.
4. **Budget conseillé de l'onboarding (1.6)** : B0 ÷ nombre réel de jours du mois.

## Les chiffres de `V2_13` retrouvés au centime

| Cas | Résultat |
|---|---|
| Alex le 23/11 | 690,68 € · 89,58 €/jour · 45 % Sereine |
| Sans les 100 € ajoutés le 18/11 | 790,68 € |
| Budget conseillé 1.6 | 51,50 €/jour en novembre, 49,83 € en décembre |
| 1er décembre, chèque club de 300 € | 40,16 €/jour |
| Installé le 23/11 (2.1b) | 411,96 € · 51,50 €/jour · « 1er mois · 8 jours » |

## Ce qui n'est PAS dans ce lot

Bilan de fin de mois, statistiques et Coach (étapes suivantes) ; enregistrement du mois figé dans la base (étape 6) ;
affichage à l'écran (étape 5 et suivantes).

## Vérifications

- **18 nouveaux tests** ; **156 tests** au total dans le noyau (`core:money`, `core:time`, `core:model`,
  `core:domain`). Couverture de `core:domain` : 100 % des lignes.
- **Propriétés** : 300 jeux d'achats faits aujourd'hui (immédiats, chèques de ce mois ou du suivant, partagés ou non)
  laissent le budget du jour inchangé ; 100 ordres de saisie donnent le même état ; 5 000 santés tirées au hasard
  restent entre 0 et 100 % dans la bonne zone.
- **Fautes volontaires** : achats du jour comptés dans le budget du jour, prorata oublié, 40 % classé Sereine, B0 figé
  au lieu de recalculé, part partagée oubliée → chaque fois au moins un test rouge ; code remis, tout vert.
- `./gradlew check assembleDebug` : **tout vert**. Aucune bibliothèque ajoutée.

## Glossaire

- **Moteur du budget** : le calcul unique qui donne tout ce que l'accueil affiche.
- **Mois figé** : ce qu'on calcule une seule fois le premier jour du mois et qu'on ne change plus jusqu'au mois
  suivant (dates, épargne prévue, prorata).
- **B0 compté** : le budget libre réellement disponible ce mois-ci ; égal à B0, sauf le premier mois (au prorata).
- **Budget du mois dépassé** : le reste à vivre est passé sous zéro ; le budget du jour affiche alors 0 €.
- **Zone de santé** : Sereine (plus de 40 %), Vigilante (de 15 à 40 %), Alerte (moins de 15 %).
