# Mi Nevera 🧊

**Mi Nevera** is a native Android app that keeps track of what's in your fridge and when it expires. Open the scanner and point the camera at each product you have, or are about to put away: it reads the barcode, then the printed expiry date, and moves on to the next one by itself. No typing, no adding products one by one. The home screen then tells you what to eat first, and a daily reminder warns you before anything goes off.

[![CI](https://github.com/DavidSevillano/mi-nevera/actions/workflows/ci.yml/badge.svg)](https://github.com/DavidSevillano/mi-nevera/actions/workflows/ci.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-blue?logo=kotlin)
![Compose](https://img.shields.io/badge/Jetpack-Compose-orange?logo=jetpackcompose)
![Material3](https://img.shields.io/badge/Material-3-purple?logo=materialdesign)
![minSdk](https://img.shields.io/badge/minSdk-26-green?logo=android)

---

## 📱 Screenshots

| Home | Scanning | Product | Review | Saved | Shopping list |
|:---:|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/home.png" width="140" alt="Home screen with the traffic-light summary"/> | <img src="docs/screenshots/scan.png" width="140" alt="Scanner reading an expiry date"/> | <img src="docs/screenshots/detail.png" width="140" alt="Product card"/> | <img src="docs/screenshots/review.png" width="140" alt="Review before saving"/> | <img src="docs/screenshots/done.png" width="140" alt="Products saved summary"/> | <img src="docs/screenshots/shopping.png" width="140" alt="Shopping list"/> |

**Dark mode**, following the phone:

| Home | Scanning | Product | Review | Saved | Shopping list |
|:---:|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/dark/home.png" width="140" alt="Home screen in dark mode"/> | <img src="docs/screenshots/dark/scan.png" width="140" alt="Scanner in dark mode"/> | <img src="docs/screenshots/dark/detail.png" width="140" alt="Product card in dark mode"/> | <img src="docs/screenshots/dark/review.png" width="140" alt="Review in dark mode"/> | <img src="docs/screenshots/dark/done.png" width="140" alt="Products saved summary in dark mode"/> | <img src="docs/screenshots/dark/shopping.png" width="140" alt="Shopping list in dark mode"/> |

---

## ✨ Features

- 📷 **Batch scanning:** the camera stays open the whole time. Barcode first, then the expiry date, then the next product. A tray at the bottom shows what you have scanned so far.
- 🔳 **Date inside the code:** the new square GS1 DataMatrix codes, the long GS1-128 codes on meat and fish and QR codes with a GS1 link carry the expiry date. One scan adds the product with its date, and the same product with another date becomes a row of its own.
- 🔢 **One item with a quantity:** four identical yogurts are one row with `×4`. Tap **+1** instead of scanning the same thing again and the count on its picture goes up; the same barcode left in front of the camera is never counted twice. Same product with another date? Tap **Otra fecha** and only that date is scanned, as a row of its own. Already saved? Open the product and tap **Separar con otra fecha** to give some of its units another date.
- 📭 **Opened packs:** tap **Lo he abierto** on a product and choose how many days it lasts once open. The date becomes the earlier of that and the one on the pack, only one unit is opened if there are several, and the app remembers the days for that product next time. The list marks it as **Abierto**.
- 🥬 **No barcode:** tap **Sin código**. Your own products come first and are one tap away; fresh food from a grid (lettuce, chicken, bread…) gets a sensible estimated date you can change later. **Crear producto** makes a product with its name, picture and place, either with the date on the pack (eggs) or lasting a number of days (meat from the butcher), and keeps it for next time. **Tapper** does the same for home cooking: four days in the fridge, three months in the freezer.
- 🔁 **My products:** everything you have saved before is one tap away. Pick it from the list and only its date is left to scan; scanning its barcode again brings back the name and picture you gave it.
- 🖼️ **Choose the picture:** tap a product's picture to pick a photo found by its name on Open Food Facts, take one with the camera, choose one from the gallery or use an emoji.
- ✅ **Review before saving:** every product in one list. Only the dates the app is not sure about are highlighted in amber. A date read wrong can also be fixed straight away by tapping it in the scanner tray.
- 🚦 **Clear at a glance:** a sentence at the top says whether anything expires this week, and every product shows how long it has left ("Quedan 5 días", "Quedan 5 meses") in traffic-light colours: red to eat now, amber this week, green for later. Filters for fridge, freezer and pantry.
- 🗄️ **The right place on its own:** frozen food goes to the freezer, jams, preserves, drinks and sweets to the pantry, the rest to the fridge, from the product's Open Food Facts categories.
- 🔔 **Daily reminder:** one notification a day, at the time you choose, listing what expires today and tomorrow. If the phone blocks notifications, the bell turns red and crossed out and takes you to turn them back on.
- 📊 **Food saved this month:** every product marked as eaten before its date counts as saved; thrown away ones count too.
- 🚫 **No camera? No problem:** if the permission is denied, products can still be added by hand.
- 🌙 **Dark mode:** the app follows the phone. With dark mode on, every screen turns dark and keeps the traffic-light colours easy to read.
- 📱 **Home-screen widget:** what expires first and how long it has left, in the same traffic-light colours, without opening the app.
- 🛒 **Shopping list:** jot down what is running out, or tap **Añadir a la lista de la compra** on a product. Tick things off at the shop; when you save what you scanned, it comes off the list by itself.
- 🎙️ **Voice:** tap the microphone and say "añade 4 yogures, caducan el 12 de diciembre", "añade leche y pan, caducan el viernes" or "quita un yogur de la nevera". Several products can go in one sentence, and **Añadir más** keeps adding to the same list before saving. Speech becomes text with the phone's own recogniser (offline when its language pack is installed) and the sentence is read by the app itself, with no AI service. It shows what it understood before changing anything.
- 👨‍👩‍👦 **Shared fridge:** create a shared fridge and give its 6-letter code to whoever lives with you. Both phones then show the same fridge: what one adds, takes out or changes appears on the other within seconds. It works offline and catches up when the connection is back; history and stats stay on each phone.

---

## 🔍 How the expiry date is read

Reading a date from a curved yoghurt lid under kitchen lighting is the hard part, so it is done in three steps, all on the device:

1. **ML Kit text recognition** returns the lines of text in each camera frame.
2. **`ExpiryDateParser`** finds every date in those lines (`12/01/27`, `12.01.2027`, `12 ENE 2027`, `01/2027`…), fixes common OCR mistakes (`O`→`0`, `I`→`1`…), and throws away anything that looks like a **lot number** or a **production date** (`LOTE`, `ENV.`, `FAB.`…). Dates next to words like `CAD` or `CONSUMIR PREFERENTEMENTE` win. If it is still unsure, the date is marked as *low confidence* and the review screen asks you to check it.
3. **`ConsensusFilter`** only accepts a barcode or a date once it has been read the same on **three consecutive frames**, so a single misread frame never becomes a product.

Product names, brands and pictures come from [Open Food Facts](https://world.openfoodfacts.org/) and are cached locally. The lookup never blocks scanning: if the network is slow or off, you keep scanning and the name is filled in when it arrives (or you type it).

---

## 🏗️ Architecture

MVVM with unidirectional data flow: each screen has a `ViewModel` that exposes a single `StateFlow<UiState>`, and stateless Composables that receive that state and callbacks, which keeps every screen testable without a device.

```
 Composable screen  ──events──▶  ViewModel  ──▶  Repository / use case  ──▶  Room · Open Food Facts · DataStore
        ▲                            │
        └────── StateFlow<UiState> ◀─┘
```

Code is organised **by feature**, each with its own layers:

```
com.burixer85.minevera
├── core/        models, urgency rules, Room database, repository, sync with the shared fridge, DI modules, theme and shared components
├── home/        list grouped by urgency, search and location filters
├── detail/      edit a product, mark it as eaten or thrown away
├── scan/        camera, ML Kit analyzer, date parser, frame consensus, Open Food Facts lookup
├── image/       change a product's picture: Open Food Facts photo search, camera, gallery, emoji
├── review/      confirm every scanned product before saving
├── done/        "saved" summary and monthly stats
├── reminders/   WorkManager daily reminder and notification time
├── share/       share the fridge with a 6-letter code
└── navigation/  type-safe routes with Navigation Compose
```

---

## 🛠 Tech stack

- **Language:** Kotlin 2.0 · Coroutines & Flow
- **UI:** Jetpack Compose · Material 3 · Navigation Compose (type-safe `@Serializable` routes) · Coil · Glance (home-screen widget)
- **Architecture:** MVVM · Hilt for dependency injection
- **Camera & vision:** CameraX · ML Kit Barcode Scanning · ML Kit Text Recognition (bundled, works offline)
- **Data:** Room · DataStore · Ktor client + kotlinx.serialization (Open Food Facts API)
- **Background work:** WorkManager with Hilt workers
- **Sync:** Firebase Cloud Firestore (with its offline cache) and anonymous Firebase Authentication, optional at build time
- **Testing:** JUnit 4 · kotlinx-coroutines-test · Turbine · Robolectric · Compose UI tests · Ktor MockEngine
- **CI:** GitHub Actions running lint, unit tests and a debug build on every push and pull request to `main`

---

## 🧪 Tests

365 unit and UI tests run on the JVM, no emulator needed:

```bash
./gradlew testDebugUnitTest
```

They cover the date parser (separators, month names, lot and production dates, OCR fixes), frame consensus, urgency and monthly statistics, the Room repository (merging quantities, consuming the last unit), the Open Food Facts clients (product lookup and photo search), the database migrations, the sync with the shared fridge (pending changes, deletions, changes from the other phone, lost connections), every ViewModel (including scan timing, such as ignoring a barcode until it leaves the camera), the WorkManager reminder schedule and the main screens with Compose UI tests on Robolectric.

---

## 🔒 Privacy

Camera frames are processed on the phone and never stored or uploaded. The only data that leaves the device is the barcode number, sent to Open Food Facts to get the product name, and the product name when you look for a picture. Photos you take or pick stay inside the app. If you share the fridge, its items (names, dates, quantities, places and internet pictures) are kept in the shared fridge in Firebase so the other phones can see them; pictures from your gallery are never sent. Nobody needs an account, and there are no ads or analytics.

---

## ▶️ Build

Requirements: Android Studio (or JDK 17+) and the Android SDK.

```bash
git clone https://github.com/DavidSevillano/mi-nevera.git
cd MiNevera
./gradlew installDebug
```

Debug builds show a *Cargar datos de ejemplo* (load sample data) button on the empty home screen to try the app without scanning.

### Shared fridge (optional)

The build works without Firebase; it just has no sharing. To turn sharing on, use your own Firebase project:

1. Create a project in the [Firebase console](https://console.firebase.google.com/).
2. In **Authentication**, enable the **Anonymous** sign-in method.
3. Create a **Cloud Firestore** database and replace its rules with [`firestore.rules`](firestore.rules).
4. Add an Android app with the package name `com.burixer85.minevera`, and copy three values from its `google-services.json` into `local.properties` (which is not committed):

```properties
firebase.apiKey=...        # client > api_key > current_key
firebase.appId=...         # client > client_info > mobilesdk_app_id
firebase.projectId=...     # project_info > project_id
```

---

## 👤 Author

**BuriDeveloper**
- **LinkedIn:** [My LinkedIn profile](https://www.linkedin.com/in/david-sevillano-domínguez-a7a432244/)

---

## 📄 License

This project is licensed under the MIT License, see [LICENSE](LICENSE). Product data from Open Food Facts is available under the [Open Database License](https://opendatacommons.org/licenses/odbl/1-0/).
