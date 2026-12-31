# Note de lot — Étape 4, lot 3 : dépenses et paiements différés, part partagée, soldes du foyer

*Branche `travail/e4-lot-3` (partie de `travail/e4-lot-2`), 31/12/2026. Validé par l'utilisateur le 31/12 (DA-040 acceptée).
Aucun test sur le Pixel (noyau pur).*

## En une phrase

Le noyau sait maintenant **où compte chaque dépense** (un chèque compte dans le mois de son débit, dès sa saisie),
gérer les **actions d'un chèque** (débité automatiquement le jour prévu, reporter, encaissé plus tôt, non encaissé),
calculer **ma part** d'une dépense partagée et les **soldes du foyer** ; au 23/11, Alex a **694,18 €** de dépenses,
**60 €** de part partagée, **25,95 €** aujourd'hui et **300 € déjà engagés pour décembre**.

## Ce qui a été fait

1. **Modèle** (`core:model`) : partage d'une dépense (foyer, membres, poids, payeur), remboursement entre membres,
   réglage du rappel des chèques (1, 3, 7 ou 15 jours, 7 par défaut).
2. **Paiements différés** (`PaiementsDifferes.kt`) : « Débité » automatique le jour prévu ; reporter ; marquer comme
   débité avec la vraie date ; chèque non encaissé ; contrôle des dates (après l'achat, au plus 12 mois ; vraie date
   ni avant l'achat ni dans le futur) ; date du rappel.
3. **Dépenses du mois** (`Depenses.kt`) : D (personnelles), Q (ma part des partagées), Dj (achats du jour), « Déjà
   engagé pour [mois] » mois par mois.
4. **Soldes du foyer** (`Foyer.kt`) : sur le téléphone, la dette naît à l'achat ; remboursements ; chèque annulé
   sans dette.
5. **Exemple d'Alex corrigé dans les tests** : installé le **1er novembre** (et non le 23) : c'est ce que suppose
   `V2_13` §1 (ses dépenses depuis le 1er comptent, novembre n'est pas au prorata) et §4 (rattrapages de 5 et 3 mois,
   donc charges ajoutées en novembre). Le premier mois au prorata (installé le 23/11, écran 2.1b) sera un scénario
   à part au lot 4. Aucun résultat du lot 2 ne change.

## Choix à signaler (détail dans DA-040)

- **Dj compte ma part** d'un achat partagé fait aujourd'hui, pour que le budget du jour ne bouge pas dans la journée.
- La date de débit **prévue** doit être **après** le jour de l'achat (pas le jour même) ; la date **réelle** peut être
  le jour même.
- « Déjà engagé » donne **une ligne par mois futur** ; l'écran 2.1 choisira d'en montrer une ou plusieurs.

## Ce qui n'est PAS dans ce lot

Reste à vivre, budget du jour, santé, prorata (lot 4) ; notifications des chèques (étape 11) ; synchronisation du
foyer (étape 10) ; paiement différé depuis le scan, carte à débit différé, paiement en N fois (V1.1).

## Vérifications

- **29 nouveaux tests** (26 dans `core:domain`, famille 7 de `V2_13` §8, et 3 dans `core:model`) ; au total **69**
  dans `core:domain` et **16** dans `core:model`.
- **Propriétés** : 200 ordres de saisie tirés au hasard donnent les mêmes totaux ; 500 foyers tirés au hasard ont
  toujours des soldes dont la somme vaut zéro.
- Couverture : seuil de 95 % des branches d'abord **manqué dans `core:model` (94,8 %)** ; corrigé par trois tests et
  l'écriture plus simple de la date de rattachement.
- **Fautes volontaires** : « Débité » le lendemain, dette du foyer au débit, chèque annulé compté → chaque fois un test
  rouge ; code remis, tout vert.
- `./gradlew check assembleDebug` : **tout vert**. Aucune bibliothèque ajoutée, donc aucune empreinte à écrire.

## Glossaire

- **Paiement différé** : achat payé maintenant mais débité plus tard (en V1 : le chèque).
- **Date de débit** : jour où l'argent quitte le compte ; c'est elle qui range le chèque dans un mois.
- **Déjà engagé** : chèques qui seront débités dans un mois à venir ; le mois courant n'est pas touché.
- **Reporter** : donner une nouvelle date de débit à un chèque pas encore encaissé.
- **Chèque non encaissé** : chèque annulé, gardé dans l'historique mais sorti de tous les totaux.
- **Part partagée (Q)** : ma part des dépenses partagées du foyer ; seule elle compte dans mon budget.
- **Solde du foyer** : ce que chacun a payé en trop ou en moins ; positif = on lui doit de l'argent.
- **Remboursement** : argent rendu entre membres du foyer ; il change les soldes, jamais le reste à vivre.
