# Note de lot — Étape 3, lot 4 : clé Appareil et base chiffrée

*Branche `travail/e3-lot-4`, 31/12/2026. Tests sur le Pixel faits le 31/12. Validé par l'utilisateur le 31/12 (DA-027 et DA-028 acceptées).*

## En une phrase

FinBud a maintenant sa **base de données chiffrée** : au premier lancement, une clé de 256 bits est tirée au hasard,
rangée sous clé par la puce de sécurité du téléphone, et la base est créée ; sans cette clé, le fichier est illisible.

## Ce qui a été fait

1. **Clé Appareil** (module `:data:crypto`, fiche DA-027) :
   - la clé de la base (32 octets au hasard) n'est **jamais écrite en clair** : elle est « emballée » par une clé du
     Keystore d'Android, créée d'abord dans la **puce StrongBox** (Titan M2 sur le Pixel), sinon dans la zone sécurisée
     du processeur ; une clé seulement logicielle est **refusée** ;
   - cette clé du Keystore ne marche que **téléphone déverrouillé** et ne peut jamais sortir de la puce ;
   - l'enveloppe a un **format version 1** (62 octets) : tout autre format est refusé, une enveloppe modifiée d'un seul
     bit aussi ;
   - **crypto-effacement** : détruire la clé du Keystore rend la base définitivement illisible.
2. **Base chiffrée** (module `:data:database`, fiche DA-028) :
   - Room 3.0.3 + SQLCipher 4.21.0 ; schéma **version 1 minimal** (une petite table technique : date de création,
     version) ; le schéma est gardé dans Git ;
   - les vraies données (dépenses, projets…) arriveront avec leurs écrans, chacune par une mise à jour testée.
3. **Mises à jour protégées** :
   - la version de la base est lue avant de l'ouvrir ; une base d'une **version plus récente** que l'application est
     refusée sans y toucher ;
   - avant une mise à jour : **place libre vérifiée**, puis **copie de sécurité** ; en cas de panne, la base est
     **remise exactement comme avant** ; si le téléphone s'éteint au milieu, la copie est remise au lancement suivant.
4. **Branchement dans l'application** :
   - la base s'ouvre au lancement, **hors du fil de l'écran** ;
   - si elle ne s'ouvre pas, un écran explique pourquoi (5 cas, en français et en anglais) et propose seulement
     **« Réessayer »** : **rien n'est jamais effacé** ; une base sans clé lisible n'est jamais remplacée.
5. **Version publiée** (réduite par R8) : elle se construit ; SQLCipher et Room apportent leurs propres règles.

## Ce qui n'est PAS dans ce lot

Code FinBud et empreinte (lot 5) ; écran de verrouillage 6.3 et 6.3b (lot 6) ; vraies données (étapes suivantes) ;
effacer et repartir à zéro (point 72) ; sauvegarde `.finbud` (étape 12). Thème et langue restent dans leur petit
fichier (DA-025).

## Vérifications

- `./gradlew check assembleDebug :app-android:assembleRelease` : **tout vert**.
- Tests sur le PC : 4 (format d'enveloppe) + 10 (base et mises à jour) + 1 (états de la base) + 3 (écran d'erreur,
  dont 3 captures × 4 réglages).
- Tests sur le Pixel : 9 (clé Appareil) + 7 (base chiffrée), **tous verts**. Ils tournent dans des **applications de
  test à part** : FinBud est resté installé, sa clé identique octet pour octet.
- **Faute volontaire** : remise en place de la copie retirée → le test « migration en panne » échoue ; code remis.
- **Taille** : version publiée 10,6 Mio, dont 7,4 Mio de SQLCipher pour 4 sortes de processeurs (Google Play n'envoie
  au téléphone que la bonne, environ 2 Mio). Aucune permission ajoutée ; aucun certificat BouncyCastle (BouncyCastle
  arrive au lot 5).

## Sur le Pixel

1. **Installation par-dessus la version du lot 3**, puis tests au doigt de l'utilisateur : ouverture normale, thème et
   langue gardés, fermeture complète puis relance, verrouillage puis retour : **tout bon**.
2. **Contrôle des fichiers** : enveloppe de la clé de 62 octets dans `no_backup/cles` ; le fichier `finbud.db` ne commence
   pas par « SQLite format 3 » : il est bien chiffré.
3. **Tests automatiques** : 16 sur 16 verts. Mesures : clé Appareil rangée dans la **puce StrongBox** ; réouverture de la
   base chiffrée en **56 ms**.
   - Premier passage : 1 échec du test « migration en panne sur base chiffrée ». Ce n'était pas un défaut de la
     protection : le test comparait le fichier octet par octet, or SQLCipher rechiffre chaque page écrite avec un
     nouveau numéro aléatoire (la simple lecture de la version suffit). Le test vérifie maintenant le **contenu**
     remis (version 1, table et date de création intactes).
4. **Installation à part** après les tests : faite.

## Glossaire

- **Clé de la base** : 32 octets tirés au hasard qui chiffrent tout le fichier de la base ; jamais affichée.
- **Keystore** : coffre-fort à clés d'Android ; ses clés ne sortent jamais de la puce de sécurité.
- **StrongBox** : puce de sécurité séparée du processeur (Titan M2 sur le Pixel), la plus protégée.
- **TEE** : zone sécurisée à l'intérieur du processeur, utilisée quand il n'y a pas de StrongBox.
- **Enveloppe** : la clé de la base chiffrée par la clé du Keystore, rangée dans un petit fichier de 62 octets.
- **Sceau (GCM)** : 16 octets qui détectent toute modification de l'enveloppe.
- **SQLCipher** : version chiffrée de SQLite, le moteur de base de données.
- **Schéma** : la forme de la base (tables, colonnes) ; chaque version est gardée dans Git.
- **Migration** : mise à jour de la forme de la base d'une version à la suivante, sans perdre les données.
- **Crypto-effacement** : effacer en détruisant la clé : les données chiffrées restent, mais illisibles pour toujours.
- **Test sur le téléphone** (androidDeviceTest) : test qui tourne sur le vrai Pixel, nécessaire pour le Keystore.
