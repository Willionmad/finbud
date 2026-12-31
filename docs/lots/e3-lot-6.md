# Note de lot — Étape 3, lot 6 : verrouillage, écrans Sécurité (6.3) et déverrouillage (6.3b)

*Branche `travail/e3-lot-6`, 31/12/2026. Tests sur le Pixel faits le 31/12. Validé par l'utilisateur le 31/12 (DA-031 à DA-034 acceptées).*

## En une phrase

On peut maintenant **activer le code FinBud depuis l'application** (Profil → Sécurité), choisir l'empreinte et le
délai de verrouillage ; quand FinBud se verrouille, l'écran « FinBud est verrouillé » demande le code ou le doigt, et
la clé de la base est **effacée de la mémoire**.

## Ce qui a été fait

1. **Écran Sécurité (6.3)**, d'après la maquette F10 :
   - **Code de sécurité** : interrupteur ; à l'activation, la feuille « Avant de choisir votre code » rappelle
     qu'un code oublié sans sauvegarde fait perdre les données (bouton « Faire une sauvegarde d'abord » vers
     l'écran 6.4, encore vide) ; puis choix du code (**6 chiffres proposés**, 4 possibles) et confirmation ;
   - **Modifier mon code** : le code actuel d'abord, puis le nouveau deux fois ;
   - **Désactiver** : le code actuel est exigé ;
   - **Biométrie** : possible seulement avec un code, grisée si le téléphone n'a pas d'empreinte enregistrée ;
   - **Verrouiller après** : Immédiatement, 1 min (proposé), 5 min, 15 min ;
   - **Masquer les montants à l'ouverture** : réglage enregistré, l'accueil s'en servira quand il existera ;
   - **Widget** : affiché grisé « Bientôt ».
2. **Écran de déverrouillage (6.3b)**, d'après la maquette L1 : Mascotte, points du code, pavé numérique en bas avec
   **touche d'empreinte** ; la fenêtre d'empreinte s'ouvre d'elle-même en arrivant sur l'écran. Messages : « Code
   incorrect », dès le 3e essai faux « il vous reste N essais », puis compte à rebours, « prochaine attente » et
   « Rien n'est effacé ». Pendant l'attente, le pavé est grisé.
3. **Verrouillage après le délai** (DA-031) : quand on quitte FinBud, une minuterie le verrouille au bout du délai ;
   au retour, le temps passé dehors est vérifié avant d'afficher quoi que ce soit. Verrouiller = base fermée, **clé
   mise à zéro** (et sa copie donnée à SQLCipher aussi).
4. **Horloge qui ne recule jamais** (DA-032, point 72) : avancer l'heure du téléphone ne raccourcit plus l'attente
   après des codes faux ; un redémarrage ne l'efface pas non plus.
5. **Défaut du lot 5 corrigé** (DA-033) : changer de code détruisait l'ancienne clé **avant** d'écrire la nouvelle
   enveloppe ; une coupure à ce moment-là aurait perdu les données. Maintenant, deux clés alternent et l'ancienne
   n'est détruite qu'**après**. Le fichier retient aussi la longueur du code (4 ou 6 points sur 6.3b).
6. **Design system** : icône d'empreinte ; pavé numérique avec touche d'empreinte et état grisé (apparence actuelle
   inchangée).

## Ce qui n'est PAS dans ce lot

« Code oublié ? » (étape 10) ; effet réel de « Masquer les montants » (avec l'accueil) ; widget ; blocage des captures
d'écran et de l'aperçu dans les applications récentes (écran 6.14, plus tard) ; contenu de l'écran 6.4 Sauvegarde.

## Choix à signaler

- La fenêtre d'empreinte **s'ouvre seule** sur 6.3b (un geste de moins) ; « Utiliser mon code » la ferme.
- **6 chiffres proposés** : V2_24 l'emporte sur la maquette, qui montrait 4 points.
- Les 4 délais sont **les uns sous les autres** : « Immédiatement » est trop long pour tenir sur une ligne.
- Après un déverrouillage, FinBud revient à l'accueil (comme sur la maquette L1).

## Vérifications

- Tests sur le PC : 14 de logique des écrans, 10 d'écran (captures clair, sombre, daltonien, grand texte, français
  et anglais ; activer le code au doigt simulé), 6 de la minuterie, 10 des essais, 5 du fichier du code, 2 réglages.
- `./gradlew check assembleDebug :app-android:assembleRelease` : **tout vert** (après corrections de forme demandées
  par detekt et un test ajouté pour la couverture du noyau).
- **Taille** : version publiée 10,9 Mio (10,6 au lot 5).

## Sur le Pixel

1. **Installation par-dessus le lot 5**, puis **tests au doigt** de l'utilisateur : activer le code (avertissement,
   codes différents), **vraie empreinte**, verrouillage immédiat puis empreinte ou code, 5 codes faux puis attente,
   délai de 1 min, changement de langue sans verrouillage, modifier puis désactiver le code : **tout fonctionne**.
   La fenêtre d'empreinte créée avec le contexte de l'application (point laissé ouvert au lot 5) marche.
2. **Tests automatiques** : **38 sur 38 verts** (clé Appareil 9, Coffre et empreinte 15, base chiffrée 7, base
   verrouillée 7).
3. **Mesures** : code activé en **1,2 s**, ouvert en **1,0 s** ; clé du code dans la **puce StrongBox** ; réouverture
   de la base en 45 ms.
4. **Installation à part** après les tests : faite ; FinBud est resté installé, avec ses données.

## Glossaire

- **Verrouillage après délai** : FinBud ferme la base et efface sa clé quelques minutes après qu'on l'a quitté.
- **Temps depuis l'allumage** : compteur du téléphone qui avance même pendant le sommeil et qu'on ne peut pas régler.
- **Numéro d'allumage** : nombre de démarrages du téléphone, pour savoir s'il a redémarré entre deux essais.
- **Génération de clé** : FinBud alterne entre deux clés du Keystore pour ne jamais détruire la bonne trop tôt.
- **Feuille** : panneau qui monte du bas de l'écran (avertissement, saisie du code).
- **Compte à rebours** : temps restant avant de pouvoir réessayer un code.
- **Faux service** : imitation simple d'un service, pour tester un écran sans téléphone.
