# FinBud

Application de budget personnel et de couple, **privacy-first** : aucune connexion bancaire, données chiffrées
sur le téléphone. Android d'abord (Android 12 minimum), iOS ensuite.

## Carte du projet

| Dossier | Rôle |
|---|---|
| `core/money` | L'argent en centimes entiers : calculs vérifiés, arrondis, répartitions, affichage |
| `core/time`, `core/model`, `core/domain` | Dates, objets du métier, règles de calcul (à partir de l'étape 4) |
| `data/…` | Base chiffrée, clés, synchronisation du foyer, lecture des tickets, réglages |
| `designsystem` | Jetons de design, police Inter, composants (lot 2) |
| `app-android` | La coque Android qui démarre l'application |
| `build-logic` | Les règles de construction communes et les contrôles maison |
| `config/detekt` | Réglages de l'analyse du code |
| `docs/` | Registre des décisions d'architecture, notes de lot, protocole du foyer |

## Vérifier et installer

```
./gradlew check assembleDebug          # tout vérifier (doit être vert)
./gradlew :app-android:installDebug    # installer sur le téléphone branché
```

Règles de travail : voir [`CLAUDE.md`](CLAUDE.md).
