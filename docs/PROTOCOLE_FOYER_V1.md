# Protocole du foyer FinBud — spécification v1

*Spike S3, lot 3 — 17/12/2026. Statut : **acceptée (DA-014, validée le 17/12/2026)**. Code de référence :
`shared/src/commonMain/kotlin/app/finbud/spike/foyer/`. Cas de référence : `protocole/vecteurs-foyer-v1.json`.*

Ce document décrit **exactement** comment les téléphones d'un foyer partagent des dépenses chiffrées de bout en
bout (`V2_24` E.5, E.6), assez précisément pour qu'une autre implémentation (iPhone, revue indépendante du bloc F)
produise les mêmes octets.

---

## 1. But et menace

**But.** Le serveur range et transmet ; il ne peut **ni lire**, **ni fabriquer**, **ni modifier sans être vu**
une dépense partagée, la liste des membres ou la clé du foyer.

**Menace prise en compte : un serveur malveillant** (piraté, ou employé indélicat). Il connaît tout ce qui est
public (cadenas, colonnes, enveloppes), peut renvoyer n'importe quoi, rejouer d'anciennes données, en cacher,
les remettre dans le désordre, inventer des comptes.

**Ce que le serveur peut encore faire (limites reconnues, voir §10)** : refuser le service (ne plus rien
transmettre, retarder) ; voir les métadonnées (qui est dans quel foyer, combien de dépenses, quand, leur taille).

**Hors de portée de v1** : un téléphone lui-même piraté ; un membre actif malhonnête (il est dans le foyer).

## 2. Briques (aucune cryptographie inventée)

| Brique | Norme | Usage |
|---|---|---|
| X25519 | RFC 7748 | accord de clé (enfermer la clé du foyer pour un membre) |
| Ed25519 | RFC 8032 | signature (registre, enveloppes) |
| HKDF-SHA256 | RFC 5869 | tirer une clé d'un secret |
| HMAC-SHA256 | RFC 2104 | preuve de l'invité |
| SHA-256 | FIPS 180-4 | empreintes |
| AES-256-GCM | NIST SP 800-38D | chiffrement scellé (IV de 12 octets au hasard, étiquette de 16 octets) |

Bibliothèque : cryptography-kotlin (DA-007). Clés en format brut de 32 octets. Toute comparaison de secrets
se fait en temps constant. Un secret X25519 nul (cadenas « de petit ordre ») est refusé.

**Encodage.** Binaire canonique, pas de JSON : entiers sur 4 octets gros-boutistes (`u32`) ; identifiants
(UUID) sur 16 octets ; champs variables précédés de leur longueur `u32`. Tout objet commence par
`version = 1` (1 octet) puis `type` (1 octet) : 1 enveloppe de clé, 2 enveloppe de dépense, 3 registre.
Chaque signature est faite sur une **étiquette** (texte ASCII propre à l'usage) suivie des octets : une
signature d'un usage ne peut pas servir pour un autre.

## 3. Identité d'un téléphone

- Deux paires de clés créées **par le code** à l'installation : X25519 (recevoir) et Ed25519 (signer).
- **Cadenas** = les deux clés publiques, publiées dans `telephones` (lot S3-1).
- **Clés privées** : 65 octets (`01` ‖ privée X25519 ‖ privée Ed25519), **enveloppés par une clé du Keystore**
  (AES-GCM, comme DA-002) et rangés dans la base chiffrée ; inclus dans la sauvegarde `.finbud` (B.4, E.5).
  *Écart avec E.5 (« clé privée dans le Keystore ») validé le 17/12 : le Keystore ne connaît Curve25519 que
  depuis Android 13 et pas sur tous les téléphones (minSdk 31), le Secure Enclave d'iPhone pas du tout, et une
  clé enfermée dans le Keystore ne pourrait pas aller dans `.finbud`.*
- **Empreinte du cadenas** = SHA-256(`"FinBud-cadenas-v1"` ‖ `00` ‖ X25519 ‖ Ed25519). Ses 16 premiers octets,
  en 8 groupes de 4 chiffres hexadécimaux, forment un **code de sécurité** comparable à voix haute (optionnel).

## 4. Invitation à deux moitiés (E.5)

L'inviteur tire `jeton` (16 octets, moitié serveur) et `secret` (32 octets, moitié secrète). Le **lien**
(ou QR) : `finbud://rejoindre#` + Base64-URL sans `=` de
`01 ‖ jeton ‖ secret ‖ 16 premiers octets de l'empreinte du cadenas de l'inviteur` (87 caractères).

- Le serveur reçoit seulement SHA-256(`jeton`) (table `invitations`, 7 jours, usage unique).
- Le `secret` ne quitte jamais les deux téléphones (partie après `#`, jamais envoyée par un navigateur).
- **Preuve de l'invité** = HMAC-SHA256(clé, `"FinBud-preuve-invite-v1"` ‖ compte ‖ X25519 ‖ Ed25519), avec
  clé = HKDF(secret, sel = jeton, info = `"FinBud-invitation-v1"`). Rangée dans `membres.preuve`.
  C'est la « signature du cadenas de l'invité par la moitié secrète » de E.5 (une signature à clé partagée).
- **Côté inviteur** (validation asynchrone, 8.1c) : il recalcule la preuve avec le cadenas que le serveur
  montre. Différente → refus (le serveur a remplacé le cadenas, ou inventé l'invité).
- **Côté invité** : le registre qui l'ajoute doit être signé par un cadenas dont l'empreinte commence par les
  16 octets du lien (§5, R2).

## 5. Registre du foyer

Liste **signée et chaînée** des membres actifs. Le serveur ne fait que la transporter (table à créer au S3-4 :
une ligne par `(foyer, version)`, unique : deux membres qui publient la même version → le second recommence).

```
01 03 ‖ foyer(16) ‖ version u32 ‖ numéro de clé u32 ‖ précédent(32) ‖ signataire(16)
‖ n u32 ‖ n × [ compte(16) ‖ X25519(32) ‖ Ed25519(32) ‖ ajouté par(16) ]      (triés par compte, 1 ≤ n ≤ 20)
‖ m u32 ‖ m × [ compte(16) ‖ k u32 ‖ k × [ dépense(16) ‖ version u32 ] ]     (listes closes, triées)
‖ signature Ed25519(64) sur "FinBud-registre-v1" ‖ tout ce qui précède
```

- `précédent` = SHA-256 de la version précédente entière (zéros pour la version 1).
- Version 1 : le créateur seul, clé n° 1.
- **Liste close** : la version qui retire un membre porte, pour lui, les dépenses (identifiant, version) que le
  signataire connaît (s'il part lui-même : toutes les siennes ; au plus 2 500).

**Règles de passage d'une version acceptée A à la suivante B** (un téléphone ne saute jamais une version) :
même foyer ; version + 1 ; `précédent` = empreinte de A ; signataire **membre de A** et signature valide avec
son cadenas **de A** ; un membre resté garde son cadenas et son « ajouté par » ; un nouveau membre est
« ajouté par » le signataire ; une liste close exactement pour chaque partant ; numéro de clé + 1 s'il y a au
moins un départ, inchangé sinon.

## 6. Clé du foyer et son enveloppe (210 octets)

Clé du foyer : 32 octets au hasard, numérotée (n° 1, puis + 1 à chaque départ). Une enveloppe par membre :

```
en-tête = 01 01 ‖ foyer(16) ‖ numéro u32 ‖ destinataire(16) ‖ auteur(16)
e = X25519 éphémère au hasard ; secret = X25519(e, cadenas X25519 du destinataire)
clé de transport = HKDF(secret, sel = E ‖ cadenas X25519 du destinataire, info = "FinBud-cle-foyer-v1" ‖ en-tête)
enveloppe = en-tête ‖ E(32) ‖ IV(12) ‖ AES-GCM(clé de transport, IV, clé du foyer, données associées = en-tête)(48)
            ‖ signature Ed25519 de l'auteur(64) sur "FinBud-enveloppe-cle-v1" ‖ tout ce qui précède
```
(E = partie publique de e.) Le destinataire n'accepte que si l'en-tête est celui attendu, si l'auteur est
**membre du registre accepté** et si la signature est valide avec le cadenas **du registre**.

## 7. Enveloppe d'une dépense partagée

```
en-tête = 01 02 ‖ foyer(16) ‖ dépense(16) ‖ version u32 ‖ numéro de clé u32 ‖ auteur(16) ‖ supprimée(1)
clé de la dépense = HKDF(clé du foyer n°, sel = identifiant de la dépense, info = "FinBud-depense-v1")
enveloppe = en-tête ‖ IV(12) ‖ u32 longueur ‖ AES-GCM(clé de la dépense, IV, contenu, données associées = en-tête)
            ‖ signature Ed25519 de l'auteur(64) sur "FinBud-enveloppe-depense-v1" ‖ tout ce qui précède
```
L'en-tête **recopie les colonnes** que le serveur voit (`depenses_partagees`). Contenu ≤ 60 000 octets ;
vide pour une pierre tombale (`supprimée = 1`). Identifiant choisi au hasard par le téléphone (E.6).

## 8. Règles des téléphones

- **R1** Tout est vérifié à la réception ; une donnée refusée déclenche une **alerte** et n'est jamais montrée.
- **R2** Nouvel arrivant : il accepte le premier registre qui le contient, s'il est signé par son inviteur
  (empreinte du lien) et le contient avec **son** cadenas, « ajouté par » l'inviteur. Ensuite : §5.
- **R3** Le cadenas d'un membre vient **toujours du registre accepté**, jamais directement de `telephones`.
- **R4** Retour en arrière : si le serveur ne montre plus la version acceptée → alerte ; le téléphone la garde.
- **R5** Deux registres différents pour une même version → alerte.
- **R6** Dépense : colonnes du serveur = en-tête signé, sinon refus. Version ≤ version déjà vue → ignorée
  (rejeu). Seul l'auteur d'origine fait évoluer une dépense ; une pierre tombale est définitive.
- **R7** Auteur d'une dépense : **membre actif** du registre accepté ; ou **membre parti** et la dépense
  (identifiant, version exacte) figure dans sa liste close, sous une clé qu'il détenait. Sinon refus.
- **R8** Envoi : le téléphone relit d'abord le registre et chiffre toujours avec la clé la plus récente.
- **R9** Retrait d'un membre : le signataire crée la nouvelle clé et la dépose pour chaque restant. Départ
  volontaire : le partant ne la crée pas (il la connaîtrait) ; le restant au **plus petit identifiant** le fait.
- **R10** Une clé de foyer n'est acceptée que d'un auteur **membre du registre actuel**.
- **R11** Le partant garde ce qu'il a déjà vu (A8) et ne lit plus rien de nouveau.

## 9. Attaques testées (`ServeurMalveillantTest`, 17 tests, toutes détectées)

| Attaque du serveur | Parade |
|---|---|
| Remplacer le cadenas de l'invité (« homme du milieu ») | preuve HMAC (§4) |
| Inventer un invité | preuve impossible sans le secret |
| Donner un faux registre au nouvel arrivant | empreinte de l'inviteur dans le lien (R2) |
| Enfermer pour un membre une clé que le serveur connaît | signature de l'auteur (§6, R10) |
| Changer les colonnes d'une dépense (version, auteur, supprimée) | en-tête signé (R6) |
| Modifier un octet chiffré | sceau GCM + signature |
| Rejouer une ancienne version / ressusciter une dépense supprimée | R6 |
| Déplacer une dépense vers un autre foyer | en-tête signé |
| Retirer un membre en douce (au nom d'un membre) | signature du registre |
| Ajouter un membre en douce | signataire non membre |
| Remplacer le cadenas d'un membre dans le registre | règle de passage |
| Revenir à une ancienne liste | R4 |
| Montrer deux listes différentes | R5 |
| Livrer les dépenses dans le désordre | versions : même résultat |
| Changer un cadenas dans `telephones` après coup | R3 : sans effet |
| Membre retiré qui écrit avec l'ancienne clé | R7 (liste close) |

## 10. Limites et points ouverts

1. **Cacher** des données (ne plus transmettre une dépense, un registre) reste possible : c'est un refus de
   service, pas une falsification. R4 détecte le retour en arrière ; une vérification « tous les membres voient
   la même version » (comparaison d'empreinte) est possible plus tard.
2. **Liste close** : si le signataire d'un retrait n'avait pas encore reçu la dernière dépense du partant,
   elle est perdue pour tous (de façon identique pour tous). Si un téléphone détenait une version plus
   récente que celle de la liste, il garde la sienne.
3. **Nouvel arrivant** : il lit les dépenses sous la clé en cours (donc l'historique depuis le dernier départ),
   pas les plus anciennes. À décider avec les écrans (8.1c) : faut-il lui donner tout l'historique ?
4. **Pas de confidentialité persistante** (« forward secrecy ») au sein d'une même clé : un téléphone volé et
   déverrouillé révèle les dépenses sous les clés qu'il détient. Accepté en v1 (MLS écarté, E.5).
5. Métadonnées visibles du serveur : comptes, foyers, nombre, taille et dates des dépenses, auteurs (déjà notés
   au lot S3-1, AIPD E.8).
6. *Fait au lot S3-4 (DA-015)* : table du registre (une ligne par foyer et version, versions sans trou ; un
   membre parti ne lit que les versions publiées jusqu'à son départ) ; fonction `publier_registre`, qui met à jour
   l'état des membres en même temps. Les dépôts de clé et les dépenses ne sont acceptés que de membres actifs.
7. *Vérifié au lot S3-4 (DA-015)* : Android 12 n'offre ni la création de clé X25519 ni Ed25519 ; ces deux courbes
   passent donc toujours par BouncyCastle (Android et PC). Cas de référence inchangés.
8. **Revue indépendante** de ce document et du code avant la vraie application (bloc F).
