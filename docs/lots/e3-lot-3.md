# Note de lot — Étape 3, lot 3 : langues et navigation

*Branche `travail/e3-lot-3`, 31/12/2026. Validé par l'utilisateur le 31/12.*

## En une phrase

FinBud a maintenant sa vraie coque : 4 onglets, le Scan au centre, le menu ☰, la cloche, le Profil et un écran
Paramètres qui change tout de suite le thème, le mode daltonien et la langue. Le bouton retour suit les règles du
journal (A7, A8, A9), et aucun texte n'est écrit en dur.

## Ce qui a été fait

1. **Navigation** (module `:feature:navigation`, fiche DA-024) :
   - les écrans atteignables depuis la coque : les 4 onglets, le viseur du Scan, les 7 entrées du menu ☰, les 6 lignes
     du Profil et les Notifications (cloche). Chaque écran a son titre en français et en anglais et affiche « Bientôt ici » ;
   - les écrans des lots suivants qui ont une règle de retour particulière (calendrier, détail, dépenses communes…)
     sont déjà connus, pour tester ces règles ;
   - la barre d'onglets reste visible sur les sous-écrans (comme dans la maquette), sauf sur le viseur du Scan ;
   - le geste retour d'Android (glisser depuis le bord) montre en aperçu le **vrai** écran d'arrivée (« retour prédictif »).
2. **Règles du bouton retour** : une fonction pure, testée en **14 scénarios** :
   - accueil : on quitte ; racine d'un autre onglet : accueil ;
   - tout ce qui est ouvert depuis l'accueil revient à l'accueil (accueil → 6.7 → 6.8, ← = accueil) ;
   - ailleurs : écran précédent ; les onglets repartent de zéro ;
   - fils d'Ariane : calendrier → détail, liste → saisie express, foyers → dépenses communes → solde, historique ou
     détail, foyers → créer ou rejoindre, et tout ce qui est ouvert depuis les notifications y revient.
3. **Profil et Paramètres** (module `:feature:profil`) :
   - 6.1 : les lignes de la maquette F1 (Sécurité, Mon abonnement, Paramètres, Paramètres avancés, Sauvegarde et
     restauration, Aide) et la version ;
   - 6.13 : section « Affichage et accessibilité » (Thème Clair · Sombre · Automatique, Mode daltonien) et section
     « Langue » (Téléphone · Français · English). Chaque choix s'applique **tout de suite**, barre d'état comprise.
4. **Réglages enregistrés** (`:core:model`, `:data:settings`, fiche DA-025) : thème et mode daltonien gardés dans
   un petit fichier sur le téléphone, relus au lancement.
5. **Langues** (fiche DA-026) :
   - langue choisie par AppCompat : sur Android 13 et plus, c'est le même réglage que « Langue de l'application »
     dans Android ; sur Android 12, AppCompat la garde lui-même ;
   - tous les textes des écrans sont dans les ressources communes, en français et en anglais ; les textes provisoires
     de l'ancien écran sont supprimés ;
   - **pluriels** : « 1 non lue », « 3 non lues » sur la cloche ;
   - nouveau **contrôle maison** `verifierTextesTraduits` (dans `check`) : il refuse un texte écrit en dur dans un écran,
     un texte qui n'existe qu'en français ou qu'en anglais, et des paramètres (`%1$s`) différents entre les deux langues.
6. **Captures** : 21 captures pour la coque (dont l'anglais), 20 pour le Profil et les Paramètres (dont l'anglais),
   et une planche « textes allongés de 40 % » (une traduction est souvent plus longue que le français).

## Preuve que les contrôles fonctionnent (fautes volontaires, toutes annulées)

| Faute | Résultat |
|---|---|
| Texte « Version de FinBud » écrit en dur dans le Profil | Construction arrêtée : `EcranProfil.kt:78 texte en dur « Version de FinBud »` |
| Traduction anglaise de « Bilan » retirée | Construction arrêtée : `« ecran_bilan » existe en français mais pas en anglais` |
| Règle « depuis l'accueil, retour à l'accueil » retirée | 2 tests rouges sur 14 |
| Le module Profil lit directement les réglages (`:data:settings`) | Construction refusée : `Le module :feature:profil n'a pas le droit de dépendre de :data:settings` |

La première faute n'était **pas** détectée au premier essai : après la mise en forme automatique, le texte est à la
ligne sous `Text(`. Le contrôle lit maintenant les appels sur plusieurs lignes, et un test le prouve.

`./gradlew check assembleDebug` : **vert**.

## Écarts avec la maquette couleur (non modifiée) et questions pour toi

1. **Choix du thème et de la langue empilés** : dans 6.13, « Clair · Sombre · Automatique » s'affichent les uns sous
   les autres, et non côte à côte comme dans la maquette F12. C'est le comportement du composant du lot 2 : il empile
   quand un choix ne tient pas (« ✓ Automatique » demande environ 143 dp, chaque case n'en a que 110 dans la carte).
   Pour les mettre côte à côte, il faudrait un texte plus petit dans ce composant (comme la maquette, en 12 px), ce qui
   change le design system validé au lot 2. **Décision de l'utilisateur (31/12) : garder les choix empilés.**
2. **Langue** : la maquette F12 n'a pas de ligne « Langue » ; elle est ajoutée selon A47, dans une section à part.
3. **Aperçu daltonien** (la petite jauge « Alerte / Vigilante / Sereine » de F12), devise, format de date, notifications,
   identité et « Se déconnecter » du Profil : pas dans ce lot (ils dépendent des données).
4. **Mois ▾ et œil** de l'accueil : arrivent avec le bandeau et les données.

## Décisions validées par l'utilisateur (31/12)

- DA-024 (navigation), DA-025 (réglages dans DataStore) et DA-026 (langue par AppCompat) : **acceptées**.
- Choix du thème et de la langue : **gardés empilés** dans 6.13.

## Limite connue (test +40 %)

Avec un texte allongé de 40 % **et** la police d'Android au maximum (×2) sur un petit écran (360 dp), les titres longs
sont coupés après 2 lignes (« … ») et les libellés d'onglets sont rognés. À taille normale, et avec les vrais textes
anglais (Home, Projects, Stats, Profile), tout tient : les captures en anglais le montrent.

## Correction au passage (lot 2)

Le mot « Mascotte » de l'emplacement de la mascotte était coupé (« Mascott ») avec la police au maximum. Il rétrécit
maintenant pour tenir. 8 captures du lot 2 (planche « mascotte », texte ×2) sont mises à jour en conséquence.

## Vérifié sur le Pixel

Installé le 31/12 sur le Pixel 10 Pro (`installDebug`, commande à part ; aucun test automatique sur le téléphone dans ce lot). Tests au doigt **tous bons** : menu ☰ et retour à l'accueil, bouton retour qui ferme le menu, thème Sombre appliqué tout de suite (barre d'état comprise) et gardé après fermeture, mode daltonien, passage en anglais en restant sur Paramètres, geste retour prédictif.

## Ce qui n'est pas fait (et pourquoi)

- Contenu réel des écrans : lots suivants.
- Base chiffrée et sécurité 6.3 / 6.3b : lots 4 et 6.
- Sauvegarde des réglages dans le fichier `.finbud` : avec les sauvegardes (US-PAR-10).

## Glossaire (nouvelles entrées)

| Terme | En clair | Exemple FinBud |
|---|---|---|
| **Pile de navigation** | La liste des écrans ouverts, du premier (un onglet) au dernier (celui qu'on voit). | Accueil → Gestion des charges → Détail d'une charge. |
| **Fonction pure** | Un calcul qui donne toujours le même résultat pour les mêmes données, sans rien toucher d'autre : facile à tester. | `retour([Accueil, 6.7, 6.8])` donne toujours `[Accueil]`. |
| **Fil d'Ariane** | Un chemin où le retour remonte d'un cran au lieu de revenir à l'accueil. | Dépenses communes → Régler le solde, ← = Dépenses communes. |
| **Retour prédictif** | Le geste retour d'Android qui montre l'écran d'arrivée pendant qu'on glisse le doigt. | Depuis Profil, on voit l'accueil apparaître avant de lâcher. |
| **Rubrique** (*feature module*) | Un module qui regroupe des écrans ; il ne connaît ni la base ni les autres rubriques. | `:feature:profil` contient 6.1 et 6.13. |
| **DataStore** | Le petit fichier de réglages officiel d'Android, sûr même si l'application s'arrête pendant l'écriture. | Le thème « Sombre » est relu au lancement suivant. |
| **AppCompat** | Une bibliothèque d'Android qui apporte les nouveautés aux anciennes versions. | Le choix de langue marche aussi sur Android 12. |
| **Langue par application** | Le réglage d'Android 13+ qui met une seule application dans une autre langue que le téléphone. | Téléphone en français, FinBud en anglais. |
| **Pluriel** (*plurals*) | Un texte qui change selon le nombre ; chaque langue a ses règles. | « 1 non lue » / « 3 non lues ». |
| **Texte en dur** | Un texte écrit directement dans le code au lieu des fichiers de traduction : impossible à traduire. | Refusé par `verifierTextesTraduits`. |
