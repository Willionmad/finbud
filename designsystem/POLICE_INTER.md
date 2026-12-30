# Police Inter : provenance (DA-022)

| | |
|---|---|
| Police | **Inter 4.1**, version « variable » (une seule police couvre toutes les graisses, de 100 à 900) |
| Auteurs | The Inter Project Authors, <https://github.com/rsms/inter> |
| Licence | **SIL Open Font License 1.1** (OFL) : usage, intégration dans une application et redistribution autorisés, y compris commercialement ; interdiction de vendre la police seule ou de publier une version modifiée sous le nom « Inter » |
| Téléchargée le | 30/12/2026, depuis la page des versions publiées du projet (`Inter-4.1.zip`, SHA-256 `9883fdd4a49d4fb66bd8177ba6625ef9a64aa45899767dde3d36aa425756b11e`) |
| Fichier repris | `InterVariable.ttf` → `src/commonMain/composeResources/font/inter_variable.ttf` (879 708 octets) |
| SHA-256 de la police | `4989b125924991b90d05b2d16e0e388c48f7d5bb8b30539bbf9c755278d0ccaf` |
| Licence jointe | `LICENSE.txt` → `src/commonMain/composeResources/files/licences/inter-ofl.txt` |
| SHA-256 de la licence | `262481e844521b326f5ecd053e59b98c8b2da78c8ee1bdbb6e8174305e54935a` |

La police est **embarquée** dans l'application : aucun téléchargement au lancement (privacy-first, V2_03 §3),
et l'affichage est le même sur tous les téléphones.

Les **chiffres tabulaires** (option `tnum` de la police) sont activés sur tous les styles de texte : chaque chiffre
a la même largeur, donc les montants restent alignés dans les listes (vérifié par `TypographieTest`).

Pour mettre la police à jour : télécharger la nouvelle version depuis le dépôt officiel, remplacer les deux
fichiers, mettre à jour ce tableau (version, tailles, empreintes) et réenregistrer les captures
(`./gradlew :designsystem:testAndroidHostTest -Pfinbud.captures=enregistrer`), puis les relire une à une.

L'écran « Licences » de l'application (étape des Réglages) affichera le texte de `inter-ofl.txt`, comme l'exige l'OFL.
