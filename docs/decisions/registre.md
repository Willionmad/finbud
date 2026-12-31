# Registre des décisions d'architecture (DA)

*Recopié dans le dépôt du vrai projet le 21/12/2026 (étape 3, lot 1) : **cette copie fait foi désormais** ; `V2_29` dans les documents du projet en est la version d'origine (DA-001 à DA-016).*

*Créé le 14/12/2026 (spike S1, lot 3). Prévu par `V2_24` §C (validé le 12/12) et §G.8. Une fiche par décision technique prise **pendant le développement** ; les grandes décisions de stack restent dans `V2_24`. Une fiche n'est jamais effacée : si une décision change, on ajoute une nouvelle fiche qui « remplace » l'ancienne. Ce registre sera recopié dans le dépôt du vrai projet à l'étape 3 (Fondations).*

**Statuts** : *Proposée* (en discussion) · *Acceptée* (validée par l'utilisateur) · *Remplacée par DA-xxx*.

| N° | Décision | Date | Statut |
|---|---|---|---|
| DA-001 | Fenêtre d'empreinte intégrée à Android, sans `androidx.biometric` | 14/12/2026 | Acceptée |
| DA-002 | Clés du Keystore dans StrongBox, repli sur le TEE | 14/12/2026 | Acceptée |
| DA-003 | Permissions ajoutées par Glance : garder les prévues, retirer les autres | 14/12/2026 | Acceptée |
| DA-004 | Clé des photos dérivée de la clé de la base (HKDF) | 14/12/2026 | Acceptée |
| DA-005 | Télémétrie de ML Kit neutralisée | 14/12/2026 | Acceptée |
| DA-006 | Modèles d'IA de tiers hors de Git, empreinte vérifiée | 14/12/2026 | Acceptée |
| DA-007 | Argon2id par BouncyCastle : 64 Mio, t=3, p=1, plafonds à la lecture | 14/12/2026 | Acceptée |
| DA-008 | Niveau Coffre : double enveloppe (code dedans, Keystore dehors), essais limités | 14/12/2026 | Acceptée |
| DA-009 | Format du fichier `.finbud`, version 1 | 14/12/2026 | Acceptée |
| DA-010 | Contenu des sauvegardes : export logique en blocs, restauration en deux temps | 14/12/2026 | Acceptée |
| DA-011 | Migrations de la base : écrites à la main, protégées par une copie, sauvegardes d'exemple gardées | 14/12/2026 | Acceptée |
| DA-012 | Accès à Internet : HTTPS seulement, télémétrie de ML Kit toujours neutralisée | 17/12/2026 | Acceptée |
| DA-013 | Session du compte chiffrée par une clé du Keystore réservée | 17/12/2026 | Acceptée |
| DA-014 | Protocole du foyer v1 : registre signé, listes closes, clés du téléphone enveloppées | 17/12/2026 | Acceptée |
| DA-015 | Foyer sur le vrai serveur : X25519 et Ed25519 par BouncyCastle, registre publié avec l'état des membres | 18/12/2026 | Acceptée |
| DA-016 | Réveil vide FCM : contenu constant, jetons visibles du seul serveur, copie sans clé écran verrouillé | 18/12/2026 | Acceptée |
| DA-017 | Arrondi des moitiés et répartition d'un montant | 21/12/2026 | Acceptée |
| DA-018 | Identifiant de l'application : `app.finbud` (version de développement `app.finbud.dev`) | 21/12/2026 | Acceptée |
| DA-019 | detekt 2.0 (alpha) au lieu de la version stable 1.23 | 21/12/2026 | Acceptée |
| DA-020 | Contrôles maison en tâches Gradle testées (couches, argent sans virgule, manifeste) | 21/12/2026 | Acceptée |
| DA-021 | Jetons du design system : une seule source JSON, code généré, contrastes vérifiés à chaque construction | 30/12/2026 | Acceptée |
| DA-022 | Police Inter 4.1 variable embarquée, chiffres tabulaires sur tous les styles | 30/12/2026 | Acceptée |
| DA-023 | Captures de référence : Roborazzi sur Robolectric, images dans Git, seuil de 0,1 % | 30/12/2026 | Acceptée |
| DA-024 | Navigation : modules `:feature:navigation` et `:feature:profil`, pile maison et règles du retour en fonction pure | 31/12/2026 | Acceptée |
| DA-025 | Réglages d'affichage dans DataStore (non chiffré) en attendant la base chiffrée | 31/12/2026 | Acceptée |
| DA-026 | Langue de l'application par AppCompat, synchronisée avec Android 13 et plus | 31/12/2026 | Acceptée |
| DA-037 | Noyau du budget : rôles de `core:time`, `core:model`, `core:domain` ; kotlinx-datetime 0.8.0 ; horloge injectée | 31/12/2026 | Acceptée |
| DA-038 | Types métier du budget : valeurs immuables qui refusent l'impossible ; mois figé sans B0 figé | 31/12/2026 | Acceptée |
| DA-039 | Calcul de B0 : dates qui reviennent, rattrapage, suppression, revenus, épargne prévue | 31/12/2026 | Acceptée |
| DA-040 | Dépenses et chèques : où compte chaque dépense, actions de 2.3, partage, soldes du foyer en local | 31/12/2026 | Acceptée |
| DA-041 | Moteur du budget : données d'entrée, mois figé, reste à vivre, budget du jour, santé, prorata | 31/12/2026 | Acceptée |
| DA-042 | Corrections de la revue de clôture de l'étape 4 : revenus (ajout, suppression), prorata, versements, chèques, garde-fous | 31/12/2026 | Acceptée |

---

## DA-001 — Fenêtre d'empreinte intégrée à Android, sans `androidx.biometric`

- **Date** : 14/12/2026 · **Statut** : Acceptée (validée par l'utilisateur après les tests au doigt) · **Origine** : spike S1, lot 3 (commit `1ff9863`, étiquette `lot-3`).
- **Contexte** : `V2_24` (A.4, B.2) impose une empreinte qui déverrouille réellement la clé (BiometricPrompt + CryptoObject). Deux façons de l'afficher existent : la fenêtre intégrée à Android (`android.hardware.biometrics.BiometricPrompt`) ou la bibliothèque Jetpack `androidx.biometric`. La bibliothèque sert surtout à faire fonctionner l'empreinte sur les vieux Android (avant 9 ou 11) ; FinBud démarre à **Android 12 (API 31)** (`V2_24` G.1).
- **Décision** : utiliser **la fenêtre intégrée à Android**, avec empreinte « forte » seulement (`BIOMETRIC_STRONG`) et un CryptoObject à chaque usage. Pas de dépendance `androidx.biometric`.
- **Raisons** :
  1. Toutes les fonctions nécessaires existent dès Android 12 : empreinte forte, CryptoObject, bouton « Annuler », vérification de disponibilité (`BiometricManager`).
  2. Une dépendance de moins (règle de chaîne d'approvisionnement réduite, `V2_24` A.4 point 3, `V2_06` menace 12).
  3. Fonctionne avec l'écran Compose actuel sans changer le type d'activité (la bibliothèque exige une `FragmentActivity`).
- **Alternatives écartées** : `androidx.biometric` (utile seulement pour les versions d'Android que FinBud ne prend pas en charge ; ajoute une dépendance et une contrainte d'activité).
- **Conséquences** :
  - Permission `USE_BIOMETRIC` dans le manifeste (prévue par `V2_06` §permissions ; permission « normale », aucune fenêtre d'autorisation) ; le script `verifier-apk.ps1` l'accepte, et **elle seule** en plus de la permission interne d'AndroidX.
  - Code et messages de la fenêtre écrits par FinBud (titre, sous-titre, « Annuler ») : à traduire en anglais avec le reste (`V2_24`, langues).
  - **Code PIN, schéma ou mot de passe du téléphone non acceptés** à la place de l'empreinte : en cas d'échec ou d'annulation, FinBud demandera **son propre code** (niveau Coffre, `V2_24` B.2), comme prévu.
  - Côté iOS (plus tard) : Face ID / Touch ID par l'équivalent natif ; aucun impact sur le code commun.
- **Preuves** : tests sur le Pixel 10 Pro (Android 17) : clé empreinte inutilisable sans doigt (`IllegalBlockSizeException`) ; tests manuels de l'utilisateur validés le 14/12 : activation, déverrouillage, annulation, mauvais doigt refusé, **empreinte FinBud désactivée après l'ajout d'une nouvelle empreinte au téléphone**.
- **À revoir si** : FinBud devait un jour descendre sous Android 12, ou si Google rendait obsolète la fenêtre intégrée.

---

## DA-002 — Clés du Keystore dans StrongBox, repli sur le TEE

- **Date** : 14/12/2026 · **Statut** : Acceptée · **Origine** : spike S1, lot 3 (commit `1ff9863`, étiquette `lot-3`).
- **Contexte** : `V2_24` B.2 prévoit « StrongBox si disponible ». Le Pixel 10 Pro a une puce de sécurité séparée (Titan M2) ; beaucoup de téléphones d'entrée de gamme n'en ont pas et n'offrent que la zone sécurisée du processeur (TEE).
- **Décision** : chaque clé du Keystore (clé Appareil et clé Empreinte) est **d'abord demandée dans StrongBox** ; si le téléphone répond « StrongBox indisponible », elle est **créée dans le TEE**. Une clé **seulement logicielle est refusée** (test automatique).
- **Réglages de chaque clé** (AES-256-GCM, jamais extractible) :
  - toutes : utilisables **seulement téléphone déverrouillé** (`setUnlockedDeviceRequired`) ;
  - clé Empreinte : en plus, **empreinte forte à chaque usage** (durée 0 s) et **détruite si une nouvelle empreinte est enregistrée** (`setInvalidatedByBiometricEnrollment`).
- **Raisons** : StrongBox est le niveau le plus protégé (puce isolée, résistante aux attaques physiques) ; le repli TEE garde FinBud utilisable sur tous les téléphones Android 12+ avec une protection matérielle (`V2_06` menace 1, MASVS L2).
- **Alternatives écartées** : StrongBox obligatoire (exclurait des téléphones d'entrée de gamme) ; TEE pour tous (renonce sans raison à la puce quand elle existe).
- **Conséquences** :
  - Le niveau obtenu (StrongBox ou TEE) sera **mesuré sur le téléphone d'entrée de gamme** à acheter avant le printemps 2027.
  - StrongBox est plus lent que le TEE : sur le Pixel, l'ouverture de l'enveloppe Appareil prend **32 ms** (acceptable). À remesurer sur l'entrée de gamme.
  - Format d'enveloppe du spike : `[version][taille IV][IV 12 octets][clé chiffrée + sceau GCM 16 octets]` = 62 octets. Il sera repris (ou versionné) à l'étape 3.
- **Preuves** : tests automatiques sur le Pixel : clé non extractible, rangée dans « StrongBox (puce dédiée) », règles de déverrouillage et d'empreinte vérifiées dans la fiche de la clé (`KeyInfo`), enveloppe modifiée d'un bit refusée, crypto-effacement effectif.
- **À revoir si** : le téléphone d'entrée de gamme montre des lenteurs ou des erreurs StrongBox.

---

## DA-003 — Permissions ajoutées par Glance : garder les prévues, retirer les autres

- **Date** : 14/12/2026 · **Statut** : Acceptée (validée par l'utilisateur après les tests du widget) · **Origine** : spike S1, lot 4 (étiquette `lot-4`).
- **Contexte** : le widget utilise Jetpack Glance 1.2.0, qui s'appuie sur **WorkManager** pour dessiner le widget en arrière-plan. WorkManager ajoute d'office 4 permissions « normales » (accordées sans fenêtre) au manifeste. Le contrôle automatique de l'APK (`scripts/verifier-apk.ps1`) les a détectées et a mis le build en rouge.
- **Décision** :

  | Permission | Rôle | Décision | Raison |
  |---|---|---|---|
  | `ACCESS_NETWORK_STATE` | Savoir si le réseau est disponible (ne permet **pas** d'envoyer ni de recevoir) | **Gardée** | Prévue dans `V2_06` (« Internet + état du réseau ») |
  | `RECEIVE_BOOT_COMPLETED` | Être prévenu du redémarrage du téléphone | **Gardée** | Prévue dans `V2_06` (« Redémarrage : reprogrammer les rappels ») |
  | `WAKE_LOCK` | Empêcher la mise en veille pendant une tâche | **Retirée** (`tools:node="remove"`) | Non prévue ; inutile au widget (Android 12+ passe par JobScheduler) |
  | `FOREGROUND_SERVICE` | Lancer une tâche longue visible (notification) | **Retirée** (`tools:node="remove"`) | Non prévue ; FinBud n'a aucune tâche de ce type |

- **Règle générale** : toute permission ajoutée par une bibliothèque est **examinée une par une** ; elle n'est gardée que si elle figure dans la liste de `V2_06`. Le script de contrôle de l'APK contient la **liste exacte des permissions autorisées** (biométrie, état du réseau, redémarrage) et passe au rouge pour toute autre, en particulier `INTERNET` tant que le back-end n'est pas branché.
- **Alternatives écartées** : tout accepter (permissions non justifiées dans la fiche Play Store, contraire à `V2_06`) ; widget sans Glance, en `RemoteViews` à l'ancienne (plus de code, contraire à `V2_24` A.4 point 2).
- **Conséquences** :
  - Les retraits devront être **revérifiés à chaque mise à jour** de Glance ou de WorkManager (le script de l'APK le fera automatiquement).
  - Si une future fonction a besoin d'une tâche longue (ex. synchronisation lourde), `FOREGROUND_SERVICE` sera réexaminée par une nouvelle fiche.
  - La déclaration des permissions du Play Store (`V2_06`) reste inchangée.
- **Preuves** : APK contrôlé vert (seules `USE_BIOMETRIC`, `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED` + la permission interne d'AndroidX) ; 25 tests sur le Pixel verts ; tests manuels du widget validés par l'utilisateur (pose, montant masqué puis visible, mise à jour après ajout, ouverture de FinBud au toucher, effacement) ; aucune erreur de permission dans le journal du téléphone.
- **À revoir si** : une mise à jour de Glance / WorkManager ajoute une permission, ou si le widget cesse de se mettre à jour sans `WAKE_LOCK` sur un autre téléphone (à vérifier sur l'entrée de gamme).

---

## DA-004 — Clé des photos dérivée de la clé de la base (HKDF)

- **Date** : 14/12/2026 · **Statut** : Acceptée (validée par l'utilisateur après les tests du lot 5) · **Origine** : spike S1, lot 5 (commit `0dd6d9f`, étiquette `lot-5`).
- **Contexte** : `V2_24` B.7 impose des photos de tickets **chiffrées une par une** par un module maison (`EncryptedFile` de Jetpack est obsolète). Il faut choisir d'où vient la clé de ces photos : une clé de plus dans le Keystore, ou une clé fabriquée à partir de la clé de la base.
- **Décision** : la clé des photos est **dérivée de la clé de la base** par **HKDF-SHA256** (étiquette `finbud-photos-v1`). Chaque photo est chiffrée en **AES-256-GCM** avec un IV neuf ; le **nom de la photo** (identifiant aléatoire) est scellé avec son contenu (donnée associée GCM). Format du fichier : `[version 1 octet][IV 12 octets][photo chiffrée + sceau 16 octets]`.
- **Raisons** :
  1. **Même protection que la base** : la photo n'est lisible que si la base l'est (niveau Appareil, empreinte ou, plus tard, code Coffre) ; aucune enveloppe ni clé de plus à gérer.
  2. **Crypto-effacement unique** : détruire les clés de la base rend aussi toutes les photos illisibles (`V2_24` B.2).
  3. **Sauvegarde `.finbud` simple** (spike S2) : la clé de la base suffit pour relire les photos sauvegardées.
  4. Une clé dérivée ne permet pas de remonter à la clé de la base ; la séparation des usages est assurée par l'étiquette HKDF.
- **Alternatives écartées** : clé séparée dans le Keystore (une enveloppe de plus, et des photos qui ne suivraient pas le niveau de verrouillage de la base) ; réutiliser directement la clé de la base (même clé pour deux usages différents, déconseillé).
- **Conséquences** :
  - Si la clé de la base change un jour (rotation), les photos devront être rechiffrées (ou l'ancienne clé gardée pour les relire) : à prévoir avec le format versionné.
  - Les fichiers photos sont rangés dans le dossier privé non sauvegardé (`no_backup/photos`), jamais dans la galerie.
- **Preuves** : 10 tests sur le Pixel (aller-retour identique, fichier illisible, autre clé de base refusée, même clé de base relit les photos, fichier modifié refusé, **deux photos échangées refusées**, IV différent à chaque chiffrement, aucun JPEG en clair dans les dossiers) ; tests manuels de l'utilisateur validés le 14/12 ; contrôle `adb` des dossiers après le test.
- **À revoir si** : le spike S2 montre qu'une rotation de la clé de la base est nécessaire, ou si les photos doivent un jour être partagées avec le foyer (elles devraient alors avoir leur propre clé).

---

## DA-005 — Télémétrie de ML Kit neutralisée

- **Date** : 14/12/2026 · **Statut** : Acceptée (validée par l'utilisateur après les tests du lot 6a) · **Origine** : spike S1, lot 6a (commit `921fa11`, étiquette `lot-6a`).
- **Contexte** : `V2_24` D.1 et D.3 : ML Kit envoie à Google des statistiques de diagnostic (appareil, application, identifiant par installation, temps, codes d'erreur ; jamais l'image), sans réglage documenté pour l'arrêter ; s'il gagne le concours OCR, sa télémétrie doit être neutralisée. La bibliothèque `com.google.mlkit:text-recognition` 16.0.1 ajoute d'office au manifeste la permission `INTERNET` et trois composants « datatransport » chargés de préparer et d'envoyer ces statistiques.
- **Décision** : dans le manifeste de FinBud (`tools:node="remove"`) :
  - **retirer la permission `INTERNET`** ajoutée par ML Kit (le spike n'a aucun accès à Internet : Android bloque alors tout envoi) ;
  - **retirer les 3 composants d'envoi** : `TransportBackendDiscovery` (service qui déclare le moyen d'envoi), `JobInfoSchedulerService` et `AlarmManagerSchedulerBroadcastReceiver` (planification des envois). Sans eux, les statistiques sont jetées sur place.
- **Contrôles automatiques** : le script `verifier-apk.ps1` passe au rouge si `INTERNET` ou un composant `datatransport` apparaît ; sur le Pixel, un test vérifie que la permission Internet est refusée, qu'aucun composant d'envoi n'est installé et que **le compteur réseau de l'application ne bouge pas d'un octet** pendant la lecture de 6 tickets par les deux moteurs.
- **Alternatives écartées** : laisser la télémétrie (contraire à `V2_06` : aucune donnée ne part sans choix de l'utilisateur) ; ML Kit « non intégré » via Google Play services (modèle téléchargé et exécuté par une autre application : moins de maîtrise).
- **Conséquences** :
  - **Limite** : ces contrôles prouvent que **FinBud** n'envoie rien ; ils ne peuvent pas observer Google Play services (autre application), avec laquelle ML Kit peut dialoguer. À examiner si ML Kit gagne le concours.
  - **Dans la vraie application**, qui aura Internet (synchronisation du foyer), le retrait de la permission ne suffira plus : seuls les 3 composants retirés protégeront. Il faudra alors un **test de non-envoi à chaque version** (`V2_24` D.3) et une mention dans la politique de confidentialité.
  - Les retraits sont à revérifier à chaque mise à jour de ML Kit (le script le fait).
- **Preuves** : APK contrôlé vert (aucune permission Internet, aucun composant `datatransport`) ; 5 tests du concours verts sur le Pixel, dont « aucun envoi réseau pendant la lecture » et « composants d'envoi absents » ; ML Kit fonctionne normalement sans eux (60 tickets lus).
- **À revoir si** : ML Kit est retenu (étudier les échanges avec Google Play services), ou si une mise à jour de ML Kit ajoute d'autres composants d'envoi.

---

## DA-006 — Modèles d'IA de tiers hors de Git, empreinte vérifiée

- **Date** : 14/12/2026 · **Statut** : Acceptée · **Origine** : spike S1, lot 6a (commit `921fa11`, étiquette `lot-6a`).
- **Contexte** : PaddleOCR a besoin de deux modèles (détection 4,6 Mo, lecture latine 7,5 Mo), publiés par des tiers (PaddlePaddle, convertis en ONNX par le projet RapidOCR). Ce sont des fichiers lourds venant de l'extérieur : risque de chaîne d'approvisionnement (`V2_06` menace 12) et dépôt Git alourdi.
- **Décision** :
  - les modèles **ne sont pas dans Git** (`.gitignore` : `**/assets/ocr/`) ;
  - le script `scripts/telecharger-modeles-ocr.ps1` les télécharge depuis leur source publiée et **vérifie leur empreinte SHA-256**, inscrite dans le script (donc dans Git) ; un fichier dont l'empreinte diffère est **supprimé** et le script échoue ;
  - le dictionnaire de caractères est lu **dans le modèle lui-même** (métadonnée), jamais dans un fichier publié à part ; un test vérifie que le modèle a exactement « dictionnaire + 2 » classes.
- **Raisons** : on sait exactement quel fichier est utilisé (l'empreinte publiée par la source a été recoupée) ; un fichier modifié ou remplacé est refusé ; le dépôt reste léger. Le contrôle du dictionnaire a déjà servi : le dictionnaire officiel publié à part (836 caractères) ne correspondait pas au modèle ONNX (502).
- **Alternatives écartées** : modèles dans Git (dépôt lourd, provenance moins visible) ; téléchargement par l'application au premier lancement (exigerait Internet, contraire à `V2_24` D.3 « sur le téléphone »).
- **Conséquences** : un build sur un nouvel ordinateur demande de lancer le script une fois ; si la source disparaît, garder une copie des modèles hors de Git (empreintes inchangées). Dans le vrai projet (étape 3), le script deviendra une tâche du build et sera exécuté par l'intégration continue. Licences : PaddleOCR et les modèles sont sous licence Apache 2.0 (à mentionner dans l'écran « À propos »).
- **Preuves** : script vert (2 empreintes conformes) ; test « dictionnaire conforme au modèle » vert sur le Pixel ; `git status` : aucun modèle suivi.
- **À revoir si** : FinBud entraîne un jour ses propres modèles, ou si ML Kit est retenu (plus de modèles de tiers à télécharger).

---

## DA-007 — Argon2id par BouncyCastle : 64 Mio, t=3, p=1, plafonds à la lecture

- **Date** : 14/12/2026 · **Statut** : Acceptée (validée par l'utilisateur avec le lot S2-1) · **Origine** : spike S2, lot 1 (étiquette `s2-lot-1`).
- **Contexte** : `V2_24` B.2 et B.4 : le code à 6 chiffres (niveau Coffre) et le mot de passe de sauvegarde `.finbud` sont transformés en clé par **Argon2id**, au-dessus du minimum OWASP (19 Mio, t=2, p=1), avec une cible de ≈ 64 Mio, t=3, ≈ 1 s sur le Pixel « à calibrer au spike S2 ». `V2_24` B.8 prévoit `cryptography-kotlin` + Argon2id de BouncyCastle derrière une interface remplaçable. Vérification faite : **`cryptography-kotlin` 0.6.0 ne propose pas Argon2id** (seulement PBKDF2 pour les mots de passe).
- **Décision** :
  1. **Bibliothèque** : Argon2id de **BouncyCastle 1.87** (`bcprov-jdk18on`, générateur `Argon2BytesGenerator` seulement), version 1.3 de l'algorithme, derrière l'interface `DerivationMotDePasse` ; écrit une seule fois pour le PC et Android (dossier commun `jvmEtAndroidMain`).
  2. **Réglages par défaut** : **64 Mio, t=3, p=1**, clé de 32 octets — mesuré **924 ms** sur le Pixel 10 Pro (médiane de 3, écarts < 3 %).
  3. **Sel** : 16 octets aléatoires minimum, propre à chaque fichier ou enveloppe, enregistré en clair avec les réglages.
  4. **Plafonds à la lecture** : un fichier ou une enveloppe dont les réglages sont **sous le minimum OWASP** ou **au-dessus de 256 Mio, t=10, p=4** est refusé **avant tout calcul**.
  5. **Règle de calibrage** (code pur, testée) : parmi les réglages dont la médiane tient sous 1,2 s et la mémoire sous 64 Mio, garder le plus de mémoire puis le plus d'itérations.
- **Raisons** :
  1. 64 Mio, t=3 tombe **exactement** sur la cible de `V2_24` (≈ 1 s) : chaque essai d'un pirate coûte ≈ 1 s et 64 Mio de mémoire, ≈ 3,4 fois le minimum OWASP en mémoire.
  2. **Mémoire plafonnée à 64 Mio** : 128 Mio dépasse 1 s (1,3 à 2,5 s) et occupe la moitié de la mémoire permise à l'application (256 Mo sur le Pixel, souvent moins sur un téléphone d'entrée de gamme).
  3. **p=1** : BouncyCastle calcule les voies l'une après l'autre ; plusieurs voies n'accéléreraient rien sur le téléphone.
  4. **Plafonds** : l'en-tête `.finbud` est lisible ; sans plafond, un fichier piégé pourrait exiger 4 Gio et faire planter FinBud, ou un fichier modifié pourrait abaisser les réglages (l'en-tête sera de plus scellé au lot S2-3).
  5. **Poids négligeable** : optimisé par R8, BouncyCastle + `cryptography-kotlin` ajoutent ≈ 80 Ko de code (bibliothèque brute : 7,3 Mo).
- **Alternatives écartées** : PBKDF2 de `cryptography-kotlin` (n'utilise pas de mémoire : bien plus rapide sur les cartes graphiques d'un pirate ; contraire à `V2_24` B.4) ; Argon2 en code natif C (plus rapide, mais code natif à compiler pour 4 processeurs et à maintenir, inutile puisque 1 s est atteinte) ; `kotlin-multiplatform-libsodium` et `lazysodium-android` (déjà écartés par `V2_24` B.8).
- **Conséquences** :
  - Les réglages sont **enregistrés avec chaque fichier** : on pourra les augmenter plus tard sans rendre illisibles les anciennes sauvegardes (dans la limite des plafonds).
  - **Code à 6 chiffres** : un million de combinaisons seulement ; même à 1 s par essai, Argon2id seul ne suffit pas → le lot S2-2 lie la clé du code au **Keystore** (les essais ne sont possibles que sur le téléphone) et limite le nombre d'essais.
  - À **recalibrer** sur la version publiée (étape 3) et sur le **téléphone d'entrée de gamme** : le test `calibrageArgon2id` le fait automatiquement. Si l'entrée de gamme dépasse ≈ 2 s, réglage propre à l'appareil possible (il est enregistré avec l'enveloppe) sans descendre sous le minimum OWASP.
  - iOS (plus tard) : même interface, autre implémentation ; les exemples officiels (RFC 9106) serviront de test commun.
- **Preuves** : exemple officiel RFC 9106 §5.3 et exemple de l'implémentation de référence (64 Mio, t=2) **identiques sur le PC et sur le Pixel** ; 10 réglages mesurés sur le Pixel (tableau dans `V2_28` §4 quinquies) ; garde-fous testés (réglages faibles, 4 Gio, sel court) ; 74 tests PC + 45 tests Pixel verts ; APK contrôlé vert (aucune permission nouvelle).
- **À revoir si** : le téléphone d'entrée de gamme est trop lent ou manque de mémoire ; `cryptography-kotlin` ajoute Argon2id (on pourrait alors retirer BouncyCastle) ; l'OWASP relève son minimum.

---

## DA-008 — Niveau Coffre : double enveloppe (code dedans, Keystore dehors), essais limités

- **Date** : 14/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 14/12, avec la règle des essais) · **Origine** : spike S2, lot 2 (étiquette `s2-lot-2`).
- **Contexte** : `V2_24` B.2 : au niveau Coffre, la clé de base est « en plus enveloppée par une clé dérivée du code (Argon2id) liée au Keystore ». Un code de 6 chiffres n'a qu'**un million** de combinaisons (10 000 pour 4 chiffres) : même à ≈ 1 s par essai (DA-007), un pirate qui copierait les fichiers les essaierait tous en ≈ 12 jours sur un seul ordinateur, beaucoup moins sur plusieurs. Argon2id seul ne suffit donc pas : il faut que **les essais ne soient possibles que sur le téléphone**, et qu'ils y soient **limités**. Aucune règle de limitation n'existait dans les documents.
- **Décision** :
  1. **Double enveloppe** : intérieure = clé de base chiffrée (AES-256-GCM) par Argon2id(code, sel) aux réglages DA-007, en-tête « version + réglages + sel » scellé (83 octets) ; extérieure = cette enveloppe chiffrée par une **clé du Keystore** propre au code (`<préfixe>.coffre`, StrongBox ou TEE, téléphone déverrouillé exigé, DA-002). Seule l'enveloppe extérieure est écrite sur le disque.
  2. **Activation** : l'enveloppe du code est écrite, **puis** l'enveloppe et la clé du niveau Appareil sont détruites (jamais de clé sans enveloppe). L'enveloppe empreinte est conservée. **Désactivation** : exige le code ; l'enveloppe Appareil est recréée **avant** la suppression de celle du code. **Changement** : exige l'ancien code ; nouvelle clé du Keystore et nouveau sel.
  3. **Limitation des essais** : 5 essais libres ; ensuite 30 s, 1 min, 2 min, 5 min, 15 min, puis 1 h après chaque code faux ; pendant une attente, l'essai est refusé **sans vérifier le code** ; **aucun effacement automatique** ; tout code faux compte, quelle que soit sa longueur.
  4. **Compteur** : fichier du dossier privé (`no_backup`), augmenté et enregistré **avant** le calcul, remis à zéro par un code juste ; compteur absent (code activé) ou abîmé → attente maximale (1 h) ; heure du téléphone reculée → l'attente recommence à partir de maintenant ; jamais de blocage définitif.
- **Raisons** :
  1. **Pas d'attaque hors ligne** : sans la clé du Keystore (qui ne sort jamais de la puce), l'enveloppe intérieure est inaccessible ; les essais doivent passer par le téléphone, donc par la limitation.
  2. **Plus de 100 ans** pour essayer tous les codes à 6 chiffres sur le téléphone (≈ 1 an pour 4 chiffres), plus ≈ 1 s d'Argon2id par essai.
  3. **Sans effacement automatique** : un enfant ou un proche qui joue avec le téléphone ne doit pas faire disparaître les données (FinBud n'a pas de copie sur un serveur).
  4. **Compteur avant le calcul** : couper FinBud pendant les ≈ 1 s du calcul ne permet pas d'essayer gratuitement.
  5. **Jamais bloqué pour toujours** : un compteur abîmé ou une horloge déréglée ne doit pas rendre les données inaccessibles.
- **Alternatives écartées** : Argon2id seul, sans Keystore (attaque hors ligne possible en quelques jours) ; Keystore seul, sans Argon2id (pas de coût par essai si la limitation est contournée) ; effacement après N essais (perte de données trop facile, sans copie serveur) ; attente comptée avec l'horloge depuis le démarrage du téléphone (remise à zéro à chaque redémarrage).
- **Conséquences** :
  - **Limite** : sur un téléphone « rooté », le compteur peut être remis à zéro en restaurant l'ancien fichier ; les essais restent alors limités par Argon2id (≈ 1 s) et doivent se faire sur ce téléphone. Android n'offre pas aux applications de compteur gravé dans la puce (contrairement au code de verrouillage du téléphone lui-même).
  - **Code oublié = données perdues** sans sauvegarde `.finbud` (déjà prévu : `V2_24` B.10, avertissement à l'activation).
  - Dans la vraie application, le code est saisi dans un tableau de caractères effacé après usage (pas dans un texte `String`, impossible à effacer).
  - **Interface** (signalé, non appliqué) : afficher les essais restants et l'attente ; écrans 6.3 et déverrouillage à dessiner en conséquence.
  - Le format de l'enveloppe (version 1) sera repris ou versionné à l'étape 3, comme celui de DA-002.
- **Preuves** : 16 tests PC + 15 tests Pixel (dont « lié au Keystore » : sans la clé du Keystore, même le bon code échoue ; bon code refusé en 2 ms pendant l'attente ; essai interrompu compté ; compteur saboté pénalisé ; horloge reculée ; codes de forme impossible comptés) ; tests manuels validés par l'utilisateur le 14/12 (dont 5 codes faux comptés de 1 à 5, attente de 30 s, bon code refusé puis accepté) ; mesures : activation 0,85 à 1,4 s, ouverture 0,6 à 1,1 s, clé dans StrongBox.
- **À revoir si** : Android offre un jour aux applications une limitation d'essais dans la puce ; le téléphone d'entrée de gamme rend le code trop lent ; un usage réel montre que l'attente d'1 h gêne trop.

---

## DA-009 — Format du fichier `.finbud`, version 1

- **Date** : 14/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 14/12) · **Origine** : spike S2, lot 3 (étiquette `s2-lot-3`).
- **Contexte** : `V2_24` B.4 fixe le principe de la sauvegarde : « en-tête lisible (signature, version du format, version du schéma, paramètres Argon2id, sel) + contenu chiffré par segments de 64 Kio (AES-256-GCM, chaque segment authentifié, ordre protégé) » ; tests exigés : aller-retour, mauvais mot de passe, fichier abîmé ou tronqué. Restait à fixer la disposition exacte des octets, la façon de fabriquer les IV et de détecter un fichier coupé.
- **Décision** :
  1. **En-tête (42 octets, lisible)** : `FINBUD` (6) · version du format = 1 (1) · version de la base (2) · Argon2id : mémoire en Kio (4), itérations (1), parallélisme (1) · sel (16) · taille des segments (4) · préfixe des IV (7). Il est **scellé** avec chaque segment (donnée associée GCM).
  2. **Témoin du mot de passe (16 octets)** : HKDF(clé maîtresse, « finbud-sauvegarde-v1-temoin »), comparé en temps constant.
  3. **Clés** : clé maîtresse = Argon2id(mot de passe, sel) (DA-007) ; clé des segments = HKDF(clé maîtresse, « finbud-sauvegarde-v1-segments »).
  4. **Segments** : contenu découpé en morceaux de **64 Kio** (le dernier plus court, éventuellement vide), chacun chiffré en AES-256-GCM (+ 16 octets de sceau).
  5. **IV (12 octets)** = préfixe aléatoire du fichier (7) + numéro du segment (4) + drapeau « dernier » (1).
  6. **Lecture** : refus **avant tout calcul** des réglages Argon2id hors bornes (DA-007) et d'une taille de segment hors de 16 octets à 1 Mio ; chaque segment est vérifié avant d'être remis ; résultats distincts : lu, mauvais mot de passe, format inconnu, réglages refusés, **tronqué**, **abîmé**.
- **Raisons** :
  1. **Construction éprouvée** (« STREAM » de Hoang, Reyhanitabar, Rogaway et Vizár ; même disposition d'IV que le flux AES-GCM-HKDF de Google Tink) : ordre protégé par le numéro, coupure détectée par le drapeau « dernier ».
  2. **IV jamais réutilisés** : la clé change à chaque fichier (sel neuf) et le numéro change à chaque segment.
  3. **Au fil de l'eau** : une sauvegarde de plusieurs dizaines de Mio s'écrit et se relit sans tout garder en mémoire (30 Mio relus en 1,1 s sur le Pixel, Argon2id compris).
  4. **Témoin** : message clair « mot de passe incorrect » au lieu de « fichier abîmé » ; il n'aide pas un pirate (essayer un mot de passe sur le premier segment donnerait la même information, au même coût Argon2id).
  5. **Surcoût négligeable** : 58 octets + 16 par segment de 64 Kio (0,025 %).
- **Alternatives écartées** : un seul bloc GCM pour tout le fichier (oblige à tout garder en mémoire, et GCM est limité à ≈ 64 Gio par message) ; chiffrer le fichier de la base SQLCipher tel quel (contraire à B.4 : l'export logique doit se relire après mise à jour et sur iOS) ; format d'une bibliothèque externe comme `age` ou Tink (dépendance de plus, et pas d'Argon2id dans l'en-tête) ; segments numérotés sans drapeau « dernier » (un fichier coupé entre deux segments passerait pour complet).
- **Conséquences** :
  - **Restauration en deux temps** (lot S2-4) : un fichier coupé n'est découvert qu'à la fin, donc la restauration écrit dans une **base provisoire** et ne la garde que si la lecture va au bout.
  - Le **contenu** (export logique) et sa version sont définis au lot S2-4 ; la « version de la base » de l'en-tête sert à la mise à niveau (lot S2-5).
  - **Mot de passe à normaliser** (Unicode NFC) avant Argon2id dans la vraie application, pour la compatibilité Android ↔ iOS.
  - Toute évolution du format passera par une **version 2** ; FinBud continuera de lire la version 1.
- **Preuves** : 21 tests PC (dont chaque octet modifié détecté, coupure à chaque position détectée, segments échangés / supprimés / dupliqués, octets ajoutés, segment d'un autre fichier, IV uniques, réglages refusés sans calcul) ; 3 tests Pixel (30 Mio sur le disque, mauvais mot de passe, fichier coupé, aucun texte en clair) ; 111 tests PC + 63 tests Pixel verts.
- **À revoir si** : une sauvegarde doit un jour être relue partiellement (accès direct à un segment) ou dépasser plusieurs Gio ; l'export logique du lot S2-4 impose une autre organisation.

---

## DA-010 — Contenu des sauvegardes : export logique en blocs, restauration en deux temps

- **Date** : 14/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 14/12) · **Origine** : spike S2, lot 4 (étiquette `s2-lot-4`).
- **Contexte** : `V2_24` B.4 veut un **export logique** (pas la copie du fichier SQLCipher), relisible après mise à jour et sur iOS, incluant les clés du téléphone et des foyers (E.5) ; A21 veut une restauration avec aperçu et remplacement. Le format du fichier (enveloppe chiffrée) est fixé par DA-009 ; restait à fixer ce qu'on met dedans et comment on restaure sans risque.
- **Décision** :
  1. **Contenu = suite de blocs** `type (1) · longueur (4) · données` : MANIFESTE (version de l'export, version de la base, date) en premier · CLES · DEPENSES (500 au plus par bloc) · PHOTO (identifiant + JPEG brut) · FIN (nombres et totaux) en dernier.
  2. **JSON par kotlinx-serialization** (1.13.0, commun Android / iOS) pour tout sauf les photos, qui restent **en binaire** (pas de base64 : + 33 % évité).
  3. **Forme des données propre à la sauvegarde** (ex. `DepenseExportee`), distincte des tables : les noms des champs sont un **contrat** (on en ajoute, on n'en renomme jamais).
  4. **Compatibilité** : champs inconnus ignorés ; type de bloc ≥ 128 = facultatif (sauté s'il est inconnu) ; version d'export ou de base plus récente → « mettez FinBud à jour ».
  5. **Garde-fous de lecture** : bloc > 32 Mio refusé avant de réserver la mémoire ; identifiant de photo limité à `[A-Za-z0-9-]`, 64 caractères (il devient un nom de fichier) ; totaux de FIN revérifiés ; rien après FIN.
  6. **Restauration en deux temps** : (1) lecture dans une **base provisoire avec une nouvelle clé**, photos **rechiffrées**, tout revérifié, données actuelles intactes ; (2) après **aperçu** et accord, **remplacement**. Une **marque** sert de point de non-retour : une coupure avant elle ramène aux anciennes données, une coupure après elle est terminée au démarrage.
  7. **Après restauration** : niveau Appareil ; code FinBud et empreinte (liés à l'ancienne clé) à réactiver.
  8. **Mot de passe normalisé** en Unicode NFC avant Argon2id.
- **Raisons** :
  1. Indépendant de SQLCipher et de la structure des tables : survit aux mises à jour (migration au lot S2-5) et se relit sur iOS.
  2. Au fil de l'eau : dépenses lues par paquets, une photo à la fois ; mémoire occupée ≤ 67 Mio dont 64 pour Argon2id (Pixel, 10 000 dépenses + 100 photos).
  3. Rapide : 3,5 s pour sauvegarder, 4,6 s pour préparer la restauration, 0,1 s pour remplacer (Pixel).
  4. Aucune perte possible : un fichier coupé n'est découvert qu'à la fin (DA-009) ; la base provisoire l'absorbe.
  5. Nouvelle clé à chaque restauration : la clé de la base ne quitte jamais le téléphone et ne figure pas dans la sauvegarde.
- **Alternatives écartées** : copie chiffrée du fichier SQLCipher (contraire à B.4, illisible sur iOS et après changement de schéma) ; tout en un seul JSON (oblige à tout garder en mémoire ; photos en base64 + 33 %) ; CBOR ou Protocol Buffers (plus compacts, mais moins lisibles pour déboguer, et les photos dominent la taille de toute façon) ; restaurer directement dans la base actuelle (un fichier coupé laisserait des données à moitié remplacées).
- **Conséquences** :
  - Chaque évolution du schéma (lot S2-5) devra garder la lecture des exports des versions précédentes.
  - Étape 3 : copie de sécurité de 7 jours (A21) avec l'ancienne clé ; clés restaurées rangées dans le Keystore ; vérification de l'espace libre (≈ 2 fois les données) ; NFC aussi sur iPhone.
  - Interface : proposer de réactiver le code et l'empreinte après une restauration.
- **Preuves** : 17 tests PC + 6 tests Pixel (aller-retour 10 000 dépenses + 100 photos sur la vraie base chiffrée, deux coupures de courant simulées, fichier coupé, mauvais mot de passe, contenus piégés) ; test au doigt validé par l'utilisateur (6 points) ; 128 tests PC + 69 tests Pixel verts.
- **À revoir si** : les sauvegardes deviennent très grosses (plusieurs Gio de photos) ou si la synchronisation (E.5) impose un autre découpage.

---

## DA-011 — Migrations de la base : écrites à la main, protégées par une copie, sauvegardes d'exemple gardées

- **Date** : 14/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 14/12) · **Origine** : spike S2, lot 5 (étiquette `s2-lot-5`).
- **Contexte** : `V2_24` B.3 : « numéro de version ; chaque migration testée depuis toutes les versions précédentes ; migration destructive interdite ; copie chiffrée de la base avant migration, conservée jusqu'au succès ». B.4 exige aussi de relire les sauvegardes des « versions précédentes ». Restait à choisir comment écrire, protéger et tester les migrations.
- **Décision** :
  1. **Migrations écrites à la main** (classe `Migration` de Room, ordres SQL explicites), une par passage de version, rangées dans une seule liste ; pas de migration automatique de Room ; **jamais** `fallbackToDestructiveMigration`.
  2. **Mise à niveau protégée** : la version de la base est lue avant Room ; si elle est plus ancienne, **copie du fichier** (déjà chiffré) → migration → copie supprimée au succès ; échec → base remise depuis la copie ; copie trouvée au démarrage → on repart d'elle. Base plus récente que l'application → refus, sans y toucher.
  3. **Schémas exportés par Room** (`schemas/…/N.json`) gardés dans Git ; la base de test « version N » est fabriquée avec leurs ordres SQL, un test vérifie qu'ils n'ont pas bougé.
  4. **Une sauvegarde `.finbud` d'exemple par version** (données inventées, mot de passe de test) gardée **pour toujours** dans les tests ; chaque nouvelle version doit toutes les relire. Champs ajoutés : valeur par défaut dans la forme de la sauvegarde (DA-010).
  5. Chaque migration est testée sur le PC **et** sur une base **chiffrée** sur le téléphone, avec un cas « migration en panne ».
- **Raisons** :
  1. Les migrations écrites à la main se lisent, se relisent en revue et se testent une par une ; une migration automatique peut supprimer ou recréer une table sans prévenir.
  2. La copie couvre tous les cas, même ceux que SQLite ne sait pas annuler (application tuée, panne dans le code de migration) : la base est rendue intacte (testé).
  3. Coût négligeable : 70 ms pour 10 000 dépenses chiffrées sur le Pixel, copie comprise ; 47 ms pour la vraie base de l'utilisateur.
  4. Les fichiers d'exemple attrapent toute rupture de compatibilité des sauvegardes, même involontaire.
- **Alternatives écartées** : migrations automatiques de Room (`AutoMigration` : pratiques pour ajouter une colonne, mais opaques pour un renommage ou une suppression) ; migration destructive (interdite par B.3) ; sauvegarde `.finbud` automatique avant migration au lieu d'une copie (plus lente, et demanderait un mot de passe) ; copie seulement « si la base est grosse » (règle de plus, aucun gain réel).
- **Conséquences** :
  - Toute modification de la base passe par : nouveau numéro, migration écrite, test depuis toutes les versions, nouveau fichier d'exemple `.finbud`.
  - L'espace libre doit permettre une copie de la base avant la mise à niveau (message clair sinon) ; étape 3.
  - Les fichiers d'exemple et les schémas ne sont **jamais** modifiés après coup.
- **Preuves** : 12 tests PC + 4 tests Pixel (migration de 10 000 dépenses chiffrées, panne, mauvaise clé, base d'une version future, arrêt en pleine migration, exemple v1 relu) ; mise à niveau réelle de la base de l'utilisateur validée au doigt ; 140 tests PC + 73 tests Pixel verts.
- **À revoir si** : une migration doit transformer beaucoup de données (plusieurs secondes) : prévoir alors un écran d'attente et une reprise.

## DA-012 — Accès à Internet : HTTPS seulement, télémétrie de ML Kit toujours neutralisée

- **Date** : 17/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 17/12, avec deux conditions, voir Conséquences) · **Origine** : spike S3, lot 2 (étiquette `s3-lot-2`). **Complète DA-005** (ne la remplace pas).
- **Contexte** : jusqu'au spike S3, l'application n'avait **pas** la permission Internet : DA-005 l'avait retirée pour qu'Android bloque d'office les statistiques de ML Kit. Les comptes (`V2_24` J) et le foyer (E) exigent Internet ; la permission est prévue par `V2_06` (« Internet + état du réseau ») et `V2_24` F.
- **Décision** :
  1. Permission `INTERNET` ajoutée ; **HTTPS seulement** : aucun trafic en clair (défaut d'Android), aucune configuration réseau qui le rouvrirait ; pas d'épinglage de certificat (`V2_24` F).
  2. Télémétrie de ML Kit **toujours neutralisée** par le retrait de ses 3 composants d'envoi (`datatransport`, DA-005) : ce retrait devient la protection principale.
  3. **Preuve par la mesure** : un test sur le téléphone vérifie que **0 octet** est envoyé ou reçu pendant la lecture d'un ticket (compteur réseau de l'application).
  4. Règle de DA-003 maintenue : toute permission ajoutée par une bibliothèque est examinée. Au lot S3-2, Credential Manager ajoutait `USE_FINGERPRINT` (ancienne permission d'empreinte, remplacée par `USE_BIOMETRIC`) : **retirée**.
- **Raisons** : besoin prévu et validé (V2_06) ; le retrait des composants d'envoi suffit à empêcher l'envoi des statistiques, et la mesure du trafic le prouve à chaque version au lieu de le supposer.
- **Alternatives écartées** : garder l'application sans Internet (impossible avec les comptes et le foyer) ; mettre les comptes dans une seconde application ou un processus séparé (complexité sans gain réel) ; épinglage de certificat (écarté par `V2_24` F).
- **Conséquences** (conditions fixées par l'utilisateur le 17/12) :
  - Le test « **0 octet envoyé pendant la lecture d'un ticket** » est **rejoué à chaque version** (`V2_24` D.3), comme le contrôle de l'APK.
  - **À faire avant la vraie application** : effacer la petite base de statistiques que ML Kit range **sur le téléphone** (`databases/com.google.android.datatransport.events`, jamais envoyée puisque les composants d'envoi sont retirés), puis vérifier qu'elle ne revient pas ou reste vide.
  - Le script `verifier-apk.ps1` autorise `INTERNET` et passe au rouge si le trafic en clair est autorisé ou si une configuration réseau apparaît.
- **Preuves** : contrôle de l'APK vert (permissions attendues seulement, pas de trafic en clair, aucun composant `datatransport`) ; tests Pixel « aucun envoi réseau pendant la lecture » et « composants d'envoi absents » verts avec la permission Internet ; 77 tests Pixel verts.
- **À revoir si** : une mise à jour de ML Kit ajoute d'autres composants d'envoi (le script et le test le détecteraient), ou si ML Kit est écarté au concours OCR (lot 6b).

## DA-013 — Session du compte chiffrée par une clé du Keystore réservée

- **Date** : 17/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 17/12, avec deux précisions, voir Décision 4 et 5) · **Origine** : spike S3, lot 2 (étiquette `s3-lot-2`).
- **Contexte** : `V2_24` J.7 : « jeton d'accès court + jeton de renouvellement chiffré (Keystore) ». Par défaut, supabase-kt range la session dans les préférences d'Android **en clair**. Le jeton d'accès se renouvelle en arrière-plan, parfois écran verrouillé ; le serveur refuse un ancien jeton de renouvellement.
- **Décision** :
  1. La session (jetons + heure d'expiration) est rangée dans un **fichier privé chiffré en AES-256-GCM** (même forme que les enveloppes du lot S1-3 : version, IV neuf, sceau), à la place du rangement par défaut de supabase-kt.
  2. Clé : **une clé du Keystore réservée à la session** (`finbud-session-v1`), dans StrongBox si possible sinon le TEE (DA-002), **sans empreinte ni déverrouillage exigés**, pour que le renouvellement en arrière-plan puisse ranger le nouveau jeton (un jeton non rangé ferait perdre la session).
  3. Fichier abîmé ou clé disparue (réinstallation) : session effacée, l'utilisateur se reconnecte.
  4. **Déconnexion (J.5) et suppression du compte (J.4)** : la session est **révoquée côté serveur**, le fichier est effacé **et la clé de session est détruite** dans le Keystore. Une copie éventuelle du fichier ne peut alors plus être ouverte.
  5. **Portée** : cette clé ne protège **que la session** (l'accès au compte en ligne), **jamais les données** : dépenses, photos et clés des foyers restent sous les clés des niveaux **Appareil et Coffre** (DA-001, DA-002, DA-008). Elle ne remplace pas l'ouverture quotidienne par code ou empreinte (J.1).
- **Raisons** : jetons illisibles hors du téléphone, même si le fichier est copié ; renouvellement fiable en arrière-plan ; aucune donnée personnelle exposée par cet assouplissement (la clé ne garde que la session).
- **Alternatives écartées** : préférences Android en clair (défaut de supabase-kt, contraire à J.7) ; clé exigeant l'empreinte ou le déverrouillage (renouvellement impossible écran verrouillé → session perdue) ; session dans la base SQLCipher (la base est fermée quand l'application est verrouillée) ; EncryptedSharedPreferences (bibliothèque abandonnée par Google).
- **Conséquences** : la suppression du compte (étape 3, J.4) devra passer par le même chemin (révocation, fichier, clé) ; la clé et le fichier ne font pas partie de la sauvegarde `.finbud` (on se reconnecte après une restauration).
- **Preuves** : 7 tests PC (session illisible dans le fichier, IV neuf, fichier abîmé, autre clé, déconnexion qui détruit la clé) ; 4 tests sur le vrai serveur (code à 6 chiffres, session retrouvée après redémarrage, renouvellement rangé chiffré, révocation à la déconnexion, mauvais code et code réutilisé refusés) ; 4 tests Pixel sur le vrai Keystore (clé dans la puce, sans empreinte, détruite à la déconnexion) ; test au doigt validé (8 points).
- **À revoir si** : plusieurs téléphones par compte (J.6 change), ou si Android propose un rangement de jetons protégé par le système.

---

## DA-014 — Protocole du foyer v1 : registre signé, listes closes, clés du téléphone enveloppées

- **Date** : 17/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 17/12 ; le choix des clés enveloppées avait été validé avant le lot) · **Origine** : spike S3, lot 3 (étiquette `s3-lot-3`).
- **Contexte** : `V2_24` E.5 demande un foyer chiffré de bout en bout avec des briques standard (X25519, HKDF, AES-256-GCM, Ed25519), une invitation à deux moitiés, des enveloppes versionnées « v1 », une nouvelle clé à chaque départ, et reconnaît le risque d'un protocole assemblé (« spécification écrite, cas de référence, spike dédié, revue indépendante »). Menace retenue : un **serveur malveillant** qui peut mentir sur tout ce qu'il renvoie.
- **Décision** : adopter la spécification `protocole/PROTOCOLE_FOYER_V1.md` du dépôt des spikes (copie dans `docs/`) :
  1. **Identité du téléphone** : deux paires de clés (X25519 pour recevoir, Ed25519 pour signer) **créées par le code**, les clés privées **enveloppées par une clé du Keystore** (AES-GCM, DA-002) dans la base chiffrée, et **incluses dans `.finbud`**. *Écart avec E.5 (« clé privée dans le Keystore ») : le Keystore ne connaît Curve25519 que depuis Android 13 et pas partout (minSdk 31), le Secure Enclave d'iPhone pas du tout, et une clé enfermée dans le Keystore ne pourrait pas aller dans `.finbud` (B.4).*
  2. **Invitation à deux moitiés** : lien `finbud://rejoindre#…` (jeton pour le serveur, qui n'en garde que l'empreinte ; secret jamais envoyé ; empreinte du cadenas de l'inviteur). La « signature du cadenas de l'invité par la moitié secrète » est une **preuve HMAC-SHA256** que vérifie le téléphone de l'inviteur.
  3. **Registre du foyer** : la liste des membres et de leurs cadenas est **signée par un membre et chaînée** version après version ; chaque téléphone vérifie chaque version à partir de la dernière acceptée. Le cadenas d'un proche vient toujours du registre, jamais directement du serveur.
  4. **Liste close au départ** : la version qui retire un membre contient la liste signée de ses dépenses (identifiant, version). Les restants acceptent exactement celles-là : le partant, qui garde l'ancienne clé, ne peut plus rien ajouter ni modifier, et tous les restants voient les mêmes dépenses.
  5. **Nouvelle clé de foyer** à chaque départ : créée par le signataire du retrait ; pour un départ volontaire, par le membre restant au plus petit identifiant (le partant ne doit pas la connaître).
  6. **Dépense** : chiffrée (clé tirée de la clé du foyer et de l'identifiant de la dépense) et signée par l'auteur ; l'en-tête signé recopie les colonnes visibles du serveur. Version qui augmente, pierre tombale définitive, ordre de livraison indifférent.
  7. Format binaire canonique, une étiquette par usage de signature, cas de référence `protocole/vecteurs-foyer-v1.json` à ne changer qu'avec une nouvelle version du protocole.
- **Raisons** : seul le registre signé empêche le serveur d'ajouter ou de retirer un membre en douce ; la liste close concilie « le partant ne peut plus écrire » et « aucune dépense légitime perdue » ; les clés enveloppées rendent possibles la sauvegarde `.finbud`, Android 12 et l'iPhone.
- **Alternatives écartées** : MLS (déjà écarté en E.5) ; clés privées dans le Keystore (voir 1) ; faire confiance à la table `membres` du serveur (le serveur pourrait ajouter un membre à lui) ; refuser toute dépense d'un ancien membre (un téléphone en retard perdrait des dépenses légitimes, soldes différents d'un téléphone à l'autre) ; accepter toute dépense signée par un ancien membre (il pourrait en fabriquer après son départ).
- **Conséquences** : au lot S3-4, ajouter au serveur une table du registre (une ligne par foyer et version, unique) ; les clés privées enveloppées entrent dans le format de sauvegarde (DA-009/DA-010, à prévoir à l'étape 3). Points ouverts (spécification §10) : le serveur peut encore cacher des données (refus de service) ; un nouvel arrivant lit l'historique depuis le dernier départ seulement (à trancher avec les écrans 8.1c) ; pas de confidentialité persistante au sein d'une même clé ; Android 12 à vérifier au lot S3-4 (repli BouncyCastle) ; **revue indépendante avant la vraie application (bloc F)**.
- **Preuves** : 6 tests contre les exemples officiels des normes (RFC 7748, 8032, 5869, 4231, FIPS 180) ; 7 tests de la vie d'un foyer avec un serveur honnête, sans aucune alerte ; **17 attaques d'un serveur malveillant, toutes détectées** ; 2 tests des cas de référence. Total PC : 179/179.
- **À revoir si** : la revue indépendante (bloc F) le demande, si l'historique complet doit être donné aux nouveaux arrivants, ou si plusieurs téléphones par compte (J.6) deviennent possibles.

---

## DA-015 — Foyer sur le vrai serveur : X25519 et Ed25519 par BouncyCastle, registre publié avec l'état des membres

- **Date** : 18/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 18/12) · **Origine** : spike S3, lot 4 (étiquette `s3-lot-4`).
- **Contexte** : la spécification du foyer (§10.6 et §10.7) laissait au lot S3-4 la table du registre sur le serveur et la vérification de X25519 / Ed25519 sur Android 12 (minSdk 31). Mesure faite sur l'émulateur Android 12 : le système n'offre que l'accord de clé X25519 (« XDH »), **sans création ni lecture de clé**, et **pas Ed25519** ; Android 17 (Pixel) offre les deux. DA-007 et le catalogue des versions réservaient jusqu'ici BouncyCastle à Argon2id.
- **Décision** :
  1. **X25519 et Ed25519 passent toujours par BouncyCastle** (1.87, déjà présent), sur Android **et** sur le PC, quelle que soit la version d'Android : une **instance** donnée directement à `cryptography-kotlin`, **sans l'inscrire** dans le système (sur Android, « BC » désigne une version réduite livrée avec le système, qu'il ne faut pas remplacer). SHA-256, HMAC, HKDF et AES-GCM restent ceux du système. iOS : CryptoKit (plus tard), mêmes cas de référence.
  2. **Table du registre** : une ligne par (foyer, version), **versions sans trou**, publiée par un membre actif en son nom, jamais modifiée ni effacée. Lecture par les membres invités et actifs ; un membre **parti** lit les versions publiées **jusqu'à son départ** (dont celle qui le retire), jamais les suivantes.
  3. **Publication et état des membres ensemble** : la fonction `publier_registre` publie la version et fait passer les entrants « invité → actif » et les partants « → parti » **en une seule opération**, avec les **droits de l'appelant** (toutes les règles d'accès s'appliquent). L'état des membres du serveur ne sert qu'aux règles d'accès ; les téléphones ne croient que le registre signé.
  4. **État du foyer sur le téléphone** (registres, clés des foyers, invitations en cours, dépenses) rangé **avec les clés privées du téléphone**, enveloppé par une clé du Keystore de **niveau Appareil** (téléphone déverrouillé). Spike : un fichier privé ; vraie application : la base chiffrée.
- **Raisons** :
  1. Un seul chemin de calcul, identique sur toutes les versions d'Android et sur le PC, testé partout (les cas de référence du lot S3-3 n'ont pas changé) ; pas de bascule « système ou BouncyCastle » selon le téléphone, qui doublerait les cas à tester. BouncyCastle fait ces calculs en Java pur, conçus pour durer le même temps quelle que soit la clé ; coût négligeable (quelques millisecondes par opération).
  2. Sans versions sans trou, un membre pourrait occuper une version lointaine ; avec la table unique, deux membres simultanés se départagent simplement (le second recommence).
  3. Un membre parti doit pouvoir constater qu'il est retiré, mais ne doit pas apprendre qui entre après lui.
  4. Une seule opération : jamais d'invité inscrit dans le registre mais encore bloqué par le serveur (ou l'inverse) après une coupure du réseau.
- **Alternatives écartées** : fournisseur du système quand il existe et BouncyCastle sinon (deux chemins, voir 1) ; inscrire BouncyCastle dans le système (conflit avec la version réduite d'Android) ; bibliothèque native (libsodium, déjà écartée en B.8) ; état des membres mis à jour par un second appel (incohérent après une coupure) ; fonction avec droits élevés pour la publication (il faudrait réécrire tous les contrôles à la main).
- **Conséquences** : le catalogue des versions mentionne BouncyCastle pour Argon2id **et** les courbes ; si `cryptography-kotlin` gagne un jour un calcul fiable de ces courbes sur Android 12, on pourra s'en passer (les cas de référence le vérifieront). Un membre actif peut encore occuper la version suivante du registre avec des octets invalides (refus de service par un membre, pas par le serveur) : à examiner à la revue (bloc F). Au lot S3-5 : voir si la synchronisation en arrière-plan doit lire l'état **écran verrouillé** (la clé de niveau Appareil l'interdit).
- **Preuves** : 5/5 sur l'émulateur Android 12 et 5/5 sur le Pixel (RFC 7748, RFC 8032, cadenas piégé, registre, enveloppes) ; 16 tests sur le vrai serveur dont un parcours de bout en bout à trois téléphones (registre concurrent refusé, membre parti qui ne lit que jusqu'à son départ, tiers refusé, contenu brut du serveur sans aucune trace des libellés ni des montants) ; 180 tests PC, 82 tests Pixel ; test au doigt Pixel + émulateur validé.
- **À revoir si** : la revue indépendante (bloc F) le demande ; plusieurs téléphones par compte (J.6) ; la synchronisation en arrière-plan exige une autre clé (lot S3-5).

---

## DA-016 — Réveil vide FCM : contenu constant, jetons visibles du seul serveur, copie sans clé écran verrouillé

- **Date** : 18/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 19/12, après le test au doigt) · **Origine** : spike S3, lot 5 (étiquette `s3-lot-5`).
- **Contexte** : `V2_24` E.1 : « réveil vide » FCM (méthode Signal), Firebase activé seulement pour les membres d'un foyer, filet de sécurité par la synchronisation à l'ouverture ; objectif du spike : réveil en **moins d'une minute**. DA-015 laissait ouverte la question de l'**écran verrouillé** : l'état du foyer et les clés privées du téléphone sont sous une clé de niveau Appareil, inutilisable tant que le téléphone est verrouillé.
- **Décision** :
  1. **Message constant** : chaque réveil est le même message de données `{"v":"1"}`, en priorité haute, durée de vie 1 h, regroupé (`collapse_key`) ; **ni foyer, ni auteur, ni montant**. Le téléphone réveillé va lui-même chercher les données chiffrées et les vérifie comme d'habitude. Tout autre message FCM est ignoré.
  2. **Envoi par le serveur** : après une écriture (dépense, registre, demande pour rejoindre), le téléphone appelle la fonction du serveur `reveil-foyer` **avec sa session**. La base décide qui réveiller (`jetons_a_reveiller`, avec les droits de l'appelant) : les **autres** membres invités ou actifs ; un membre parti prévient encore les autres **pendant 5 minutes** ; au plus **30 réveils par minute** et par compte. Seule la fonction connaît la clé du compte de service Firebase (`finbud-envoi-fcm`, un seul rôle : « Firebase Cloud Messaging API Admin »), rangée dans les secrets de Supabase. Journaux : des nombres seulement.
  3. **Jetons FCM** : un par compte (J.6), dans `jetons_notification` ; **chacun ne lit et ne change que le sien**, aucun téléphone ne voit le jeton d'un autre (seule la fonction, par la base). Effacé avec le compte.
  4. **Firebase seulement pour les membres d'un foyer** : aucun jeton automatique (`auto_init` désactivé) ; le jeton est demandé et publié quand le compte est membre ou invité d'un foyer, **effacé du serveur et de Firebase** quand il ne l'est plus et à la déconnexion (avant la révocation de la session). Seul Cloud Messaging est inclus (ni Analytics, ni Crashlytics) ; configuration lue dans `google-services.json` **sans le plugin google-services** ; canal de statistiques « datatransport » retiré comme pour ML Kit (DA-012) ; permission d'afficher des notifications retirée tant qu'aucune n'est affichée. Permissions : `com.google.android.c2dm.permission.RECEIVE` (recevoir FCM, « Notifications du foyer » de V2_06) et **`WAKE_LOCK`** (retirée au lot 4 par DA-003, **de nouveau gardée** : c'est le réglage d'origine de Firebase, qui ne garde le téléphone éveillé que le temps de traiter le message ; permission « normale », sans fenêtre).
  5. **Écran verrouillé** : le téléphone réveillé **ne déchiffre rien**. Il copie **en mémoire** ce que le serveur montre (registres signés, clés du foyer enveloppées pour lui, dépenses chiffrées) avec sa session (clé SESSION, DA-013) ; au **déverrouillage**, la synchronisation lit cette copie **une seule fois** et la vérifie comme le serveur (une copie trafiquée est refusée). Application fermée avant le déverrouillage : copie perdue, synchronisation à l'ouverture. La clé de niveau Appareil **n'est pas assouplie**.
  6. **Filet de sécurité** : synchronisation de tous les foyers à l'ouverture et à **chaque retour** dans l'application (téléphone déverrouillé), quel que soit le sort du réveil.
- **Raisons** : Google ne voit qu'un téléphone réveillé, jamais un contenu, un foyer ou un auteur ; un membre ne peut pas viser un téléphone hors de ses foyers ni vider la batterie des autres ; les données restent sous les clés existantes ; la copie économise le réseau au déverrouillage sans rien affaiblir (elle ne vaut pas plus que le serveur, supposé malveillant).
- **Alternatives écartées** : notification FCM avec contenu, même chiffré (métadonnées et taille visibles de Google, `V2_24` E.1) ; envoi direct de téléphone à téléphone (la clé du compte de service serait dans l'application) ; jetons des autres membres lisibles par les membres (un membre pourrait réveiller hors de l'application) ; clé de l'état du foyer utilisable écran verrouillé (affaiblit DA-014 / DA-015 pour un gain de quelques secondes) ; copie écrite sur le disque (métadonnées sur le téléphone hors de la base chiffrée) ; plugin google-services (ajoute d'office d'autres réglages de Firebase).
- **Conséquences** : un **nouveau service tiers** reçoit des métadonnées (jeton, heure des réveils) : à mentionner dans la politique de confidentialité (bloc RGPD) ; la vraie application affichera elle-même la notification (montants masqués écran verrouillé, `V2_24` E.1) et demandera alors la permission d'afficher des notifications ; à l'étape 3, la copie écran verrouillé passe dans le module `sync`. Si l'utilisateur **coupe les données en arrière-plan** de FinBud, le réveil arrive mais rien ne se télécharge en données mobiles (constaté au test) : seul le filet rattrape ; prévoir un message dans les écrans du foyer. L'utilité réelle de `WAKE_LOCK` reste à mesurer (essai sans elle, données en arrière-plan actives) ; si elle s'avère inutile, la retirer de nouveau.
- **Preuves** : 3 tests PC de la copie écran verrouillé (synchronisation sans réseau depuis la copie, copie trafiquée refusée, copie servie une seule fois) ; 6 tests sur le vrai serveur (chacun ne voit que son jeton, seul un membre obtient les jetons des autres, la fonction obtient l'accès Google et parle à FCM, membre parti pendant 5 min puis plus, limite de 30 par minute) ; 2 tests Pixel (configuration sans jeton automatique, jeton à la demande puis effacé) ; contrôle de l'APK vert ; totaux 183 PC, 22 serveur, 84 Pixel. **Test au doigt validé par l'utilisateur** (Pixel + émulateur Android 17) : réveil reçu en **0,02 à 1,6 s**, toujours en priorité haute ; écran allumé : synchronisé en 0,2 à 0,8 s ; **veille profonde** : copie de 2 foyers en 3,7 s, dépense présente au déverrouillage ; **application fermée** : redémarrée par FCM, dépense rangée en 5,8 s avant la réouverture ; après déconnexion : jeton effacé, aucun réveil ; aucune alerte du protocole.
- **À revoir si** : le délai dépasse une minute en usage réel (mise en veille d'Android, priorité abaissée par FCM) ; plusieurs téléphones par compte (J.6) ; une solution de réveil sans Google devient nécessaire (téléphones sans Google Play services).

---

## DA-017 — Arrondi des moitiés et répartition d'un montant

- **Date** : 21/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 21/12) · **Origine** : étape 3, lot 1 (module `core:money`).
- **Contexte** : `V2_24` C.3 fixe : centimes entiers, **arrondi au centime le plus proche, demi vers le haut** (10,005 → 10,01), **centime restant d'une répartition au payeur**. Deux cas ne sont pas précisés : (1) la moitié exacte d'un montant **négatif** (remboursement, solde à rendre) ; (2) ce que devient une part quand l'arrondi la ferait dépasser la part exacte (0,05 € à deux : 2,5 centimes chacun).
- **Décision** :
  1. **Une moitié exacte s'éloigne de zéro** : 10,005 → 10,01 et −10,005 → −10,01 (c'est la règle « HALF_UP » des calculs comptables).
  2. **Répartition** : chaque personne **autre que le payeur** doit sa part exacte, **centimes en trop retirés** (jamais un centime de plus que sa part) ; le **payeur prend le reste**. La somme des parts est toujours exactement le total. Exemples : 10,00 € en trois, payé par A → A 3,34 €, B 3,33 €, C 3,33 € ; 0,05 € à deux → l'autre doit 0,02 €, le payeur supporte 0,03 €.
- **Raisons** : un remboursement est exactement l'opposé de la dépense (pas d'écart d'un centime selon le signe) ; la personne qui n'a pas payé ne se voit jamais compter plus que sa part, ce qui est le sens de « centime restant au payeur ».
- **Alternatives écartées** : moitié toujours vers le nombre le plus grand (−10,005 → −10,00 : un remboursement et sa dépense ne s'annulent plus) ; arrondi « bancaire » vers le chiffre pair (non demandé, moins intuitif) ; arrondir chaque part au plus proche puis corriger sur le payeur (0,05 € à deux : l'autre devrait 0,03 €, plus que sa part).
- **Conséquences** : **vérifié avec `V2_13` le 21/12** : `V2_13` impose les centimes entiers et l'arrondi au centime le plus proche, sans préciser le cas négatif ni le partage du centime restant : aucune contradiction, cette fiche le complète. Les tests de l'étape 4 (exemple 690,68 € · 89,58 € · 45 %) la confirmeront ; en cas d'écart, `V2_13` l'emporte et une nouvelle fiche remplacera celle-ci.
- **Preuves** : 20 000 divisions tirées au hasard identiques au calcul de référence de Java (précision illimitée) ; 20 000 répartitions au hasard (1 à 6 personnes, montants positifs et négatifs) : somme toujours exacte, chaque part à moins d'un centime de l'exact et jamais au-dessus ; exemples du journal retrouvés (171,65 € ; 51,50 € ; 57,22 € par jour).

## DA-018 — Identifiant de l'application : `app.finbud`

- **Date** : 21/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 21/12) · **Origine** : étape 3, lot 1 (module `app-android`).
- **Contexte** : chaque application Android a un identifiant unique. **Une fois publiée sur Google Play, il ne peut plus jamais changer** (le changer = publier une autre application, sans les utilisateurs ni les avis). Il sert aussi à déclarer l'application chez Google (connexion Google, notifications) à l'étape 9. Les spikes utilisaient `app.finbud.spike`.
- **Décision** : identifiant **`app.finbud`** pour la version publiée ; la version de développement s'appelle **`app.finbud.dev`** (installable à côté de la version publiée sur le même téléphone, données séparées).
- **Raisons** : court, lisible, dans la continuité des spikes ; la convention « nom de domaine à l'envers » n'oblige pas à posséder le domaine `finbud.app` ; aucune autre application de Google Play ne peut utiliser le même identifiant (vérifié par la Play Console au premier envoi).
- **Alternatives écartées** : `com.finbud.app`, `fr.finbud` (rien de mieux, plus long) ; un identifiant au nom de la micro-entreprise (lierait l'application à une structure qui peut changer).
- **Conséquences** : à vérifier dans la Play Console au moment de créer la fiche (janvier 2027, point 39) : si l'identifiant est déjà pris, nouvelle fiche avant tout envoi. Les noms des paquets de code (`app.finbud.core.money`…) peuvent changer plus tard sans conséquence.
- **Preuves** : manifeste final vérifié pour les deux variantes ; application installée sous `app.finbud.dev`.

## DA-019 — detekt 2.0 (alpha) au lieu de la version stable 1.23

- **Date** : 21/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 21/12) · **Origine** : étape 3, lot 1.
- **Contexte** : `V2_24` C.9 et `V2_06` §9 prévoient detekt (analyse du code) à chaque envoi. La dernière version **stable**, 1.23.8, date du **21/02/2025** et a été construite pour Kotlin 2.0.21. Essayée sur le projet : elle **plante** dès le départ, car elle ne sait pas lire le numéro de version du Java 25 d'Android Studio (« 25.0.4.1 »). La version **2.0.0-alpha.8** (11/12/2026) a été construite avec **Kotlin 2.5.0**, exactement notre version.
- **Décision** : utiliser **detekt 2.0.0-alpha.8**, règles par défaut + réglages `config/detekt/detekt.yml` (chaque écart justifié), bloquant dans `check`. Passer à la 2.0.0 stable dès sa sortie.
- **Raisons** : seule version compatible avec notre Kotlin et notre Java ; elle lit la syntaxe Kotlin récente que la 1.23 ne connaît pas ; une version « alpha » d'un outil de **vérification** ne part pas dans l'application (aucun risque pour les utilisateurs).
- **Alternatives écartées** : detekt 1.23.8 lancé avec un Java 17 à part (un Java de plus à installer et tenir à jour, et un analyseur Kotlin 2.0 qui comprend mal le code Kotlin 2.5) ; se passer de detekt (perte d'une protection prévue par `V2_06`).
- **Conséquences** : entre deux versions alpha, des noms de règles ou de réglages peuvent changer : chaque montée de version passe par une branche et une CI verte. Les règles maison ne sont **pas** écrites comme règles detekt (voir DA-020).
- **Preuves** : detekt vert sur tout le projet ; un « nombre magique » glissé volontairement dans le noyau est détecté et fait échouer la construction.

## DA-020 — Contrôles maison en tâches Gradle testées

- **Date** : 21/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 21/12) · **Origine** : étape 3, lot 1 (dossier `build-logic`).
- **Contexte** : `V2_24` C.1 veut des couches « impossibles à compiler » si on les mélange, C.3 une règle **bloquante** « aucun nombre à virgule pour l'argent », et DA-003 / DA-012 un contrôle des permissions à chaque construction. Dans les spikes, ce dernier contrôle était un script PowerShell (`verifier-apk.ps1`), qui **ne tourne pas** dans la CI GitHub (Linux).
- **Décision** : trois contrôles écrits en Kotlin dans `build-logic`, **chacun avec ses tests**, reliés à `./gradlew check` (identiques sur le PC et dans la CI) :
  1. **Couches** (`CouchesFinBud`) : toute dépendance interdite entre modules arrête la construction avec un message en français.
  2. **Argent sans virgule** (`verifierArgentSansVirgule`, modules du noyau) : refuse `Double`, `Float`, `toDouble()`, `1.5`, `2f`, `1e3`…, hors commentaires et textes.
  3. **Manifeste final** (`verifierManifesteDebug` / `Release`) : Android 12 minimum, cible 37, **seulement les permissions de `app-android/permissions-autorisees.txt`** (chacune justifiée), sauvegarde d'Android coupée, règles d'extraction présentes, aucun trafic en clair.
- **Raisons** : fonctionne partout (Windows et Linux) ; le manifeste contrôlé est celui qui part réellement dans l'APK, bibliothèques comprises ; une règle detekt maison dépendrait d'une API encore en alpha (DA-019).
- **Alternatives écartées** : garder le script PowerShell (Windows seulement) ; règles detekt maison (à réécrire à chaque alpha) ; outil tiers de règles d'architecture (une dépendance de plus).
- **Limites** : la règle « argent » lit le texte du code : un nombre à virgule obtenu sans être écrit (résultat d'une fonction d'une autre bibliothèque) lui échappe ; les tests et la revue la complètent. Les tailles de l'APK seront mesurées à part.
- **Preuves** : 23 tests des contrôles ; 7 fautes glissées volontairement, toutes détectées (nombre à virgule, dépendance noyau → données, permission `READ_CONTACTS`, `allowBackup="true"`, nombre magique, couverture à 85 %, mise en forme).

## DA-021 — Jetons du design system : une seule source JSON, code généré, contrastes vérifiés

- **Date** : 30/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : étape 3, lot 2 (module `designsystem`).
- **Contexte** : `V2_03` v4 définit les couleurs, textes, rayons et tailles de FinBud, en **4 modes** (Clair, Sombre, et leur version daltonien, US-PAR-10). Le lot demande une **source unique**, et `V2_03` §2 des contrastes **AA** (4,5:1 pour le texte, 3:1 pour les graphismes). Recopier les valeurs à la main dans le code, c'est risquer qu'une couleur change à un endroit et pas à l'autre, et qu'un contraste devienne insuffisant sans que personne ne le voie.
- **Décision** :
  1. Tous les jetons dans **un seul fichier** : `designsystem/jetons/jetons-finbud.json` (34 couleurs avec leur rôle, surcharges daltonien d'Okabe et Ito, 16 styles de texte, 5 rayons, 15 tailles).
  2. Le même fichier liste les **exigences de contraste** (34 paires « devant / derrière / minimum / usage »).
  3. La tâche Gradle `genererJetons` (dans `build-logic`, testée) **calcule les 136 contrastes** (34 × 4 modes) selon la formule WCAG ; **un seul échec arrête la construction** avec la liste des paires fautives ; sinon elle écrit le code Kotlin (`JetonsFinBud.kt`) et un rapport (`designsystem/build/rapports/contrastes.txt`).
  4. Le code des écrans n'utilise que ce code généré (`FinBud.couleurs.texte`…), jamais une couleur écrite à la main.
- **Raisons** : impossible d'oublier un mode ou de livrer un contraste insuffisant ; le rapport sert de preuve d'accessibilité ; le JSON se relit facilement et pourra alimenter plus tard d'autres outils (iOS, site).
- **Alternatives écartées** : couleurs écrites directement en Kotlin (aucun contrôle de contraste) ; outil tiers de jetons, Style Dictionary par exemple (Node.js à installer, pour un besoin simple) ; contrôle de contraste dans un test seulement (on peut lancer `assembleDebug` sans les tests, alors que le code généré, lui, est indispensable à la construction).
- **Conséquences** : changer une couleur = changer le JSON, puis réenregistrer les captures (DA-023). Le ratio affiché est **tronqué** (4,49 n'est jamais arrondi à 4,5). La couleur de démarrage de la fenêtre (`app-android/src/main/res/values*/couleurs.xml`) est une copie, contrôlée par un test.
- **Preuves** : 136 contrastes conformes ; 9 tests de la tâche (valeurs WCAG de référence, 4 modes, troncature, couleurs transparentes refusées) ; faute volontaire : `texte2` passé à `#A8A29E` → construction arrêtée, 6 contrastes en échec (2,20:1 à 2,52:1) nommés dans le message.

## DA-022 — Police Inter 4.1 variable embarquée, chiffres tabulaires partout

- **Date** : 30/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : étape 3, lot 2.
- **Contexte** : `V2_03` §3 choisit **Inter** et des chiffres de même largeur pour les montants. Le lot demande la police **dans l'application**, sans téléchargement à l'exécution (aucune connexion vers Google Fonts : privacy-first).
- **Décision** : intégrer **un seul fichier**, la version « variable » d'Inter 4.1 (`inter_variable.ttf`, 880 Ko, toutes les graisses de 100 à 900), téléchargée depuis le dépôt officiel, empreinte notée dans `designsystem/POLICE_INTER.md`, licence OFL jointe. L'option **`tnum`** (chiffres tabulaires) est activée sur **tous** les styles de texte, pas seulement sur ceux des montants.
- **Raisons** : un fichier variable pèse moins que 5 fichiers séparés (400, 500, 700, 800…) ; `tnum` partout évite d'oublier un montant écrit dans un texte ordinaire (« Soit 89,58 € / jour ») ; Inter est sous licence OFL, compatible avec une application payante.
- **Alternatives écartées** : polices téléchargeables de Google (connexion à Google au premier lancement) ; 5 fichiers statiques (plus lourd) ; `tnum` seulement sur les styles « montant » (risque d'oubli, sans gain visible pour le texte courant).
- **Conséquences** : l'APK grossit d'environ 880 Ko ; l'écran « Licences » des Réglages devra afficher la licence OFL ; une mise à jour de la police suit la procédure de `POLICE_INTER.md`.
- **Preuves** : `TypographieTest` : « 1 111,11 € », « 8 888,88 € » et « 0 000,00 € » ont exactement la même largeur dans 6 styles, et des largeurs différentes sans `tnum` (preuve que le test sait échouer) ; planche de 24 captures relue.

## DA-023 — Captures de référence : Roborazzi sur Robolectric, images dans Git

- **Date** : 30/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : étape 3, lot 2.
- **Contexte** : le lot demande des captures de chaque composant dans les 4 modes, à 360 et 412 dp, avec le texte grossi de ×1 à ×2, et qu'un changement involontaire d'apparence soit détecté. `V2_24` C.8 prévoit Roborazzi.
- **Décision** :
  1. **Roborazzi 1.85** sur **Robolectric 4.18** (un faux Android qui tourne sur le PC et dans la CI, rendu graphique réel « NATIVE », Android 16 / SDK 36), dans les tests `androidHostTest` du module `designsystem`.
  2. 10 planches × 24 configurations (4 modes × 2 largeurs × 3 tailles de texte) = **240 images de référence**, rangées dans `designsystem/captures-de-reference/` **et suivies par Git** (7,7 Mo).
  3. Par défaut (`./gradlew check`), chaque capture est **comparée** à sa référence : plus de **0,1 %** de pixels différents = test rouge, avec une image de comparaison dans `build/outputs/roborazzi/`. Les références ne se réécrivent qu'à la demande : `-Pfinbud.captures=enregistrer`, puis relecture humaine avant commit.
  4. Dans le même dossier de tests : un **test des cibles tactiles** (tout élément touchable mesure au moins 48 × 48 dp **dessinés**) et des **tests de sens sans couleur** (zone de santé écrite et lue par TalkBack, état « sélectionné », « activé », signe + des revenus, badge lu avec la cloche).
- **Raisons** : aucun téléphone ni émulateur nécessaire, donc rapide et identique dans la CI ; les images dans Git montrent chaque changement d'apparence dans la demande de fusion ; le seuil de 0,1 % absorbe les infimes écarts d'anticrénelage sans laisser passer un bouton d'un dp de moins (vu dans les fautes volontaires).
- **Alternatives écartées** : Paparazzi (moins à jour avec Compose Multiplatform) ; captures sur un émulateur dans la CI (lent, instable) ; images hors de Git (pas de trace de ce qui a changé) ; seuil zéro (faux échecs).
- **Conséquences** : un changement voulu d'apparence = réenregistrer les captures, les relire, les committer avec le code. **Risque à surveiller** : les références sont enregistrées sous Windows ; si la CI Linux trouve des écarts de rendu, on les enregistrera depuis la CI (nouvelle fiche si besoin). Le test des cibles mesure la taille **dessinée** et non la zone de toucher : Compose agrandit d'office celle-ci à 48 dp, ce qui rendait la première version du test incapable d'échouer.
- **Preuves** : 18 tests verts (3 typographie, 9 planches, 6 accessibilité) ; fautes volontaires : bouton rond à 47 dp → capture « boutons » rouge et test des cibles rouge (« Retour : 47 × 47 dp, Notifications : 47 × 47 dp ») ; mot « Santé : Sereine » retiré → 3 tests rouges.

## DA-024 — Navigation : modules `:feature:navigation` et `:feature:profil`, pile maison et règles du retour en fonction pure

- **Date** : 31/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : étape 3, lot 3.
- **Contexte** : `V2_24` impose Navigation 3. Le journal fixe des règles de retour précises (A7, A8, A9 ; US-NAV-06) : tout ce qui s'ouvre depuis l'accueil y revient ; ailleurs, écran précédent ; les onglets repartent de zéro ; quelques « fils d'Ariane » (calendrier → détail, foyers → dépenses communes → solde, tout ce qui s'ouvre depuis les notifications…). La règle des couches interdit à une rubrique de dépendre d'une autre.
- **Décision** :
  1. Deux rubriques : `:feature:navigation` (coque : onglets, Scan, menu ☰, écrans vides titrés) et `:feature:profil` (6.1 et 6.13). Nouvelle règle de construction `finbud.rubrique` (Compose, ressources fr/en, captures, contrôle « textes traduits »).
  2. Les écrans connus sont une liste fermée (`Destination`, avec le numéro V2_02). La **pile** est une donnée immuable à nous (`PileNavigation`), gardée en texte lors d'une rotation ou d'un changement de langue (pas de kotlinx-serialization à ajouter).
  3. Les **règles du retour** sont une **fonction pure** (`ReglesRetour.retour`) testée sans téléphone, scénario par scénario.
  4. Navigation 3 (`NavDisplay`, version multiplateforme JetBrains 1.2.0) ne fait qu'**afficher** : on lui donne « l'écran où ramène le retour, puis l'écran courant ». Ainsi le **geste retour prédictif** d'Android montre le vrai écran d'arrivée.
  5. `app-android` assemble : il dessine les écrans de `:feature:profil` dans la coque. Une rubrique ne connaît jamais l'autre.
  6. Les outils de captures sont partagés par un dossier commun (`designsystem/src/outilsCaptures`) ajouté aux tests, sans dépendance entre modules.
- **Raisons** : les règles A7–A9 ne sont pas une simple pile « dernier entré, premier sorti » ; une fonction pure les rend lisibles et vérifiables en 14 scénarios ; la pile reste petite et prévisible.
- **Alternatives écartées** : la pile toute faite de Navigation 3 (`rememberNavBackStack`, sérialisation obligatoire, règles A7 à recoder autour) ; un module par écran dès maintenant (trop tôt) ; navigation dans `app-android` seulement (non testable sans téléphone).
- **Conséquences** : chaque nouvel écran = une ligne dans `Destination` + son titre fr/en ; un nouveau fil d'Ariane = une ligne dans `ReglesRetour` + un test. La barre d'onglets reste visible sur les sous-écrans (maquette F12) sauf sur le viseur du Scan ; la flèche ← est présente partout sauf sur l'accueil (maquette F1).
- **Preuves** : 14 tests des règles ; 2 tests au doigt simulé (menu, onglets, Scan, ←) ; 21 captures ; faute volontaire : règle « depuis l'accueil, retour à l'accueil » retirée → 2 tests rouges ; dépendance `:feature:profil` → `:data:settings` → construction refusée.

## DA-025 — Réglages d'affichage dans DataStore (non chiffré) en attendant la base chiffrée

- **Date** : 31/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : étape 3, lot 3.
- **Contexte** : 6.13 doit garder le **thème** (Clair · Sombre · Automatique, A39) et le **mode daltonien** (US-PAR-10). La base chiffrée n'arrive qu'au lot 4, et le thème doit être connu **avant** le déverrouillage (écran d'accueil, fenêtre de démarrage).
- **Décision** : un petit fichier de réglages **DataStore Preferences 1.3.0** (`files/datastore/reglages-affichage.preferences_pb`), dans `:data:settings`, derrière l'interface `DepotReglages` de `:core:model`. Un seul dépôt pour l'application (Metro, `@SingleIn`). Valeur inconnue ou fichier abîmé → réglages par défaut. Lu une fois avant le premier affichage (quelques millisecondes) pour éviter un éclair dans le mauvais thème.
- **Raisons** : thème et mode daltonien ne sont pas des données personnelles sensibles ; ils doivent être lisibles sans clé ; DataStore est la solution officielle d'Android, multiplateforme, sûre à l'écriture.
- **Alternatives écartées** : `SharedPreferences` (ancienne API, écritures non sûres) ; attendre la base chiffrée (thème inconnu avant le déverrouillage).
- **Conséquences** : la sauvegarde `.finbud` devra inclure ces réglages (US-PAR-10, plus tard). `allowBackup=false` reste en place : rien ne part vers le nuage d'Android. Aucune permission ajoutée.
- **Preuves** : 4 tests (défauts, enregistrer puis relire, valeur inconnue, fichier abîmé) ; contrôle du manifeste vert.

## DA-026 — Langue de l'application par AppCompat, synchronisée avec Android 13 et plus

- **Date** : 31/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : étape 3, lot 3.
- **Contexte** : A47 : Français / English ; par défaut la langue du téléphone si elle est prise en charge, sinon le français ; en anglais toute l'application bascule. FinBud démarre à **Android 12** (API 31) ; le réglage « Langue de l'application » d'Android n'existe qu'à partir d'**Android 13**.
- **Décision** : `AppCompatDelegate.setApplicationLocales` (AppCompat 1.8.0), derrière l'interface `ServiceLangue`. Sur Android 13 et plus, c'est le réglage du système (le même que dans Paramètres > Applis > FinBud > Langue, grâce à `locales_config.xml`) ; sur Android 12, AppCompat l'enregistre lui-même (`autoStoreLocales`). En conséquence, l'écran devient `AppCompatActivity` et le thème de la fenêtre passe sur une base AppCompat. Les textes par défaut (`values`) sont en français, donc une langue non prise en charge donne le français.
- **Raisons** : un seul code pour Android 12 et 13+ ; aucun fichier de réglage maison pour la langue ; le choix fait dans Android et celui fait dans 6.13 sont toujours le même.
- **Alternatives écartées** : `LocaleManager` seul (Android 13+, rien pour Android 12) ; langue gardée dans DataStore et appliquée à la main (désynchronisée du réglage d'Android, code fragile).
- **Conséquences** : changer de langue recrée l'écran ; la page ouverte est gardée (pile sauvegardée, DA-024). AppCompat alourdit un peu l'APK (en partie retiré par R8 dans la version publiée). Aucune permission ajoutée.
- **Preuves** : 4 tests (lecture et écriture des langues, thème) ; captures en anglais de la coque, du Profil et des Paramètres ; contrôle « textes traduits » : une traduction anglaise retirée → construction arrêtée avec le nom du texte.

## DA-027 — Clé Appareil : enveloppe version 1, clé du Keystore StrongBox puis TEE, rangement sans sauvegarde

- **Date** : 31/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : étape 3, lot 4.
- **Contexte** : V2_24 B.2 et DA-002 : la base est chiffrée par une clé de 256 bits tirée au hasard, emballée par une clé du Keystore utilisable seulement téléphone déverrouillé. Le format de l'enveloppe du spike (62 octets) était « à reprendre ou versionner à l'étape 3 ».
- **Décision** :
  - module `:data:crypto`, interface `TrousseauAppareil` (créer, ouvrir, effacer), réalisée sur Android par `TrousseauKeystore` ;
  - clé du Keystore AES-256-GCM `finbud.appareil` : demandée d'abord dans la puce **StrongBox**, sinon dans la zone sécurisée du processeur (**TEE**) ; une clé seulement **logicielle est détruite aussitôt et refusée** ; `setUnlockedDeviceRequired(true)`, aucun geste demandé (le niveau Coffre et l'empreinte viennent au lot 5) ;
  - **format d'enveloppe version 1**, figé : `[version = 1][taille du numéro unique = 12][numéro unique, 12 octets][clé chiffrée + sceau GCM de 16 octets]`, soit 62 octets. Tout autre numéro de version ou toute autre taille est **refusé**, jamais deviné ; un futur format prendra le numéro 2 et saura relire le 1 ;
  - enveloppe rangée dans le dossier privé « sans sauvegarde » d'Android (`noBackupFilesDir/cles/finbud-enveloppe-appareil.bin`), écrite à côté puis renommée d'un coup ;
  - une clé de base existante n'est **jamais remplacée** (refus explicite) ; crypto-effacement = clé du Keystore détruite, puis enveloppe supprimée.
- **Raisons** : reprend le format mesuré au spike (ouverture en 32 ms sur le Pixel) en lui donnant un numéro de version contrôlé ; « sans sauvegarde » ajoute une protection à `allowBackup=false` ; refuser une clé logicielle suit DA-002.
- **Alternatives écartées** : Jetpack Security / EncryptedFile (abandonné par Google) ; clé de base dérivée d'un code (c'est le niveau Coffre, lot 5) ; format sans numéro de version (impossible à faire évoluer).
- **Conséquences** : un téléphone sans Keystore matériel ne peut pas ouvrir FinBud (écran d'explication, rien n'est effacé). Aucune permission ajoutée.
- **Preuves** : 4 tests du format sur le PC (62 octets, version et tailles inconnues refusées, enveloppe coupée) ; 9 tests sur le Pixel (clé relue à l'identique, jamais en clair sur le disque, 1 bit modifié → refus, enveloppe coupée → refus, clé matérielle et téléphone déverrouillé exigés, crypto-effacement, clé existante jamais remplacée).

## DA-028 — Base chiffrée : schéma version 1 minimal, ouverture au lancement sans jamais rien effacer

- **Date** : 31/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : étape 3, lot 4.
- **Contexte** : V2_24 B.1 (Room 3.0.3 + sqlcipher-android 4.21.0) et B.3 / DA-011 (migrations). Un schéma publié ne change plus jamais. Recommandation acceptée par l'utilisateur le 31/12 : version 1 minimale ; écran « Réessayer » sans effacement ; règles R8 vérifiées par la construction de la version publiée.
- **Décision** :
  - module `:data:database` ; **version 1** = une seule table technique `infos_base` (une ligne : date de création, version à la création). Les vraies tables arriveront avec leurs écrans, chacune par une migration écrite à la main ;
  - schéma exporté dans Git (`data/database/schemas/…/1.json`) ; aucune migration destructive ;
  - pilote **SQLCipher** avec la clé passée en « clé brute » (`x'…'`, pas de renforcement inutile) ; sur le PC, les tests utilisent un SQLite ordinaire (le chiffrement se teste sur le Pixel) ;
  - **mise à niveau protégée** (`MiseANiveau`) : version lue avant Room ; version plus récente → refus sans toucher au fichier ; version plus ancienne → **place libre vérifiée** (2 × taille de la base + 8 Mio), copie de sécurité, migrations, copie supprimée en cas de succès et **remise en place** en cas d'échec ; une copie restée d'une mise à niveau interrompue est remise en place au démarrage suivant ;
  - **ouverture au lancement** derrière l'interface `ServiceBase` de `:core:model` : premier lancement → clé puis base créées ; ensuite → clé sortie de son enveloppe, base ouverte hors du fil de l'écran. En cas de problème, un écran explique la cause (5 cas, français et anglais) et propose **seulement « Réessayer »** ; une base présente sans clé lisible n'est **jamais** remplacée par une base neuve ;
  - R8 : SQLCipher et Room apportent leurs propres règles ; aucune règle maison.
- **Raisons** : figer le moins possible avant d'avoir les écrans ; ne jamais perdre de données par un automatisme ; garder la logique de mise à niveau testable sur le PC.
- **Alternatives écartées** : créer dès maintenant les tables des dépenses (forme figée trop tôt) ; proposer d'effacer et repartir à zéro (prévu plus tard, point 72, avec confirmation) ; ouvrir la base de façon bloquante avant le premier affichage.
- **Conséquences** : version publiée de 10,6 Mio, dont 7,4 Mio de SQLCipher pour 4 architectures de processeur (Google Play n'envoie que la bonne, environ 2 Mio) ; le point « taille de l'APK » reste prévu en fin d'étape 3. Aucune permission ajoutée.
- **Preuves** : 10 tests sur le PC (base neuve, réouverture, schéma exporté, version future refusée intacte, migration réussie, **migration en panne remise comme avant**, place insuffisante, reprise après interruption) ; 7 tests sur le Pixel (fichier illisible comme SQLite ordinaire, mauvaise clé refusée, réouverture et durée, premier lancement puis relance, clé disparue → rien d'effacé, version future refusée, migration en panne sur base chiffrée) ; faute volontaire : remise en place retirée → le test de la migration en panne échoue.

## DA-029 — Niveau Coffre et empreinte dans l'application : trois enveloppes, formats version 1, ordre sûr

- **Date** : 31/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : étape 3, lot 5.
- **Contexte** : V2_24 B.2, DA-001 (fenêtre d'empreinte d'Android), DA-007 (Argon2id), DA-008 (double enveloppe, essais limités). Les formats du spike étaient « à reprendre ou versionner à l'étape 3 ». Recommandations acceptées par l'utilisateur le 31/12 : empreinte réelle testée au doigt au lot 6 (pas d'écran de test jetable) ; heure du téléphone pour l'attente comme dans DA-008 (horloge qui ne recule pas : lot 6) ; cryptography-kotlin pour l'enveloppe intérieure, en code commun.
- **Décision** :
  - **trois enveloppes possibles de la même clé de base**, dans `noBackupFilesDir/cles` : Appareil (DA-027), **code** (`finbud-enveloppe-code.bin`), **empreinte** (`finbud-enveloppe-empreinte.bin`) ; classe `Trousseau` qui garantit l'ordre ;
  - **enveloppe du code** : intérieure au **format version 1 figé** de 83 octets (`[version][mémoire Kio ×4][t][p][sel 16][numéro unique 12][clé chiffrée + sceau 32 + 16]`, en-tête scellé), AES-256-GCM par **cryptography-kotlin 0.6.0** (code commun, prêt pour iOS), clé tirée du code par **Argon2id BouncyCastle 1.87** (64 Mio, t=3, p=1 ; réglages enregistrés, plafonds vérifiés **avant** tout calcul) ; extérieure = enveloppe version 1 de DA-027, clé du Keystore `finbud.coffre` (StrongBox puis TEE) ;
  - **ordre sûr** : activation → enveloppe du code écrite **puis** niveau Appareil supprimé ; désactivation (code exigé) → niveau Appareil recréé **puis** code et empreinte supprimés ; changement (ancien code exigé, compte comme un essai) → clé du Keystore et sel neufs ; une enveloppe Appareil restée après une coupure est supprimée au premier bon code (le code fait foi) ;
  - **essais** : règle de DA-008 inchangée (5 libres, puis 30 s à 1 h ; compteur enregistré avant le calcul ; compteur absent ou abîmé → 1 h ; code de forme impossible compté) ;
  - **empreinte** : clé du Keystore `finbud.empreinte`, empreinte « forte » à **chaque** usage, détruite par l'ajout d'une empreinte au téléphone (FinBud redemande alors le code) ; n'existe qu'en plus du code ; fenêtre d'Android sans `androidx.biometric`, textes fournis par l'application (français et anglais), bouton « Utiliser mon code » ; permission `USE_BIOMETRIC` ajoutée à la liste ;
  - le code circule en tableaux effacés après usage, jamais en `String` ;
  - messages de certificats de BouncyCastle (108 Ko) **retirés de l'APK**.
- **Raisons** : reprend les mécanismes prouvés aux spikes S1 et S2 en leur donnant des formats versionnés et un ordre vérifié par des tests ; garde le chiffrement commun prêt pour iOS.
- **Alternatives écartées** : `androidx.biometric` (DA-001) ; chiffrement de l'enveloppe intérieure par JCA seul (code propre à Android) ; écran de test jetable pour l'empreinte (refusé par A52).
- **Conséquences** : code oublié sans sauvegarde = données perdues (avertissement à l'activation, écran 6.3 au lot 6) ; la fenêtre d'empreinte est créée avec le contexte de l'application, à confirmer au doigt au lot 6 ; cryptography-kotlin dans la version publiée à essayer sur le téléphone en fin d'étape 3.
- **Preuves** : 15 tests sur le PC (exemples officiels RFC 9106 et implémentation de référence, enveloppe du code, règle des essais) ; 17 nouveaux tests sur le Pixel, tous verts (activation, 5 essais puis attente, bon code refusé pendant l'attente, compteur effacé → 1 h, sans la clé du Keystore même le bon code échoue, enveloppe modifiée refusée, changement, désactivation, activation interrompue, règles de la clé d'empreinte et refus sans doigt, Argon2id identique au PC) ; mesures sur le Pixel : **activation 1,3 s, ouverture 1,1 s**, clé du code dans la **StrongBox** ; faute volontaire : contrôle des réglages affaiblis retiré → test rouge.

## DA-030 — Base verrouillée au lancement, services de sécurité, clé gardée en mémoire tant que la base est ouverte

- **Date** : 31/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : étape 3, lot 5.
- **Contexte** : avec le code activé, la base ne peut plus s'ouvrir seule au lancement. Les écrans 6.3 (Sécurité) et 6.3b (déverrouillage) arrivent au lot 6 et ne doivent voir ni la clé ni les fichiers.
- **Décision** :
  - nouvel état **`EtatBase.Verrouillee(empreinte)`** dans `:core:model` ; `ServiceBase` gagne « déverrouiller avec le code » et « déverrouiller avec l'empreinte » ;
  - nouvelle interface **`ServiceSecurite`** (activer, changer, désactiver le code ; activer, désactiver l'empreinte), réalisée par `ServiceSecuriteAndroid` ; résultats simples pour les écrans (`ResultatCode` : juste, faux avec nombre d'échecs et attente, attendre, impossible ; `ResultatEmpreinte`) ;
  - une **`SessionBase`** unique (Metro) garde la base ouverte et **sa clé en mémoire tant que la base est ouverte** (nécessaire pour activer le code ou l'empreinte) ; le verrouillage après un délai effacera cette clé au lot 6 ;
  - Argon2id (≈ 1 s) calculé hors du fil de l'écran ;
  - au lot 5, l'état « verrouillée » affiche l'écran de lancement : il ne peut pas apparaître, le code ne pouvant pas encore être activé depuis l'interface.
- **Raisons** : les écrans du lot 6 n'auront qu'à appeler ces deux interfaces ; tout le reste est déjà testé sur le Pixel.
- **Alternatives écartées** : relire la clé dans le trousseau à chaque activation (impossible au niveau Coffre sans redemander le code) ; donner aux écrans l'accès au trousseau (contraire aux couches).
- **Conséquences** : la clé de la base est en mémoire pendant l'utilisation (déjà le cas de toute base ouverte) ; son effacement au verrouillage est à faire au lot 6.
- **Preuves** : 5 tests sur le Pixel (code activé → verrouillée au lancement suivant, mauvais code puis bon code, chiffres saisis effacés, code de mauvaise forme ou base fermée refusés, désactivation, changement, empreinte indisponible sans capteur ni code).

## DA-031 — Verrouillage après un délai : clé effacée de la mémoire, délai mesuré par l'horloge qui ne recule jamais

- **Date** : 31/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : étape 3, lot 6.
- **Contexte** : V2_24 B.2 (« verrouillage immédiat / 1 / 5 / 15 min : clé effacée de la mémoire après le délai »), écran 6.3 (maquette F10, délai « 1 min » sélectionné par défaut), DA-030 (clé gardée en mémoire tant que la base est ouverte).
- **Décision** :
  - `ServiceBase` expose son **état en continu** (`etat`, flux) et gagne **`verrouiller()`** : base fermée, **clé de la base et sa forme hexadécimale donnée à SQLCipher mises à zéro** (pas seulement oubliées) ; l'état passe à « verrouillée » et la coque affiche 6.3b ; sans effet au niveau Appareil (pas de code) ;
  - la forme `x'…'` de la clé est maintenant écrite **directement en octets** (plus de `String` intermédiaire, impossible à effacer) ;
  - **`MinuterieVerrouillage`** (code commun) : au départ de FinBud (`onStop` de l'écran, sauf rotation ou changement de langue), une minuterie verrouille au bout du délai, même si l'utilisateur ne revient pas ; au retour (`onStart`), le temps passé dehors est mesuré avec **l'horloge depuis l'allumage** (`elapsedRealtime`, sommeil compris) : délai dépassé → verrouillage **avant le premier affichage** ;
  - délai choisi dans 6.3 : **Immédiatement, 1 min (défaut), 5 min, 15 min** ; gardé avec « Masquer les montants à l'ouverture » (défaut : oui) dans le petit fichier de réglages d'Android (DA-025) : ce ne sont pas des données personnelles et le délai doit se lire sans la base ;
  - après le déverrouillage, retour à l'accueil (maquette L1) : la pile des écrans est oubliée.
- **Raisons** : la minuterie seule peut prendre du retard quand le téléphone dort ; la mesure au retour seule laisserait la clé en mémoire indéfiniment en arrière-plan ; les deux ensemble couvrent les deux cas.
- **Alternatives écartées** : `ProcessLifecycleOwner` (une bibliothèque de plus pour une seule activité) ; heure affichée du téléphone (réglable) ; délai rangé dans la base (illisible quand elle est verrouillée).
- **Conséquences** : SQLCipher garde ses propres copies internes de la clé tant que la connexion est ouverte : elles disparaissent à la fermeture, mais FinBud ne peut pas les mettre à zéro lui-même. L'aperçu de FinBud dans les applications récentes reste visible tant que les captures d'écran ne sont pas bloquées (réglage de 6.14, lot ultérieur).
- **Preuves** : 6 tests sur le PC, verts (immédiatement, minuterie sans retour, retour avant le délai, téléphone endormi, retour sans départ, deux départs). Sur le Pixel, verts : verrouillage → base fermée, clé et forme hexadécimale à zéro, déverrouillage ; tests au doigt de l'utilisateur réussis (délai immédiat et 1 min, changement de langue sans verrouillage).

## DA-032 — Essais du code : horloge qui ne recule jamais (compteur version 2)

- **Date** : 31/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : étape 3, lot 6 (point 72).
- **Contexte** : DA-008 et DA-029 comptaient l'attente avec l'heure affichée du téléphone : la reculer ne donnait rien, mais l'**avancer** supprimait l'attente.
- **Décision** :
  - chaque échec est noté avec **trois valeurs** : heure affichée, **temps depuis l'allumage** (`elapsedRealtime`, non réglable) et **numéro d'allumage** (`Settings.Global.BOOT_COUNT`, lisible sans permission) ; compteur au format `v2;échecs;heure;allumage;temps` ;
  - **même allumage** : seul le temps depuis l'allumage compte (changer l'heure ne change rien) ;
  - **après un redémarrage** : on retient le plus petit des deux temps (heure affichée, temps depuis l'allumage), puis le compteur est **ramené sur l'allumage en cours** sans perdre le temps écoulé ; numéro d'allumage illisible : les deux horloges doivent être d'accord ;
  - un compteur version 1 (lot 5) est lu comme datant d'un autre allumage.
- **Raisons** : contourner l'attente demande maintenant d'attendre vraiment, ou de redémarrer le téléphone à chaque essai (et d'attendre quand même depuis l'allumage) ; règle pure, testée sur le PC.
- **Alternatives écartées** : heure d'un serveur (FinBud fonctionne sans connexion) ; `/proc/sys/kernel/random/boot_id` (lecture bloquée sur certains téléphones).
- **Conséquences** : au pire, une attente déjà commencée recommence après un redémarrage (jamais plus d'une heure) ; aucun blocage définitif, **rien n'est jamais effacé**.
- **Preuves** : 10 tests sur le PC, verts (paliers, heure avancée d'un jour sans effet, heure reculée, redémarrage avec heure avancée, redémarrage honnête, numéro d'allumage illisible, ancien compteur, compteur abîmé → 1 h, forme du code). Sur le Pixel : numéro d'allumage lisible (test vert) ; attente après 5 codes faux essayée au doigt.

## DA-033 — Enveloppe du code version 2 : génération de clé alternée, longueur du code

- **Date** : 31/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : étape 3, lot 6 (défaut trouvé dans DA-029).
- **Contexte** : changer le code (désormais possible depuis 6.3) détruisait la clé du Keystore `finbud.coffre` **avant** d'écrire la nouvelle enveloppe : un téléphone éteint à ce moment-là laissait une enveloppe sans clé, donc des données perdues. L'écran 6.3b doit aussi connaître la longueur du code (4 ou 6 points) sans le demander.
- **Décision** :
  - fichier `finbud-enveloppe-code.bin` au **format version 2** : `[version = 2][génération 1 ou 2][longueur 4 ou 6]` puis l'enveloppe du Keystore de DA-027 ;
  - deux clés du Keystore possibles, `finbud.coffre.1` et `finbud.coffre.2` : un nouveau code prend **l'autre génération** ; ordre : nouvelle clé, **nouveau fichier écrit d'un coup, puis seulement** ancienne clé détruite. Coupé à n'importe quel moment, le fichier désigne une clé présente ;
  - la version 1 (lot 5, clé `finbud.coffre`, longueur inconnue → 6 affichés) reste lisible et passe en version 2 au prochain changement ; « effacer » détruit les trois clés possibles ;
  - **« Modifier mon code »** vérifie d'abord le code actuel (`verifierCode`, un essai compté) avant de demander le nouveau ; `changerCode` l'exige encore (la sécurité ne dépend pas de l'écran).
- **Raisons** : rétablit la règle de DA-008 « à aucun moment la clé n'est sans enveloppe » ; la longueur en clair ne révèle rien que l'écran ne montre déjà.
- **Alternatives écartées** : un fichier séparé pour la longueur (deux écritures, donc un moment où elles se contredisent) ; demander l'ancien code à la fin (on taperait deux fois le nouveau code pour rien).
- **Preuves** : 5 tests sur le PC, verts (format, lecture de la version 1, générations, fichiers abîmés, valeurs impossibles). Sur le Pixel, verts : changement → nouvelle clé et ancienne détruite, longueur retenue ; reste d'un changement interrompu sans gêne ; « Modifier mon code » essayé au doigt.

## DA-034 — Écrans 6.3 et 6.3b : module `:feature:securite`, logique séparée du dessin

- **Date** : 31/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : étape 3, lot 6.
- **Contexte** : maquettes couleur F10 (6.3) et L1 (6.3b), journal (lot 4 de l'étape 2), recommandations acceptées par l'utilisateur au départ du lot 6 (31/12) : lignes « Masquer les montants » et « Widget » affichées sans effet complet ; « Faire une sauvegarde d'abord » vers l'écran vide 6.4 ; pas de « Code oublié ? » avant l'étape 10.
- **Décision** :
  - nouveau module **`:feature:securite`** (règle des couches : ne voit que `core` et le design system) ; logique dans `ModeleSecurite` et `ModeleDeverrouillage`, testée sur le PC avec de faux services ; les chiffres restent dans des tableaux effaçables, vidés à la fermeture ;
  - **6.3** : code (feuille « Avant de choisir votre code », puis choix et confirmation ; **6 chiffres proposés**, 4 possibles : V2_24 l'emporte sur la maquette qui montrait 4), modifier, désactiver (code exigé) ; biométrie (seulement avec un code, grisée sans empreinte enregistrée) ; délai de verrouillage ; « Masquer les montants » enregistré (l'accueil s'en servira) ; widget grisé « Bientôt » ; messages des essais et compte à rebours ;
  - **6.3b** : Mascotte, points, messages (« Code incorrect », dès le 3e « il vous reste N essais », compte à rebours, « Rien n'est effacé »), pavé dans le bas de l'écran avec **touche d'empreinte** ; la fenêtre d'empreinte **s'ouvre d'elle-même** à l'arrivée sur l'écran (un geste de moins ; « Utiliser mon code » la ferme) ;
  - design system : icône d'empreinte, pavé numérique avec touche d'empreinte facultative et état grisé (apparence existante inchangée).
- **Raisons** : écrans fidèles aux maquettes validées ; tout ce qui touche au code passe par les services du lot 5 ; logique testable sans téléphone.
- **Alternatives écartées** : écrans dans `:feature:profil` (6.3b n'appartient pas au Profil) ; fenêtre d'empreinte seulement au toucher (un geste de plus à chaque ouverture).
- **Conséquences** : les 4 délais s'affichent les uns sous les autres (« Immédiatement » est trop long pour tenir sur une ligne avec les autres) ; « Code oublié ? » et la réactivation après restauration (bandeau, « Terminer ») arrivent avec 6.4 et l'étape 10.
- **Preuves** : 14 tests de logique et 10 tests d'écran sur le PC, verts (captures clair, sombre, daltonien, grand texte, français et anglais ; activer le code au doigt simulé ; pavé bloqué pendant l'attente). Tests au doigt sur le Pixel réussis le 31/12 (vraie empreinte, ouverture automatique de sa fenêtre, codes faux et compte à rebours, modifier et désactiver).

## DA-035 — Empreintes des dépendances, Semgrep et OSV-Scanner dans la CI

- **Date** : 31/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : clôture de l'étape 3 (reports du journal A52 ; `V2_24` C.9, `V2_06` §9 ; plan validé par l'utilisateur le 31/12).
- **Contexte** : jusqu'ici, seuls le lanceur Gradle (`gradlew`) et les actions de GitHub étaient figés par leur empreinte. Une bibliothèque remplacée en douce sur un dépôt public serait entrée dans FinBud sans que personne le voie. Aucune analyse de sécurité du code ni des failles connues ne tournait dans la CI.
- **Décision** :
  - **empreintes des dépendances** : `gradle/verification-metadata.xml` (SHA-256) couvre tout ce que Gradle télécharge (bibliothèques de l'application et outils de construction, 1 154 composants) ; une empreinte fausse ou absente **fait échouer la construction**, sur le PC comme dans la CI ; les pièces propres à Linux (aapt2, pièces graphiques de Compose) sont ajoutées à la main depuis les dépôts officiels, pour la CI ; les fichiers de sources et de documentation (`-sources.jar`, `-javadoc.jar`, que seul Android Studio télécharge et qui ne sont jamais exécutés) sont acceptés sans empreinte ; pas de vérification des signatures PGP pour l'instant ;
  - **Semgrep** (job `semgrep` de `verifications.yml`, à chaque envoi) : image figée par son empreinte, règles publiques `p/kotlin`, `p/mobsfscan`, `p/github-actions`, `p/secrets`, **sans compte et sans statistiques** (`--metrics=off`) ; les avertissements et erreurs **bloquent** ; les rappels de bonnes pratiques (niveau INFO : blocage des captures, détection du root…) sont affichés sans bloquer ;
  - **OSV-Scanner** (`failles-dependances.yml`, à chaque envoi **et chaque lundi matin**) : image figée par son empreinte, lit `verification-metadata.xml` et interroge la base publique osv.dev (seuls des noms et versions de bibliothèques publiques sont envoyés) ; toute faille connue **fait échouer la CI**, sauf celles mises de côté dans `osv-scanner.toml`, chacune avec sa raison et une **date d'expiration (31/03/2027)** ;
  - **mise de côté seulement si** le paquet n'entre pas dans l'APK (vérifié sur la liste `releaseRuntimeClasspath`) ; une faille dans une bibliothèque de l'application se corrige par une mise à jour.
- **Raisons** : `V2_24` C.9 et `V2_06` §9 ; contrôle identique sur le PC et dans la CI ; images et actions figées comme le reste de la chaîne ; pas de compte chez un tiers.
- **Alternatives écartées** : Semgrep sur le PC (mal pris en charge sous Windows) ; envoi des résultats au « code scanning » de GitHub (payant pour un dépôt privé) ; l'action officielle d'OSV-Scanner (elle télécharge son image par un nom de version, sans empreinte) ; mise de côté sans date (une faille oubliée pour toujours) ; ne scanner que les bibliothèques de l'application (il faudrait un second fichier de verrouillage à tenir à jour).
- **Conséquences** :
  - **chaque mise à jour proposée par Renovate échoue en CI** tant que Claude n'a pas régénéré les empreintes (procédure dans `CLAUDE.md`) ; l'utilisateur valide comme d'habitude ;
  - les 25 failles mises de côté le 31/12 (13 paquets, tous des outils de construction : BouncyCastle 1.80.2, Guava, lz4, logback, etc.) reviendront le 31/03/2027 pour un nouvel examen.
- **Preuves** : construction complète (`check assembleDebug assembleRelease bundleRelease`) verte avec les empreintes ; **faute volontaire** : une empreinte de SQLCipher modifiée → construction refusée (« Dependency verification failed… sqlcipher-android-4.21.0.aar »). OSV-Scanner 2.8.1 sur le PC : 25 failles sans `osv-scanner.toml` (code de sortie 1), aucune avec (code 0). Semgrep : premier passage dans la CI.

## DA-036 — Corrections de la revue de sécurité des lots 4 à 6

- **Date** : 31/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : clôture de l'étape 3, revue de sécurité indépendante (`V2_06` §9) faite par un agent séparé, en lecture seule ; corrections demandées par l'utilisateur le 31/12 (4 constats moyens et 8 faibles).
- **Contexte** : la revue n'a trouvé **aucun constat critique ni élevé** ; la cryptographie (formats, nonces, Argon2id, StrongBox, empreinte liée à la clé) est correcte. Elle a trouvé 4 constats moyens (S1 à S4), 8 faibles (S5 à S12) et 6 infos (S13 à S18).
- **Décision** (complète DA-008, DA-029, DA-031, DA-032 et DA-033, sans les remplacer) :
  - **S1, gel au retour** : le verrou de la base est toujours pris et rendu **hors du fil de l'écran** (`SessionBase.sousVerrou`). Avant, revenir dans FinBud pendant la vérification d'un code bloquait l'écran pour toujours (reproduit sur le Pixel avec l'ancien code) ;
  - **S2, attente après des codes faux** : si le numéro d'allumage change alors que l'horloge depuis l'allumage a continué d'avancer, seul le temps prouvé par cette horloge compte (DA-032 précisée). Un PC branché qui change ce numéro ne raccourcit plus l'attente ;
  - **S3, coupure brutale** : enveloppes, compteur et copie de sécurité de la base sont **forcés sur le disque** avant le renommage, puis le dossier ; les suppressions aussi ; une copie de base vide n'est jamais remise à la place de la base ;
  - **S4, enveloppe d'empreinte abîmée** : jamais d'exception ; l'empreinte est mise de côté, le code reste toujours possible ;
  - **S5** : seul un **sceau faux** compte comme « code faux » ; une panne technique donne « impossible » et **ne compte pas comme un essai** (elle n'apprend rien sur le code) ;
  - **S6** : la clé de la base rendue par le trousseau est effacée dès qu'elle a servi (vérifier, changer, désactiver le code), et en cas d'échec d'ouverture (clé et sa forme pour SQLCipher) ;
  - **S7** : activer l'empreinte relit la clé **après** la fenêtre d'Android, sous le verrou ; FinBud verrouillé entre-temps → rien n'est activé ;
  - **S8** : quitter l'écran 6.3 feuille ouverte efface les codes déjà saisis ;
  - **S9** : disque plein ou Keystore en panne pendant une opération sur le code → message « impossible », jamais de plantage ; rien n'est effacé ;
  - **S10** : les opérations sur le compteur d'essais passent l'une après l'autre ;
  - **S11** : une copie de sécurité impossible à supprimer après une mise à niveau fait échouer clairement (base fermée) ; au lancement suivant, la copie est remise et la mise à niveau refaite ;
  - **S12** : désactiver le code supprime d'abord l'enveloppe, puis le compteur.
- **Raisons** : S1 et S4 bloquaient l'utilisateur ; S2 affaiblissait la limite des essais (menace n° 2 de `V2_06`) ; S3 et S11 pouvaient faire perdre les données ; les faibles sont peu coûteux et l'étape 4 va s'appuyer sur ce code.
- **Alternatives écartées** : ne rien corriger avant l'étape 4 ; vérifier S2 en modifiant le numéro d'allumage du Pixel de l'utilisateur (c'est le téléphone de ses données ; la correction est prudente dans tous les cas).
- **Conséquences** : laissés pour plus tard, notés dans la note de clôture : blocage des captures et de l'instantané des applications récentes, masquage des fenêtres superposées (S14, S15, avec l'écran 6.14) ; contrôle automatique de `exported` et `debuggable` dans le manifeste (S18) ; la version `.dev`, débogable, ne doit jamais contenir de vraies données (S17).
- **Preuves** : 11 nouveaux tests (S1, S4, S5 deux fois, S6, S8, S9, S10, S2, S3, S11) ; `./gradlew check assembleDebug assembleRelease` vert ; **44 tests sur le Pixel, tous verts**. **Fautes volontaires** : avec l'ancien code, le test S1 gèle sur le Pixel (10 s puis échec), le test S4 plante (`CleIllisible`), le test S2 échoue ; défauts remis exprès → tests S5, S8, S3 et S11 rouges.

## DA-037 — Noyau du budget : rôles de `core:time`, `core:model`, `core:domain` ; kotlinx-datetime 0.8.0 ; horloge injectée

- **Date** : 31/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : étape 4, lot 1 (noyau métier A23, `V2_13`).
- **Contexte** : `V2_24` C.2 et C.3 prévoient quatre modules du noyau (`money`, `time`, `model`, `domain`), des règles « en jours », une **horloge injectée** et kotlinx-datetime 0.8.0, sans dire ce qui va où. `core:time` et `core:domain` étaient vides.
- **Décision** :
  1. **`core:time`** : les dates seulement. `MoisBudgetaire` (début, fin, nombre de jours, jours restants jour courant inclus, jours du prorata, mois suivant et précédent, nombre de mois jusqu'à une date) et `Horloge` (date du jour). Aucun montant.
  2. **`core:model`** : les types métier, sans calcul (DA-038).
  3. **`core:domain`** : toutes les règles de calcul A23, en **fonctions pures** qui reçoivent la date du jour en paramètre ; elles ne lisent jamais l'heure elles-mêmes (lots 2 à 4).
  4. **Horloge** : `Horloge` est une interface d'une seule fonction ; `HorlogeDuTelephone` relit le **fuseau actuel du téléphone à chaque appel** (un voyage change « aujourd'hui » tout de suite). Elle servira aux écrans et aux rappels ; les tests en donnent une fixe.
  5. **Mois budgétaire** : il commence chaque mois civil au même jour (1 à 31) ; si ce jour n'existe pas, **le dernier jour du mois** (A23) ; il finit la veille du suivant. Le salaire, la quinzaine (1 ou 16) et le mois calendaire (1) se ramènent tous à ce seul « jour de début » (A4).
  6. **kotlinx-datetime 0.8.0**, comme le veut `V2_24` C.3, en dépendance `api` de `core:time` ; l'instant et l'horloge viennent de la bibliothèque standard de Kotlin (`kotlin.time`).
- **Raisons** : des règles qui reçoivent la date sont testables au jour près, et deux calculs avec la même date donnent toujours le même résultat (famille 8 de `V2_13`) ; un seul « jour de début » évite trois cas à part ; un mois qui ne peut être construit que par `contenant` est toujours valide.
- **Alternatives écartées** : passer une horloge aux règles (moins pur, plus de faux objets dans les tests) ; kotlinx-datetime **0.9.1** (sortie le 22/12/2026, après la décision de `V2_24` : Renovate la proposera, avec l'accord exigé dans son tableau de bord) ; des dates « maison » sans bibliothèque (années bissextiles et fins de mois à réécrire).
- **Conséquences** : kotlinx-datetime demande **kotlinx-serialization-core 1.6.2** (JetBrains, Maven Central), qui ne sert qu'à compiler le code commun : dans l'APK, c'est la 1.10.0 déjà amenée par cryptography-kotlin qui est utilisée (vérifié sur `releaseRuntimeClasspath`) ; empreintes ajoutées selon DA-035 (16 lignes, aucune pièce propre à Linux). Le nom d'un mois qui chevauche deux mois civils (salaire le 28 : « novembre » ou « décembre » ?) reste à choisir avec les écrans (étape 6).
- **Preuves** : 19 tests (`core:time`) : exemple d'Alex (novembre du 01 au 30, N = 30, 8 jours restants le 23), décembre à 31 jours, dernier jour = 1, février 28 et 29, salaire le 31 (novembre → mois du 30/11), quinzaine du 16 à cheval sur l'année, salaire le 28, prorata 8 sur 30, 12 mois de novembre 2026 à octobre 2027, 5 et 3 mois mis de côté pour les deux assurances de `V2_13` ; **propriété** : pour chacun des 31 jours de début, sur cinq ans, les mois se suivent sans trou ni chevauchement et durent 28 à 31 jours ; changement de fuseau (Paris → Tokyo). Couverture 100 % des lignes.

## DA-038 — Types métier du budget : valeurs immuables qui refusent l'impossible ; mois figé sans B0 figé

- **Date** : 31/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : étape 4, lot 1 (`V2_13` §8 ; réponses de l'utilisateur du 31/12 aux questions 1, 2, 4 et 8).
- **Contexte** : `V2_13` §8 donne le modèle de données (dépense et paiement différé, charge avec sa date d'ajout, revenu, projet, mois budgétaire figé, réglage des chèques). Les règles de calcul ont besoin de types sûrs, que la base (étape 6) remplira.
- **Décision** (`core:model`, fichier `Budget.kt`) :
  1. **Valeurs immuables** (`data class`), qui **refusent dès leur création** une valeur impossible : montant nul ou négatif, jour 0 ou 32, part d'épargne hors de 1 à 100 %, priorité hors de 1 à 6, suppression avant l'ajout. Aucune règle n'a ainsi à s'en méfier.
  2. **Dépense** : date d'achat et paiement différé facultatif (date de débit prévue, date réelle, statut, type « chèque » seul en V1) ; le mois où elle compte se lit sur **`dateDeRattachement`** = date réelle, sinon prévue, sinon date d'achat (`V2_13` §8). Le statut **enregistré** peut rester « À débiter » ; le passage automatique à « Débité » se calcule avec la date du jour (lot 3).
  3. **Charge** : mensuelle (jour du mois) ou trimestrielle et annuelle (une date de prélèvement connue, les suivantes tous les 3 ou 12 mois) ; « à préciser » = ni jour ni date ; `dateAjout` pour le rattrapage, `dateSuppression` pour la règle « reste comptée si son prélèvement du mois est passé » (question 8).
  4. **Revenu** : fixe ou variable, fréquence de A13 (une fois, mensuelle, trimestrielle, annuelle), **une seule date** : il passe automatiquement à « Reçu » à sa date (A13), il n'y a donc pas de date de réception à part ; sans date = « Ajouter sans date ».
  5. **Projet** : priorité, part de l'épargne globale, cible et date cible facultatives, épargne de départ, date de création ; **versement** à part (jamais différé).
  6. **Profil du budget** : jour de début du mois, date d'installation, épargne globale.
  7. **Mois figé** (`MoisBudgetaireFige`) : dates, épargne prévue E, jours du prorata, et **B0 du premier jour gardé pour 1.6 et le bilan seulement** ; B0 lui-même est recalculé à chaque fois (question 1).
  8. Le **partage** d'une dépense et le **rappel des chèques** arriveront au lot 3 ; les champs des écrans (catégorie, pilier, photo…) aux étapes 5 et 6.
- **Raisons** : `V2_13` §8 ; une valeur impossible détectée à l'entrée plutôt qu'au milieu d'un calcul ; « Reçu » automatique (A13) rend une seconde date inutile ; B0 recalculé donne l'effet immédiat d'une charge ajoutée (`V2_13` §4).
- **Alternatives écartées** : une date de réception pour chaque revenu (`V2_13` §8 ; inutile tant que « Reçu » est automatique, à ajouter si un écran permet un jour de marquer « reçu plus tôt ») ; garder B0 figé (une charge ajoutée en cours de mois n'aurait eu d'effet que le mois suivant, contraire à `V2_13` §4) ; des identifiants typés (`IdDepense`…) dès maintenant (à voir avec la base).
- **Conséquences** : la base (étape 6) devra rejeter ou corriger une donnée impossible avant de créer ces types ; une charge supprimée reste en base avec sa date de suppression au moins jusqu'à la fin du mois.
- **Preuves** : 7 tests (`core:model`, `BudgetTest`), dont le chèque de 300 € rangé en décembre, puis en novembre s'il est encaissé plus tôt ; couverture 100 % des lignes.

## DA-039 — Calcul de B0 : dates qui reviennent, rattrapage, suppression, revenus, épargne prévue

- **Date** : 31/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : étape 4, lot 2 (`V2_13` §3 et §4 ; réponses de l'utilisateur du 31/12 aux questions 1, 2, 4 à 8).
- **Contexte** : les réponses du 31/12 fixent les règles ; leur traduction en code demande quelques choix de détail que `V2_13` ne prévoit pas (dates qui reviennent en fin de mois, début de l'épargne d'une charge, projets de l'onboarding, revenus d'avant l'installation).
- **Décision** (`core:domain`, fonctions pures) :
  1. **Dates qui reviennent** (prélèvements, revenus) : chaque date se calcule **depuis la date connue** (`ancre + k × cycle`, k = 0, 1, 2…), jamais de proche en proche : un prélèvement du 31 tombe le 28 en février puis de nouveau le 31 en mars. Rien avant la date connue (ce qui n'a pas commencé ne compte pas).
  2. **Charges** : `C` = équivalents mensuels (arrondis au plus proche) + rattrapages. **Rattrapage** = montant − équivalent mensuel × mois mis de côté ; les mois mis de côté vont du plus tardif de ces deux mois (celui de l'ajout, celui qui suit le prélèvement précédent) au mois du prélèvement compris, au plus 3 ou 12. Il règle aussi les centimes de l'arrondi du lissage (+ 0,01 € pour 100 € par trimestre, − 0,01 € pour 200 €). Le rattrapage annoncé dans 6.9 est celui du premier prélèvement à partir de l'ajout.
  3. **Charge supprimée pendant le mois** : gardée si un prélèvement du mois a eu lieu **au plus tard le jour de la suppression** ; sinon elle sort (sans date : elle sort). Supprimée avant le mois : absente ; après la fin du mois : le mois compte normalement. Une charge mensuelle dont deux dates tombent dans le même mois (mois qui commencent le 29, 30 ou 31) n'est **déduite qu'une fois**.
  4. **Revenus fixes** : un mensuel compte **une fois par mois** à partir du mois de sa première date (toujours s'il est sans date), même si deux dates ou aucune ne tombent dans le mois ; trimestriel, annuel, « une fois » : en entier pour chaque date du mois ; non mensuel sans date : rien.
  5. **Revenus variables** : chaque date du mois est un versement, **reçu** si elle est passée (aujourd'hui compris), sinon **à venir** ; sans date : ni reçu ni à venir. **Un variable daté d'avant l'installation ne compte pas** le premier mois, comme une dépense d'avant l'installation (question 2, appliquée aux revenus par symétrie).
  6. **Épargne prévue E** : un projet compte si **créé avant le premier jour du mois, ou au plus tard le jour de l'installation** (projets de l'onboarding). Mensualité : avec cible **et** date cible, (cible − déjà épargné au premier jour) ÷ mois restants compris, arrondie au plus proche ; cible atteinte ou date dépassée : 0 € avec un état pour l'écran 4.2 ; sinon, sa part de l'épargne globale.
  7. **Partage de l'épargne globale** : parts arrondies au plus proche, écart au projet de priorité 1 ; si cela le rendait négatif, à la plus grosse part ; total exact ; même résultat quel que soit l'ordre des projets (tri par priorité puis identifiant).
  8. **Dépassement** = max(0 ; V − E), V = versements datés dans le mois (projets récents compris).
  9. **B0 = RF − C − E**, recalculé à chaque fois, E reçu en paramètre (figé par la couche du dessus).
- **Raisons** : les exemples de `V2_13` retombent tous juste (883,49 € ; 87,02 et 15,00 € ; 174,04 et 105,00 € ; 85,82 · 51,50 · 34,33 € ; 171,65 € ; 333,33 puis 242,42 € ; 1 000 € de dépassement ; B0 = 1 544,86 €) ; calcul depuis l'ancre = aucune dérive au fil des années ; un fixe mensuel stable évite qu'un mois « perde » le salaire à cause du calendrier.
- **Alternatives écartées** : de proche en proche (le 31 deviendrait le 28 pour toujours après février) ; compter un variable d'avant l'installation (compté deux fois avec le prorata) ; écart de l'épargne toujours au projet de priorité 1 (il pouvait devenir négatif pour de très petites sommes).
- **Conséquences** : le prorata, le reste à vivre et la santé viennent au lot 4 ; la base (étape 6) devra figer E le premier jour et garder les charges supprimées avec leur date.
- **Preuves** : 43 tests (`core:domain`) : familles 4, 5 et 6 de `V2_13` §8, exemple d'Alex, et une propriété (5 000 partages d'épargne au hasard : total exact, aucune part négative, ordre sans effet). Couverture 100 % des lignes. **Fautes volontaires** : rattrapage supprimé → 4 tests rouges ; mensualité tronquée au lieu d'arrondie → 1 test rouge (ajouté après avoir vu que les exemples de `V2_13` ne la détectaient pas).

## DA-040 — Dépenses et chèques : où compte chaque dépense, actions de 2.3, partage, soldes du foyer en local

- **Date** : 31/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : étape 4, lot 3 (`V2_13` §5, §6, §8 ; A23 point 50 ; réponses de l'utilisateur du 31/12 aux questions 2 et 8).
- **Contexte** : `V2_13` fixe la variante « B mensuelle » (un chèque compte dans le mois de son débit, dès sa saisie), le « Débité » automatique, les actions de 2.3, les limites de date et le partage (solde du foyer à l'achat, part de chacun au débit). Restent des choix de détail pour le code.
- **Décision** :
  1. **Modèle** (`core:model`) : `Partage` (foyer, membres, poids, payeur ; poids comme `repartir` : 50/50 = `[1, 1]`, 100 % proche = `[0, 1]`) ajouté à la dépense ; `Remboursement` entre deux membres ; `RappelCheques` (1, 3, 7, 15 jours, **7 par défaut**) ; `estAnnulee`.
  2. **Où compte une dépense** : dans le mois de sa date de rattachement (débit réel, sinon prévu, sinon achat), **sauf** si elle est annulée ou rangée **avant l'installation** (question 2 : le prorata la couvre).
  3. **D, Q, Dj** : D = dépenses personnelles ; Q = **ma part** des dépenses partagées (`repartir`, centime restant au payeur, DA-017 ; 0 si je ne suis pas dans le partage) ; **Dj = achats du jour qui comptent ce mois-ci, ma part comprise pour une dépense partagée** (sinon le budget du jour bougerait dans la journée après un achat partagé).
  4. **« Déjà engagé pour [mois] »** : une ligne par mois futur concerné, dans l'ordre, avec ma part ; rien s'il n'y en a pas.
  5. **Statut** : « À débiter » devient « Débité » **le jour même** de la date prévue (« considérés comme débités aujourd'hui », `V2_13` §5) ; le statut enregistré n'est pas réécrit par le noyau.
  6. **Actions de 2.3** en fonctions pures : **Reporter** (nouvelle date prévue, de nouveau « À débiter », vraie date effacée) ; **Marquer comme débité** (vraie date, la date prévue est gardée) ; **Chèque non encaissé** (annulé). Refusées sur un paiement immédiat.
  7. **Limites de date** : date **prévue** strictement après l'achat et au plus 12 mois plus tard (12 mois tout juste acceptés) ; date **réelle** pas avant l'achat (encaissement le jour même possible) et pas dans le futur.
  8. **Rappel** : date prévue − 1, 3, 7 ou 15 jours ; aucun rappel pour un chèque débité ou annulé (la programmation des notifications viendra à l'étape 11).
  9. **Soldes du foyer** (local, étape 10 pour la synchronisation) : la dette naît **à la date d'achat** ; chaque membre = payé − sa part + remboursé − reçu ; un chèque annulé ne crée aucune dette ; la somme des soldes vaut toujours zéro ; **les remboursements ne touchent jamais le reste à vivre**.
- **Raisons** : `V2_13` §5 et §8 ; mêmes règles d'arrondi que partout (DA-017) ; Dj cohérent avec Q ; actions pures testables, que les écrans appelleront tels quels.
- **Alternatives écartées** : Dj sans les parts partagées (budget du jour qui change dans la journée) ; « Débité » le lendemain de la date prévue (contraire au texte de la notification) ; date de débit prévue le jour même de l'achat (ce n'est plus un paiement différé) ; dette du foyer au débit (`V2_13` : la dette naît à l'achat).
- **Conséquences** : l'écran 2.3 et la saisie 3.3 utiliseront ces fonctions (étapes 5 et 6) ; le nom du mois de « Déjà engagé pour [mois] » reste à choisir avec les écrans (DA-037) ; l'identité « moi » dans un foyer viendra avec les comptes (étape 9).
- **Preuves** : 26 nouveaux tests dans `core:domain` (famille 7 de `V2_13` §8 : même mois, mois suivant, report qui change de mois dans les deux sens, encaissement plus tôt, annulation, montant corrigé, chèque partagé, limites de date, rappel) et 3 dans `core:model` ; exemple d'Alex au 23/11 : **D = 694,18 €, Q = 60 €, Dj = 25,95 €, déjà engagé pour décembre 300 €** ; propriétés : 200 ordres de saisie au hasard donnent le même résultat, 500 foyers au hasard ont des soldes de somme nulle. **Fautes volontaires** : « Débité » le lendemain, dette au débit, chèque annulé compté → chaque fois un test rouge.

## DA-041 — Moteur du budget : données d'entrée, mois figé, reste à vivre, budget du jour, santé, prorata

- **Date** : 31/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : étape 4, lot 4 (A23 ; `V2_13` §0 à §3 et §8 ; réponses de l'utilisateur du 31/12 aux questions 1 à 3).
- **Contexte** : les lots 1 à 3 calculent chaque morceau (B0, revenus reçus, dépenses, versements). Il reste à les assembler en un seul calcul, celui qu'affichera l'accueil (2.1, 2.1b), et à fixer la forme de ce calcul pour les étapes suivantes (base de données, écrans).
- **Décision** :
  1. **Entrée unique** : `DonneesDuBudget` (profil, charges, revenus, projets, versements, dépenses) ; la couche des données (étape 6) la remplira depuis la base.
  2. **Deux temps** : `figerLeMois(données, jour)` calcule, **une fois, le premier jour**, ce qui se fige (dates, E, jours du prorata, B0 de ce jour) ; `etatDuBudget(mois figé, données, aujourd'hui, moi)` recalcule tout le reste **à chaque appel**. Un jour hors du mois figé est refusé.
  3. **Formules** : B0 recalculé ; B0 compté = B0 × j ÷ N (arrondi au plus proche ; j = N hors du mois de l'installation) ; R = B0 compté + RV − D − Q − max(0 ; V − E entier) ; budget du jour = max(0 ; R + Dj) ÷ jours restants ; « budget du mois dépassé de » = −R si R < 0, sinon 0.
  4. **Santé** : R ÷ (B0 compté + RV), pourcentage entier arrondi demi vers le haut, **borné entre 0 et 100** ; zone lue sur le pourcentage affiché (> 40 Sereine, 15 à 40 Vigilante, < 15 Alerte) ; aucune santé si B0 compté + RV ≤ 0.
  5. **Budget conseillé de 1.6** = B0 du premier jour ÷ nombre réel de jours du mois.
  6. **Résultat** : un seul objet `EtatDuBudget` avec tout ce que l'accueil affiche (reste, budget du jour, santé, revenus à venir, dépenses du jour, déjà engagé, prorata).
- **Raisons** : un seul point d'entrée, facile à tester et à appeler depuis les écrans ; la séparation « figé / recalculé » suit exactement la question 1 ; regrouper les données évite une fonction à 8 paramètres (detekt).
- **Alternatives écartées** : tout recalculer y compris E (contraire à `V2_13` §3 : une mensualité changée s'applique le mois suivant) ; tout figer y compris B0 (une charge ajoutée en cours de mois serait ignorée jusqu'au mois suivant) ; santé sur B0 entier le mois de l'installation (100 % impossible à atteindre, faux signal d'alerte).
- **Conséquences** : la base (étape 6) gardera un `MoisBudgetaireFige` par mois ; les écrans (étape 5 et suivantes) n'appelleront que `figerLeMois`, `etatDuBudget` et `budgetConseilleParJour` ; l'identité « moi » viendra avec les comptes (étape 9).
- **Preuves** : 18 tests (`EtatDuBudgetTest`) : **exemple d'Alex au centime (690,68 € ; 89,58 €/jour ; 45 % Sereine)**, 790,68 € sans les 100 € ajoutés, prime reçue le 28/11, 51,50 €/jour en novembre et 49,83 € en décembre (1.6), 40,16 €/jour au 1/12 avec le chèque club, premier mois au prorata (411,96 € ; 51,50 €/jour), dépassement, cas limites de la santé et du budget du jour ; propriétés : 300 jeux d'achats du jour tirés au hasard laissent le budget du jour inchangé, 100 ordres de saisie donnent le même état, 5 000 santés tirées au hasard restent entre 0 et 100 dans la bonne zone. Couverture 100 % des lignes. **Fautes volontaires** (achats du jour comptés, pas de prorata, 40 % Sereine, B0 figé, part partagée oubliée) → chaque fois au moins un test rouge.

## DA-042 — Corrections de la revue de clôture de l'étape 4 : revenus (ajout, suppression), prorata, versements, chèques, garde-fous

- **Date** : 31/12/2026 · **Statut** : Acceptée (validée par l'utilisateur le 31/12) · **Origine** : revue indépendante du noyau de l'étape 4 (agent séparé, lecture seule) ; recommandations acceptées par l'utilisateur le 31/12.
- **Contexte** : la revue a refait à la main tous les calculs de `V2_13` (tous justes) et trouvé 11 défauts : 1 élevé, 3 moyens, 7 faibles. Aucun ne touche l'exemple de référence. Quatre demandaient une décision de calcul (points 1 à 4 ci-dessous).
- **Décision** :
  1. **Revenu fixe mensuel** : sa date ne donne que **le jour** ; il compte **dès le mois de son ajout** (nouveau champ `dateAjout`), même saisi avec sa « prochaine date » (installé le 23/11, salaire saisi « le 01/12 » : compté en novembre). Un nouvel emploi qui ne commence que plus tard s'ajoutera le moment venu.
  2. **Revenu supprimé** (nouveau champ `dateSuppression`) : même règle que les charges (question 8) : ce qui était déjà reçu à la date de suppression reste compté ce mois-ci ; rien ensuite ; un mensuel sans date est retiré.
  3. **Montant d'une charge lissée changé en cours de cycle** : le rattrapage reste calculé avec le nouveau montant (approximation : quelques euros d'écart possibles le mois du prélèvement). **À corriger à l'étape 6**, quand la base gardera l'ancien montant et la date du changement.
  4. **Premier mois au prorata** : B0 compté = (B0 + rattrapages) × j ÷ N − rattrapages : un rattrapage sort du compte en entier, le reste au prorata. Hors du premier mois, rien ne change.
  5. **Garde-fous** :
     - versements datés d'avant l'installation : ne comptent pas (comme les dépenses, question 2) ;
     - identifiants en double (projet, charge, revenu, versement, dépense) : refusés ;
     - jour d'avant l'installation (fuseau, date reculée) : calculé comme le jour de l'installation, sans plantage ;
     - versement au-delà de E fait aujourd'hui : ajouté aux achats du jour pour le budget du jour, qui ne bouge donc pas dans la journée ;
     - « Reporter » un chèque : date au plus tôt demain (`DEJA_PASSEE` sinon) ; rappel : aucun s'il est déjà passé ou si le chèque est débité (même automatiquement) ;
     - budget conseillé de 1.6 jamais négatif ;
     - montants saisis entre 1 centime et **1 milliard d'euros**.
- **Raisons** : chaque point corrige un cas réel, chiffré par la revue (par exemple : budget de novembre à −281,37 € au lieu de 411,96 € pour un salaire saisi avec sa prochaine date ; assurance de 261,06 € prélevée le 25/11 qui n'enlevait que 69,62 € du budget).
- **Alternatives écartées** : imposer à la saisie une date du mois en cours (plus de friction à l'onboarding) ; garder le prorata sur tout B0 (conforme à la lettre de `V2_13` §2 mais trompeur) ; garder l'historique des montants dès maintenant (rien ne l'enregistre avant l'étape 6).
- **Conséquences** : les écrans de revenus (3.4, 6.10, 6.11) enregistreront la date d'ajout et de suppression ; l'étape 6 gardera l'historique des montants de charges (point 3) et recalculera le mois figé au changement de mois ; à l'étape 10, une dépense devra connaître son auteur (dépenses personnelles des autres membres).
- **Preuves** : 12 tests ajoutés (11 dans `core:domain`, 1 dans `core:model`) et 3 renforcés : salaire saisi avec sa prochaine date, revenu supprimé (reçu ou non, sans date, non mensuel, variable), rattrapage hors du prorata (237,92 € au lieu de 365,55 €), versements d'avant l'installation, versement du jour (102,08 €/jour le matin comme après), jour d'avant l'installation, doublons, plafond, report, rappel, février de 28 et 29 jours, salaire le 31, mois à cheval sur deux années ; la santé est désormais comparée à un calcul indépendant. **Fautes volontaires** (rattrapage au prorata, versements d'avant l'installation comptés, versement du jour oublié, salaire compté dès sa date, suppression ignorée, rappel dans le passé) → chaque fois au moins un test rouge.
