# MediaFlow

Lecteur multimédia Android léger et épuré développé en **Java** et **XML** avec un thème **Dark Navy**, permettant de parcourir les médias récents, vidéos et audios, de filtrer/trier les listes et de lancer la lecture avec gestion de playlist, boucle et maintien de l'écran allumé.

---

## Fonctionnalités principales

* **Navigation par onglets :** Accès rapide aux sections **Récents**, **Vidéos** et **Audios** via une barre supérieure partagée (`BaseTabActivity`).
* **Chargement des médias de l'appareil :** Récupération des fichiers audio et vidéo via `MediaStore` (`MediaStoreHelper`), avec repli automatique sur un jeu de données fictif (`MockMediaRepository`) si aucun média n'est trouvé ou si les permissions sont refusées.
* **Lecteur audio (`AudioPlayerActivity`) :**
    * Lecture/pause, arrêt (`Stop`), avance/recul de 10 secondes (`+10s` / `-10s`) et barre de progression (`SeekBar`).
    * Gestion de la playlist transmise par `Intent` (`uris`, `titles`, `subtitles`, `durations`, `index`) avec enchaînement automatique vers la piste suivante.
    * Gestion du focus audio (`AudioManager` / `AudioFocusRequest`), mode répétition (`Répéter`) et maintien de l'écran allumé (`Écran allumé`).
* **Lecteur vidéo (`VideoPlayerActivity`) :**
    * Lecture vidéo via `VideoView` avec badge de statut (`EN LECTURE`, `EN PAUSE`, `ARRÊTÉ`, `TERMINÉ`), `SeekBar`, contrôles `Play/Pause`, `Stop`, `-10s` / `+10s`, répétition et maintien de l'écran allumé.
    * Support de la playlist (enchaînement automatique vers la vidéo suivante) et sauvegarde d'état (`onSaveInstanceState`).
* **Recherche et tri :** Filtrage par titre ou sous-titre/artiste (`showSearchDialog` + `MediaFilterHelper`) et tri (`SORT_DEFAULT`, `SORT_TITLE_ASC`, `SORT_DURATION_DESC`).

---

## Architecture du projet

```text
app/src/
├── main/
│   ├── java/com/example/mediaflow/
│   │   ├── BaseTabActivity.java         # Navigation entre onglets, permissions médias, menus, ouverture des lecteurs
│   │   ├── RecentActivity.java          # Onglet des médias récents
│   │   ├── VideoActivity.java           # Onglet vidéos (filtrage, tri, ouverture playlist vidéo)
│   │   ├── AudioActivity.java           # Onglet audios (filtrage, tri, ouverture playlist audio)
│   │   ├── AudioPlayerActivity.java     # Lecteur audio complet avec focus audio et playlist
│   │   ├── VideoPlayerActivity.java     # Lecteur vidéo complet avec playlist et sauvegarde d'état
│   │   ├── MediaItem.java               # Modèle de données d'un média (URI, titre, durée, type, état actif)
│   │   ├── MediaAdapter.java            # Adaptateur RecyclerView pour les listes de médias
│   │   ├── MediaStoreHelper.java        # Requêtes MediaStore et formatage des durées
│   │   ├── MockMediaRepository.java     # Données de secours / aperçu
│   │
│   └── res/
│       ├── layout/                      # Layouts XML (onglets, lecteurs audio/vidéo, items RecyclerView)
│       ├── drawable/                    # Icônes et arrière-plans (thème Dark Navy)
│       ├── menu/                        # Menus contextuels des éléments médias
│       └── values/                      # Couleurs, thèmes et dimensions
│
└── test/java/com/example/mediaflow/     # Tests unitaires locaux JUnit 4
    ├── MediaItemTest.java
    ├── MediaFilterHelperTest.java
    └── MockMediaRepositoryTest.java