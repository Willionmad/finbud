# CLAUDE.md — règles de travail sur FinBud

FinBud : application Android (puis iOS) de budget personnel et de couple, **privacy-first** : aucune connexion
bancaire, aucun Open Banking, aucun SDK de suivi. L'utilisateur est débutant en développement mobile : expliquer
en **français simple**, par petits lots.

## Ordre de lecture des décisions (en cas de contradiction, le premier gagne)

Les documents de conception sont **hors du dépôt**, dans `C:\Users\Willion\finbud\docs\` :

1. `00_Journal_de_Decisions.md` (A1 à A51…) : prime sur tout. **N'y écrire qu'avec l'accord de l'utilisateur.**
2. `V2_24_Decision_Stack_et_Architecture.md` : fait foi pour la technique (plan en 18 étapes, §I.2).
3. `docs/decisions/registre.md` (dans ce dépôt, suite de `V2_29`) : décisions d'architecture DA-001 et suivantes.
4. `V2_03` (design system), `V2_04` (architecture front), `V2_06` v4 (sécurité), `docs/PROTOCOLE_FOYER_V1.md`.
5. `V2_02` (écrans, section « Mise à jour du 20/12/2026 ») et le backlog Excel.

`V2_05` est **périmé** (mot de passe de compte supprimé en A44) : ne pas s'y fier.
**Ne jamais modifier** les wireframes gris (v170) ni la maquette couleur : ce sont des références figées.

## Règles techniques non négociables

- Kotlin Multiplatform + Compose Multiplatform ; Android seul en V1 ; **min API 31, cible API 37**.
- Couches verrouillées par modules (`core` → rien d'autre que `core` ; `data` → `core`, `data` ;
  `designsystem` → `core:money`, `core:time` ; `feature` → `core`, `designsystem` ; `app-android` → tout).
  Une dépendance interdite **fait échouer la construction** (`CouchesFinBud`).
- **Argent en centimes entiers** (`Montant`, `Long`) ; **jamais** de `Double`/`Float` dans le noyau
  (tâche `verifierArgentSansVirgule`) ; toujours 2 décimales ; arrondi demi vers le haut ; centime restant au payeur.
- **Aucun texte en dur** : tout dans les ressources, en français (défaut) et en anglais.
- Permissions : liste minimale (`app-android/permissions-autorisees.txt`), chaque permission ajoutée par une
  bibliothèque est examinée (DA-003) ; `allowBackup=false` ; aucun trafic en clair (tâche `verifierManifeste…`).
- Versions dans `gradle/libs.versions.toml` uniquement. Bibliothèques imposées : Room 3.0.3, sqlcipher-android
  4.21.0, cryptography-kotlin 0.6.0, BouncyCastle 1.87 (Argon2id 64 Mio, t=3, p=1), Metro, Navigation 3,
  kotlinx-datetime.

## Définition de « terminé » (pour chaque lot)

1. Code **et** tests écrits ; commentaires en français sur le noyau métier.
2. `./gradlew check assembleDebug` **tout vert** (tests, ktlint, detekt, Android Lint, couverture ≥ 95 % du noyau,
   règle des couches, argent sans virgule, manifeste).
3. Installation sur le Pixel **séparée et après** les tests sur le téléphone (ils désinstallent l'application) ;
   tests au doigt sur des données existantes **avant** les tests automatiques sur le téléphone.
4. Note de lot en français simple + entrées de glossaire (`docs/lots/`).
5. Toute décision d'architecture = une fiche DA « Proposée » dans `docs/decisions/registre.md`, validée une par une.
6. Présentation à l'utilisateur ; **après sa validation seulement** : commit sur la branche du lot, envoi sur
   GitHub (branche `travail/eE-lot-N`, E = numéro de l'étape), CI verte, fusion dans `main`, étiquette `eE-lot-N`.

## Commandes utiles

Java : celui d'Android Studio (`JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"`).

| But | Commande |
|---|---|
| Tout vérifier | `./gradlew check assembleDebug` |
| Remettre en forme le code | `./gradlew ktlintFormat` |
| Couverture du noyau | `./gradlew :core:money:koverLog :core:time:koverLog :core:model:koverLog :core:domain:koverLog` |
| Installer sur le Pixel (après les tests) | `./gradlew :app-android:installDebug` |

## Méthode

- Reformuler la demande avant d'agir ; questions numérotées avec une recommandation si ambiguïté.
- Un lot = une branche `travail/eE-lot-N` (E = numéro de l'étape du plan de `V2_24` : `travail/e4-lot-1`… ; à
  l'étape 3, le lot 1 a utilisé `e3-lot-1`) et, une fois fusionné, une étiquette `eE-lot-N` (une branche et une
  étiquette du même nom entrent en conflit) ; fin d'étape : `travail/eE-cloture`, étiquette `eE-cloture` ; jamais
  de travail direct sur `main`.
- Messages de commit et de fusion : toujours par un fichier (`git commit -F`, `git merge -F`) ; ne jamais enchaîner
  la pose d'une étiquette derrière une fusion qui peut échouer (incident du journal A59).
- Renovate propose les mises à jour (`renovate.json`) : jamais de fusion automatique ; chaque proposition passe par
  une CI verte et l'accord de l'utilisateur.
- Ne jamais mettre de secret dans Git (gitleaks le vérifie dans la CI).

## Empreintes des dépendances et analyses de sécurité (DA-035)

- `gradle/verification-metadata.xml` : empreinte SHA-256 de tout ce que Gradle télécharge. Une dépendance ajoutée
  ou mise à jour (y compris par Renovate) **fait échouer la construction** tant que ses empreintes ne sont pas
  écrites. Pour les régénérer, après accord de l'utilisateur sur la mise à jour :
  `./gradlew --write-verification-metadata sha256 check assembleDebug assembleRelease bundleRelease assembleAndroidTest`
  puis, si l'outil Android (AGP) a changé de version, ajouter à la main l'empreinte de `aapt2-<version>-linux.jar`
  (Google Maven ; la CI tourne sous Linux, le PC sous Windows), et de même pour toute autre pièce `-windows`
  nouvelle. Ne jamais accepter une empreinte sans savoir d'où vient le fichier.
- Tests sur le téléphone : leurs outils (Unified Test Platform) sont aussi vérifiés ; s'ils manquent, relancer les
  tests avec `--write-verification-metadata sha256`.
- `osv-scanner.toml` : failles connues mises de côté, **seulement** pour des paquets absents de l'APK
  (`./gradlew :app-android:dependencies --configuration releaseRuntimeClasspath`), toujours avec une raison et une
  date d'expiration. Semgrep ne tourne que dans la CI (mal pris en charge sous Windows).
