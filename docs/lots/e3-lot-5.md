# Note de lot — Étape 3, lot 5 : niveau Coffre et empreinte

*Branche `travail/e3-lot-5`, 31/12/2026. Tests sur le Pixel faits le 31/12. Validé par l'utilisateur le 31/12
(DA-029 et DA-030 acceptées).*

## En une phrase

FinBud sait maintenant protéger la base par **son propre code** (6 chiffres, ou 4) et par **l'empreinte** : quand le
code est activé, la clé de la base ne sort plus de ses enveloppes sans lui. Les écrans pour l'activer arrivent au lot 6.

## Ce qui a été fait

1. **Argon2id** (BouncyCastle 1.87, fiche DA-029) : le code est transformé en clé par un calcul volontairement lent
   (64 Mio de mémoire, environ 1 s) ; mêmes résultats que les exemples officiels, sur le PC comme sur le Pixel ;
   des réglages affaiblis ou démesurés sont refusés **avant** le calcul.
2. **Double enveloppe du code** : dedans, la clé de la base scellée par la clé tirée du code ; dehors, une clé du
   Keystore propre au code (puce StrongBox). Sans ce téléphone, impossible d'essayer les codes.
3. **Ordre sûr** : activer, changer, désactiver le code ne laisse **jamais** la clé de la base sans enveloppe ;
   désactiver ou changer exige le code actuel.
4. **Essais limités** : 5 essais libres, puis 30 s, 1 min, 2 min, 5 min, 15 min, 1 h ; pendant l'attente, même le
   bon code est refusé sans être vérifié ; **aucun effacement automatique**.
5. **Empreinte** : une clé du Keystore qui ne sert qu'après une empreinte reconnue, à chaque fois ; détruite si une
   nouvelle empreinte est ajoutée au téléphone (FinBud redemande alors le code). Fenêtre d'Android, textes en
   français et en anglais, bouton « Utiliser mon code ».
6. **Au lancement** : si le code est activé, la base reste **verrouillée** jusqu'au bon code ou à l'empreinte
   (fiche DA-030). Les services `ServiceBase` et `ServiceSecurite` sont prêts pour les écrans 6.3 et 6.3b du lot 6.
7. **APK** : messages de certificats de BouncyCastle (108 Ko) retirés ; permission `USE_BIOMETRIC` déclarée et
   autorisée (permission « normale », aucune fenêtre).

## Ce qui n'est PAS dans ce lot

Écrans 6.3 et 6.3b, verrouillage après un délai, horloge qui ne recule jamais (lot 6) ; « code oublié » (point 72,
étape 10) ; essai de la version publiée sur le téléphone (fin d'étape 3).

## Vérifications

- `./gradlew check assembleDebug :app-android:assembleRelease` : **tout vert**.
- Tests sur le PC : 16 nouveaux (Argon2id 4, enveloppe du code 6, essais et forme du code 5, résultats des essais 1).
- **Faute volontaire** : contrôle des réglages affaiblis retiré → test rouge ; code remis.
- **Taille** : version publiée 10,6 Mio (BouncyCastle et cryptography-kotlin presque entièrement retirés par R8).

## Sur le Pixel

1. **Installation par-dessus la version du lot 4**, puis tests au doigt de l'utilisateur : ouverture sans code, thème
   et langue gardés, relance, verrouillage, passage en anglais : **tout bon**. Clé du lot 4 intacte.
2. **Tests automatiques** : **33 sur 33 verts** du premier coup (clé Appareil 9, Coffre et empreinte 12, base
   chiffrée 7, base verrouillée 5). FinBud est resté installé, sa clé identique.
3. **Mesures** : code activé en **1,3 s**, ouvert en **1,1 s** (64 Mio, t=3, p=1) ; clé du code et clé Appareil dans
   la **puce StrongBox** ; réouverture de la base en 102 ms.
4. Incident : le téléphone n'était plus vu par Windows ; réglé en changeant de port USB.
5. **Installation à part** après les tests : faite.
6. **Reste au lot 6** : l'empreinte réelle (poser le doigt), avec les vrais écrans.

## Glossaire

- **Niveau Coffre** : protection de la base par le code FinBud (et l'empreinte), en plus du téléphone déverrouillé.
- **Argon2id** : calcul lent et gourmand en mémoire qui transforme le code en clé ; chaque essai coûte environ 1 s.
- **Sel** : 16 octets au hasard mélangés au code, différents à chaque enveloppe ; pas secret.
- **Double enveloppe** : la clé scellée par le code, puis emballée par une clé du Keystore.
- **Limitation des essais** : attente imposée après 5 codes faux, de 30 s à 1 h.
- **Clé biométrique** : clé du Keystore qui ne sert qu'après une empreinte reconnue.
- **CryptoObject** : l'outil de chiffrement confié à la fenêtre d'empreinte ; la puce l'autorise elle-même.
- **cryptography-kotlin** : bibliothèque de chiffrement commune à Android et iOS.
