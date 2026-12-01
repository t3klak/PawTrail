<p align="center">
  <img src="docs/screenshots/logo.png" width="120" alt="PawTrail logo: a white paw on an orange circle">
</p>

# 🐾 PawTrail – Dog Walk Tracker

PawTrail is an Android app for dog owners who want to know whether their dogs are getting enough exercise. It records each walk's **GPS route, time, distance, steps and weather**, links the walk to one or more dogs, and tracks every dog against its own daily walking goal.

Built in **Kotlin** with **Jetpack Compose** and a local **Room** database, so the whole walk history works offline.

> Coursework project for Mobile Software Development (TU Dublin, TU857/3), CA 2026.

---

## Screenshots

| Home | Live Walk | Save Walk | Walk Details |
| :---: | :---: | :---: | :---: |
| ![Home](docs/screenshots/home.png) | ![Live Walk](docs/screenshots/live_walk.png) | ![Save Walk](docs/screenshots/save_walk.png) | ![Walk Details](docs/screenshots/walk_details.png) |

| Trails | My Dogs | Dog Profile | Polish |
| :---: | :---: | :---: | :---: |
| ![Trails](docs/screenshots/trails.png) | ![My Dogs](docs/screenshots/my_dogs.png) | ![Dog Profile](docs/screenshots/dog_profile.png) | ![Polish](docs/screenshots/polish.png) |

| Add Dog | Edit Dog |
| :---: | :---: |
| ![Add Dog: Save stays disabled until the dog has a name](docs/screenshots/add_dog.png) | ![Edit Dog with the chart colour picker](docs/screenshots/edit_dog.png) |

---

## Features

- **Live walk tracking** – records the route with GPS, adds up the distance and draws the route on Google Maps as you walk.
- **Step counter** – counts steps on each walk with the phone's hardware step sensor.
- **Live weather** – current weather on the home screen from the Open-Meteo API, and the weather saved with every walk.
- **Several dogs per walk** – pick which dogs came, and choose mood labels for each dog (Happy, Energetic, Barky, Tired…).
- **Walk history** – a scrollable list of walks; open one to see its route, stats, weather, moods and notes, then edit or delete it.
- **Weekly chart** – a hand-drawn Canvas chart of minutes walked each day this week, one colour per dog, with each dog's daily goal as a dashed line.
- **Trails** – save a walk's route as a named trail, mark favourites (shown first) and view the route again on a map.
- **Dog profiles** – totals per dog, how often it met its goal over the last 7 and 30 days, and its walk history.
- **Walk reminders** – a daily notification when a dog hasn't reached its goal, e.g. *"Ozzie has only walked 10 of 45 minutes today."*
- **English and Polish** – the whole app follows the phone's language.
- **Accessible** – content descriptions, spoken summaries for the chart and maps, and no information shown by colour alone.

---

## Tech stack

| Area | Used |
| --- | --- |
| Language / UI | Kotlin 2.2.10, Jetpack Compose (BOM 2026.02.01), Material 3 |
| Architecture | MVVM – ViewModels with `StateFlow`, Room `Flow`s collected with `collectAsStateWithLifecycle` |
| Database | Room 2.8.5 + KSP 2.3.4 (4 tables, version 4 with migrations) |
| Navigation | Navigation Compose 2.10.0 (bottom bar + 7 screens) |
| Location / Maps | Play Services Location 21.4.0, Maps Compose 6.12.0 |
| Sensors | `TYPE_STEP_COUNTER` |
| Networking | Retrofit 3.0.0 + Gson, [Open-Meteo](https://open-meteo.com/) (no API key needed) |
| Background work | WorkManager 2.12.0 |
| Build | Android Studio Quail 2026.1.1 Patch 2, AGP 9.2.1, compileSdk 37.1, targetSdk 36, minSdk 33 |

---

## Screens

| Screen | What it does |
| --- | --- |
| **Walks** (home) | Weather card, weekly chart, your dogs and the walk history list |
| **Live Walk** | Timer, steps, distance and the route on a live map |
| **Save Walk** | Pre-filled time, distance and weather; pick the dogs, their moods and add notes |
| **Walk Details** | Route map, stats, weather, moods and notes; edit, delete or save as a trail |
| **Trails** | Saved routes, favourites first, tap to show the route |
| **My Dogs** | Add, edit and delete dogs, set daily goals and chart colours |
| **Dog Profile** | One dog's totals, goal progress and walk history |

---

## Database

```
dogs ──1───N── walk_dogs ──N───1── walks          trails
                (mood labels)                     (saved copy of a walk's route)
```

| Table | Holds |
| --- | --- |
| `dogs` | name, breed, birth year, daily goal (minutes), chart colour |
| `walks` | date, duration, distance, steps, route (`lat,lng;…` text), weather, notes |
| `walk_dogs` | links walks and dogs (many-to-many), plus each dog's moods on that walk |
| `trails` | name, route, distance, duration, favourite flag, source walk |

Saving and editing a walk with its dogs runs in a single `@Transaction`. Deleting a walk removes its dog links with `CASCADE`.

---

## Getting started

1. **Clone** the repository and open it in Android Studio (Quail 2026.1.1 Patch 2 or newer).
2. **Get a Google Maps API key** from the [Google Cloud Console](https://console.cloud.google.com/) with the **Maps SDK for Android** enabled.
3. **Add the key** to `local.properties` in the project root (this file is git-ignored, so the key is never committed):
   ```properties
   MAPS_API_KEY=your_key_here
   ```
   The Secrets Gradle plugin passes it into the manifest at build time.
4. **Sync Gradle and run** on an emulator or a phone running Android 13 (API 33) or newer.

**Testing on the emulator**
- GPS: *Extended controls → Location → Routes → Play route* to simulate a walk.
- Steps: the emulator has no step sensor, so steps show "–". Use a real phone to see steps counted.
- Reminders: the daily check runs at about 18:00; it can be seen in *App Inspection → Background Task Inspector*.

**Permissions used:** location (walk route), physical activity (steps), notifications (reminders), internet (weather and maps).

---

## Project structure

```
app/src/main/java/com/example/pawtrail/
├── data/          Room entities, DAOs and AppDatabase (migrations)
├── model/         ViewModels and the dog profile calculations
├── navigation/    PawTrailApp – NavHost, routes, top and bottom bars
├── network/       Open-Meteo Retrofit service
├── location/      Location permission helpers
├── sensors/       Step counter permission + RegisterSensors
├── reminders/     WorkManager daily reminder and notifications
└── ui/            Compose screens, chart, pickers, theme
```

---

## Known limitations

- GPS tracking pauses when the app is in the background (a foreground service would be needed).
- Walks of a deleted dog are kept and show as "Unknown Dog" if no other dog was on them.
- The reminder runs at *about* 18:00, as Android batches background work.
- The step counter needs a real device.

---

## Credits

- Built on the module's lab examples: Room (Week 8), Networking (Week 9), Sensors (Week 10) and Location (Week 11).
- Colour scheme from [Material Theme Builder](https://material-foundation.github.io/material-theme-builder/); icons from Material Icons via Vector Asset Studio.
- Weather data by [Open-Meteo.com](https://open-meteo.com/).
- AI assistance (Gemini in Android Studio and Claude) is documented in the project report and referenced in the code with `// Reference: GenAI see prompt N in report`.
