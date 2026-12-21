# Note de lot — Étape 3, lot 1 : squelette et garde-fous

*21/12/2026 · branche `e3-lot-1` · étiquette `e3-lot-1` après validation.*

## En une phrase

Le vrai projet FinBud existe : une charpente découpée en modules, des contrôles automatiques qui refusent les
erreurs graves avant même qu'elles arrivent sur le téléphone, et un premier morceau du noyau : l'argent en centimes.

## Ce qui a été fait

1. **Le projet** (`C:\Users\Willion\finbud\app`, dépôt GitHub privé `Willionmad/finbud`) : 11 modules rangés en
   couches (noyau, données, design system, coque Android), comme prévu par `V2_24` C.2.
2. **Les couches sont verrouillées** : si un module essaie d'utiliser un module interdit (par exemple le noyau qui
   lirait la base de données), la construction s'arrête avec un message en français.
3. **L'argent** (`core:money`) : le type `Montant` en centimes entiers ; additions, soustractions et multiplications
   qui refusent de déborder ; arrondi au centime, moitié vers le haut ; répartition entre plusieurs personnes avec
   le centime restant au payeur ; affichage « 1 544,86 € » toujours avec 2 décimales.
4. **Les garde-fous**, tous lancés par une seule commande (`./gradlew check`) :
   - tests automatiques (34 dans le noyau, dont 3 qui rejouent 60 000 cas tirés au hasard, et 23 pour les contrôles maison) ;
   - couverture du noyau : **98,7 % des branches** (seuil bloquant : 95 %) ;
   - interdiction des nombres à virgule dans le noyau ;
   - mise en forme (ktlint) et analyse du code (detekt, Android Lint) ;
   - contrôle du manifeste final : **aucune permission**, sauvegarde d'Android coupée, aucun trafic en clair.
5. **La CI GitHub Actions** : les mêmes vérifications à chaque envoi, plus la recherche de secrets oubliés
   (gitleaks). Les actions utilisées sont figées par leur empreinte.
6. **L'injection de dépendances** (Metro) branchée : l'application fabrique ce dont elle a besoin à partir d'un
   « graphe » vérifié à la compilation.
7. **Un écran provisoire** (sera remplacé au lot 3) : titre, exemple de montant, numéro de version ; en français ou
   en anglais selon la langue du téléphone.
8. **Les documents du dépôt** : `CLAUDE.md` (règles de travail, définition de « terminé »), `README.md`, registre
   des décisions recopié depuis `V2_29` (il fait foi désormais), protocole du foyer.

## Preuve que les garde-fous fonctionnent

Sept fautes glissées volontairement, toutes détectées puis retirées : un `Double` dans le noyau, une dépendance
noyau → base de données, la permission « Contacts », la sauvegarde d'Android réactivée, un nombre magique, une
couverture tombée à 85 %, du code mal mis en forme.

## Décisions validées par l'utilisateur (21/12)

- **DA-017** : arrondi des moitiés (aussi pour les montants négatifs) et répartition (l'autre ne paie jamais plus
  que sa part exacte).
- **DA-018** : identifiant définitif de l'application `app.finbud` (version de développement `app.finbud.dev`).
- **DA-019** : detekt 2.0 alpha (la version stable plante avec notre Java).
- **DA-020** : contrôles maison écrits en tâches Gradle testées (marchent sur le PC et dans la CI).

## Problèmes rencontrés

| Problème | Solution |
|---|---|
| detekt 1.23.8 plante avec le Java 25 d'Android Studio | detekt 2.0 alpha, construite pour Kotlin 2.5.0 (DA-019) |
| Première CI rouge : « ./gradlew: Permission denied » (Windows ne garde pas le droit « exécutable », Linux en a besoin) | Droit ajouté dans Git (`git update-index --chmod=+x gradlew`) ; CI verte |
| Sur le Pixel, l'heure et la batterie sont blanches sur fond clair | Sera corrigé au lot 2 avec les vrais thèmes jour et nuit |

## Vérifié sur le Pixel

Application installée (`app.finbud.dev`, version 0.1.0-dev), ouverte en français (téléphone en fr-FR), aucune permission demandée.

## Ce qui n'est pas fait (et pourquoi)

- **Vérification des empreintes des dépendances** (`V2_24` C.9) : délicate (certains fichiers d'Android diffèrent
  entre Windows et Linux) ; proposée pour la fin de l'étape 3.
- **Renovate** (propositions de mises à jour) : demande d'installer une application GitHub sur ton compte ; à faire
  ensemble quand tu le souhaites.
- **Semgrep et OSV-Scanner** (`V2_06` §9) : prévus avec la vérification des empreintes.
- Le message « android host tests are not enabled » affiché par Gradle est normal : les tests du noyau tournent sur
  le PC (cible « jvm »), plus vite qu'en version Android.

## Glossaire (nouvelles entrées)

| Terme | En clair | Exemple FinBud |
|---|---|---|
| **Règle de construction** (*convention plugin*) | Un réglage écrit une seule fois et appliqué à plusieurs modules, au lieu de le recopier partout. | `finbud.noyau` donne à chaque module du noyau la couverture à 95 % et l'interdiction des nombres à virgule. |
| **Catalogue de versions** | Un fichier unique qui liste toutes les bibliothèques et leurs versions. | `gradle/libs.versions.toml` : SQLCipher 4.21.0 n'est écrit qu'à cet endroit. |
| **Tâche Gradle** | Une étape de la construction (compiler, tester, contrôler) ; si elle échoue, tout s'arrête. | `verifierManifesteDebug` refuse un APK qui demanderait la permission « Contacts ». |
| **Manifeste fusionné** | La carte d'identité finale de l'application, après ajout de ce que chaque bibliothèque y glisse. | C'est là qu'une bibliothèque peut ajouter une permission en douce : on contrôle donc celui-là. |
| **Value class** | Un type qui n'existe que pour le compilateur : il protège sans rien coûter à l'exécution. | `Montant` est un simple nombre de centimes, mais on ne peut pas l'additionner par erreur à un nombre de jours. |
| **Kover** | L'outil qui mesure quelle part du code est réellement passée par les tests. | Le noyau doit dépasser 95 % des branches, sinon la construction est rouge. |
| **Version alpha** | Une version d'essai d'un outil, avant la version stable. | detekt 2.0 alpha : acceptable pour un outil de vérification qui ne part pas dans l'application (DA-019). |
| **Empreinte d'une action (SHA)** | Le numéro unique d'une version précise d'un code ; s'il change, ce n'est plus le même code. | La CI utilise `actions/checkout` par son empreinte : une version piégée ne pourrait pas s'y substituer. |
| **Identifiant d'application** | Le nom unique de l'application pour Android et Google Play ; définitif après publication. | `app.finbud` (DA-018). |
