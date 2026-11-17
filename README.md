# Moodtracker

Application Android de suivi d'humeur, en Material You (Material 3, couleurs dynamiques).

## Fonctionnalités

- **5 humeurs** : très mal, mal, bof, bien, très bien, avec les icônes Material Symbols « sentiment ».
- **Note du jour** : un texte libre par jour.
- **Calendrier** coloré par humeur, navigation par mois (flèches ou balayage), point sous les jours qui ont une note. Toucher un jour ouvre l'éditeur pour le remplir ou le modifier.
- **Statistiques** : jours notés, humeur moyenne, série en cours et meilleure série, répartition des humeurs (30 jours, année, tout), et « année en pixels ».
- **Rappel quotidien** à l'heure choisie (20h par défaut). Il n'est envoyé que si la journée n'est pas encore notée. À la minute près si l'autorisation « Alarmes et rappels » est accordée (proposée dans les Réglages sur Android 14+), sinon dans les 10 minutes.
- **Widget d'écran d'accueil** : un geste pour noter l'humeur du jour. Il suit les couleurs du fond d'écran sur Android 12 et plus.
- **Verrouillage** par empreinte, visage ou code du téléphone. Il se réactive après 30 s en arrière-plan.
- **Sauvegarde Google Drive** :
  - automatique via la sauvegarde Android du compte Google (Auto Backup), restaurée à la réinstallation ou sur un nouveau téléphone ;
  - manuelle : export ou restauration d'un fichier JSON via le sélecteur de fichiers, où Google Drive apparaît.

Toutes les données restent sur le téléphone : aucun compte, aucun serveur.

## Compiler

Prérequis : Android Studio (il fournit le JDK et le SDK Android).

1. Ouvrir ce dossier dans Android Studio et laisser la synchronisation Gradle se terminer.
2. Brancher le téléphone (débogage USB activé) ou lancer un émulateur, puis cliquer sur Run.

En ligne de commande, avec le JDK d'Android Studio :

```bash
JAVA_HOME="C:/Program Files/Android/Android Studio/jbr" ./gradlew assembleRelease
```

Le projet doit rester sur un disque local. Sur un lecteur réseau (partage SMB comme `D:`), Java voit le dossier en lecture seule et Gradle refuse de configurer le projet.

L'APK se trouve dans `app/build/outputs/apk/release/app-release.apk`. Il est signé avec la clé de débogage, ce qui suffit pour l'installer sur ses propres appareils. Pour le Play Store, il faut configurer une vraie clé de signature dans `app/build.gradle.kts`.

## Tests

```bash
JAVA_HOME="C:/Program Files/Android/Android Studio/jbr" ./gradlew testDebugUnitTest
JAVA_HOME="C:/Program Files/Android/Android Studio/jbr" ./gradlew connectedDebugAndroidTest
```

- `app/src/test` (JVM, 22 tests) : statistiques et séries, calcul de l'heure du rappel (y compris changements d'heure), dates en français, affichage du widget selon le verrouillage.
- `app/src/androidTest` (émulateur ou téléphone, 29 tests) : base Room (dont notes contenant du SQL), dépôt de données, format de sauvegarde avec le vrai parseur JSON d'Android (fichiers invalides, trop gros, dates hors limites, notes trop longues), éditeur Compose, et parcours complet Aujourd'hui → Calendrier → Stats.

La seconde commande installe l'app de debug sur l'appareil connecté puis la désinstalle : ses données sont effacées.

## Sécurité et confidentialité

- Aucune permission Internet : l'app ne peut rien envoyer sur le réseau. Les données ne sortent que par la sauvegarde Android (chiffrée de bout en bout par Google quand le téléphone a un code) et par l'export manuel.
- L'export JSON n'est pas chiffré : le garder dans un endroit privé.
- Une sauvegarde restaurée est traitée comme une entrée non fiable : taille limitée à 10 Mo, 40 000 jours, notes de 5 000 caractères, dates entre 1900 et demain, version du format vérifiée.
- Verrouillage : l'état « déverrouillé » ne survit pas à l'arrêt du processus ; avec le verrou actif, le widget enregistre l'humeur sans jamais l'afficher et la miniature des applis récentes est masquée (Android 13+).
- Seuls l'écran principal et le récepteur du widget sont exportés ; les PendingIntent sont immuables ; toutes les requêtes Room sont paramétrées.
- Dépendances vérifiées sans vulnérabilité connue dans la base OSV (novembre 2026).

## Technique

| Élément | Choix |
| --- | --- |
| Langage, UI | Kotlin 2.4, Jetpack Compose, Material 3 |
| Build | AGP 9.5 (Kotlin intégré), Gradle 9.6, compileSdk 37, minSdk 26 (Android 8) |
| Données | Room (une ligne par jour), DataStore pour les réglages |
| Rappel | AlarmManager (exacte si autorisée, sinon fenêtre de 10 min) et notification |
| Widget | Jetpack Glance (WorkManager 2.12 épinglé) |
| Verrou | AndroidX Biometric |

Structure du code (`app/src/main/java/fr/moodtracker`) :

- `data/` : humeurs, base Room, réglages, format de sauvegarde, calcul des statistiques
- `ui/` : écrans Aujourd'hui, Calendrier, Stats, Réglages, verrouillage, thème
- `reminder/` : planification et affichage du rappel
- `widget/` : widget Glance
- `security/` : verrouillage biométrique

Les icônes sont les Material Symbols Rounded de Google (licence Apache 2.0), converties en drawables vectoriels pour servir à la fois à l'app et au widget.

Note R8 : AGP 9 active par défaut le mode strict de R8 (`android.r8.strictFullModeForKeepRules`), où une règle `-keep` ne conserve plus implicitement le constructeur. `app/proguard-rules.pro` ajoute donc les constructeurs dont Glance et WorkManager ont besoin par réflexion ; sans eux, le widget reste bloqué sur son écran de chargement en release.
