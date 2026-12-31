# Note de clôture — Étape 3 (Fondations)

*Branche `travail/e3-cloture`, 31/12/2026. Plan validé par l'utilisateur le 31/12 (7 points). Corrections de la revue
de sécurité demandées par l'utilisateur le 31/12. Fiches DA-035 et DA-036 acceptées par l'utilisateur le 31/12 ; essai au doigt de la version corrigée bon.*

## En une phrase

Les vérifications laissées pour la fin de l'étape 3 sont faites : **chaque dépendance est vérifiée par son
empreinte**, **Semgrep** et **OSV-Scanner** tournent dans la CI, la **version publiée** marche sur le Pixel, sa
**taille réelle** est mesurée (2,8 Mio), et une **revue de sécurité indépendante** des lots 4 à 6 a été faite puis
corrigée.

## Bilan de l'étape 3

| Lot | Contenu | Étiquette |
|---|---|---|
| 1 | Squelette KMP, modules et règle des couches, CI, garde-fous (argent sans virgule, manifeste) | `e3-lot-1` |
| 2 | Jetons de `V2_03` en 4 modes, Inter, composants de base, 240 captures de référence | `e3-lot-2` |
| 3 | Langues, navigation (onglets, Scan, menu ☰, cloche), Profil et Paramètres | `e3-lot-3` |
| 4 | Clé Appareil (StrongBox), base Room + SQLCipher, mise à niveau protégée | `e3-lot-4` |
| 5 | Code FinBud (Argon2id), empreinte, essais limités | `e3-lot-5` |
| 6 | Verrouillage après délai, écrans 6.3 et 6.3b, horloge qui ne recule jamais | `e3-lot-6` |
| Clôture | Empreintes des dépendances, Semgrep, OSV-Scanner, version publiée, taille, revue de sécurité | `e3-cloture` |

Décisions de l'étape : DA-017 à DA-036.

## Ce qui a été fait à la clôture

1. **Empreintes des dépendances** (DA-035) : `gradle/verification-metadata.xml`, 1 157 composants (bibliothèques et
   outils). Une empreinte fausse ou absente **arrête la construction**. Les pièces propres à Linux (aapt2, deux
   pièces graphiques de Compose) sont ajoutées à la main pour la CI. Procédure de mise à jour dans `CLAUDE.md`.
2. **Semgrep** (job `semgrep` de `verifications.yml`) : règles publiques Kotlin, MobSF (applications mobiles),
   actions GitHub et secrets ; sans compte, sans statistiques. Avertissements et erreurs bloquants, rappels de bonnes
   pratiques affichés.
3. **OSV-Scanner** (`failles-dependances.yml`, à chaque envoi et chaque lundi) : 25 failles connues trouvées, **toutes
   dans des outils de construction, aucune dans l'application** (vérifié sur la liste des bibliothèques de la version
   publiée) ; mises de côté dans `osv-scanner.toml` avec leur raison, jusqu'au 31/03/2027.
4. **Version publiée (R8) sur le Pixel** : installée comme Google Play l'enverrait (APK découpés), signée avec la clé
   de développement d'Android Studio pour cet essai seulement. Non débogable, sauvegarde coupée, une seule
   permission (empreinte), fichiers de certificats de BouncyCastle absents. **Tests au doigt de l'utilisateur, tout
   bon** : ouverture, thème et langue gardés, code, empreinte, verrouillage, codes faux, modifier et désactiver.
   Aucun plantage dans le journal du téléphone.
5. **Taille** : **2,8 Mio téléchargés** par le Pixel (2,97 Mo), contre 10,9 Mio pour l'APK universel. SQLCipher n'y
   est que pour le processeur du téléphone (arm64).
6. **Revue de sécurité indépendante des lots 4 à 6** (agent séparé, lecture seule) : **aucun constat critique ni
   élevé**. 4 moyens, 8 faibles : **tous corrigés** (DA-036). Les deux plus gênants ont été **reproduits sur le
   Pixel avec l'ancien code** : gel de l'application au retour (S1) et plantage si le fichier de l'empreinte est
   abîmé (S4).
7. Cette note, et les fiches DA-035 et DA-036 (acceptées le 31/12).

## Ce qui reste (noté pour plus tard)

- **Écran 6.14** : blocage des captures et de l'instantané des applications récentes (Android peut montrer un
  instant l'image prise au départ) ; masquage des fenêtres superposées (revue S14, S15).
- Contrôle automatique de `exported` et `debuggable` dans la tâche du manifeste (S18).
- La version de développement (`app.finbud.dev`) est débogable : elle ne doit **jamais** contenir de vraies données
  (S17).
- S7 (activation de l'empreinte pendant un verrouillage), S12 (ordre des suppressions) et l'écriture forcée sur le
  disque (S3) n'ont pas de test automatique : une coupure de courant ou une fenêtre d'empreinte ne se simulent pas.
  Les autres tests vérifient que rien n'a changé dans le comportement normal.
- Vraie clé de signature : **Play App Signing** au moment de la publication.
- Le 31/03/2027, les failles d'outils mises de côté reviennent dans la CI pour un nouvel examen.

## Vérifications

- `./gradlew check assembleDebug assembleRelease bundleRelease` : **tout vert**, empreintes actives.
- **Faute volontaire** : empreinte de SQLCipher modifiée → construction refusée.
- OSV-Scanner sur le PC : 25 failles sans `osv-scanner.toml`, aucune avec.
- Nouveaux tests sur le PC : 5 (S2, S3, S5, S8, S11). Sur le Pixel : 6 (S1, S4, S5, S6, S9, S10).
- **44 tests sur le Pixel, tous verts** (38 avant la clôture).
- **Fautes volontaires** : ancien code → test S1 gelé 10 s puis rouge, test S4 rouge (`CleIllisible`), test S2 rouge ;
  défauts remis exprès → tests S3, S5, S8, S11 rouges.
- Semgrep : premier passage dans la CI, à cet envoi.

## Sur le Pixel

1. Version publiée installée, **tests au doigt de l'utilisateur** (avant tout test automatique) : tout bon.
2. Tests automatiques : **44 sur 44 verts** ; ils tournent dans des applications de test à part : FinBud
   (`app.finbud.dev`) et la version publiée (`app.finbud`) n'ont pas été touchés.
3. Version publiée corrigée installée **par-dessus** (données d'essai gardées) ; version de développement à jour.
4. À la demande de l'utilisateur : ancienne application d'essai « FinBud Spike » désinstallée ; la version de
   développement s'appelle désormais **« FinBud Dev »** sur le téléphone (`app-android/src/debug/res`), pour ne plus
   la confondre avec la version publiée « FinBud ».
5. **Nouvel essai au doigt de la version publiée corrigée** (empreinte, code, retour rapide pendant la vérification
   du code avec « Immédiatement ») : tout bon, plus de gel. Version publiée d'essai ensuite désinstallée.

## Glossaire

- **Empreinte d'un fichier (SHA-256)** : petit code calculé à partir du contenu ; un seul octet changé donne une
  autre empreinte.
- **Vérification des dépendances** : Gradle refuse toute bibliothèque dont l'empreinte n'est pas celle notée.
- **Faille connue (CVE, GHSA)** : défaut de sécurité publié pour une version d'une bibliothèque.
- **OSV-Scanner** : outil de Google qui compare nos bibliothèques à la base publique des failles connues (osv.dev).
- **Semgrep** : outil qui lit le code à la recherche de motifs dangereux (chiffrement faible, secrets…).
- **APK découpés (split APKs)** : Google Play n'envoie au téléphone que les morceaux utiles (son processeur, sa
  langue, sa taille d'écran).
- **Interblocage** : deux tâches s'attendent l'une l'autre ; aucune n'avance, l'application gèle.
- **Forcer sur le disque (fsync)** : demander au téléphone d'écrire vraiment, tout de suite, au lieu de garder en
  mémoire.
