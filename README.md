# AgriApp — Smart Agricultural Management & Farming Advisor

**AgriApp** is a modern, offline-first Android application designed to help farmers and agricultural managers in Kenya and East Africa manage crop cycles, track field activities, monitor input costs and sales revenue, receive location-based weather and AI-driven agronomic advice, and analyze market price trends.

---

## 🌟 Key Features

* **🌾 Crop & Field Management**: Track active crop cycles, planting dates, field acreage, growth stages, expected harvest timelines, and agronomic parameters (soil pH, optimal temperature, rainfall requirements).
* **📋 Task & Activity Logging**: Track weekly recommended growing steps, log field operations (fertilizing, weeding, spraying, harvesting), and set automated push notification reminders for pending tasks.
* **💰 Financial Tracking & ROI Analysis**: Record input costs (seeds, fertilizer, chemicals, labor, transport) and sale revenues. Automatically compute gross profit, net margins, ROI, and cost-per-acre breakdown.
* **🌤️ Weather Integration & Forecasts**: Real-time and 7-day weather forecasting using the Open-Meteo API. Caches local forecasts offline and provides adverse weather alerts for farming decisions.
* **🤖 AI Agronomic Advisory**: AI-assisted rule engine and Gemini integration to assess planting viability, diagnose crop conditions, and suggest optimal management practices based on regional climate data.
* **📈 Market Price Tracking & Forecasting**: Access historical monthly commodity market prices across regions, analyze price trends, and view forecast projections to sell at peak profitability.
* **📑 PDF Report Generation**: On-device PDF generation (`android.graphics.pdf.PdfDocument`) for farm performance reports, financial breakdowns, and crop summary sheets.
* **🔄 Offline-First Architecture & Sync**: Full offline functionality powered by Room DB and an Outbox sync engine (`SyncManager`, `PushSync`, `PullSync`, `WorkManager`) that seamlessly synchronizes changes with backend services when network connectivity is restored.

---

## 🏗️ Technical Architecture

AgriApp follows **Clean Architecture** principles combined with **MVVM (Model-View-ViewModel)** and an **Offline-First** design pattern:

```
┌─────────────────────────────────────────────────────────────┐
│                    Presentation Layer                       │
│    Jetpack Compose UI • ViewModels • Material 3 Components   │
└──────────────────────────────┬──────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────┐
│                       Domain Layer                          │
│     Use Cases • Domain Models • Business Logic & Rules      │
└──────────────────────────────┬──────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────┐
│                        Data Layer                           │
│  Repositories • Room Local Database • Ktor/Retrofit Remote  │
│       Outbox Writer • Sync Engine • DataStore Prefs         │
└─────────────────────────────────────────────────────────────┘
```

---

## 🛠️ Tech Stack & Libraries

* **Language**: [Kotlin 2.0 (K2 Compiler)](https://kotlinlang.org/)
* **UI Framework**: [Jetpack Compose](https://developer.android.com/jetpack/compose) with Material 3 design system
* **Dependency Injection**: [Dagger Hilt 2.52](https://dagger.dev/hilt/) + Hilt Work & Navigation Compose
* **Local Storage**: [Room Database 2.6.1](https://developer.android.com/training/data-storage/room) & [Jetpack DataStore Preferences](https://developer.android.com/topic/libraries/architecture/datastore)
* **Security**: AndroidX Security Crypto (`EncryptedSharedPreferences`)
* **Networking & Serialization**: [Ktor Client 3.0.3](https://ktor.io/) & Kotlinx Serialization Json
* **Background Tasks**: [AndroidX WorkManager 2.10.0](https://developer.android.com/topic/libraries/architecture/workmanager)
* **Charts & Analytics**: [Vico Charts 2.0.0-beta.2](https://github.com/patrykandpatrick/vico) (Compose M3)
* **Image Loading**: [Coil Compose 2.7.0](https://coil-kt.github.io/coil/)
* **Logging**: [Timber 5.0.1](https://github.com/JakeWharton/timber)
* **Testing**: JUnit 4, MockK, AndroidX Test Runner

---

## 📂 Project Directory Structure

```
app/src/main/java/com/example/agriapp/
├── AgriApp.kt                     # Application entry point (Hilt & DatabaseSeeder initializer)
├── MainActivity.kt                # Single-activity hosting Compose Navigation
├── core/                          # Utilities, Constants, Result wrappers, Extensions
│   ├── constants/                 # App-wide constants (AppConstants, CropConstants, etc.)
│   ├── extensions/                # Kotlin extension functions (DateExt, FlowExt, NumberExt)
│   ├── result/                    # Sealed Result type for unified error handling
│   └── util/                      # NetworkMonitor, DeviceIdProvider, Logger
├── data/                          # Data Layer
│   ├── local/                     # Room DB (AgriDatabase), DAOs, Entities, Seeders
│   ├── preferences/               # Secure Token Store & User Preferences DataStore
│   ├── remote/                    # Remote API interfaces (Weather, Gemini, Supabase, Auth)
│   ├── repository/                # Repository implementations
│   └── sync/                      # Push/Pull sync engine, OutboxWriter, ConflictResolver
├── domain/                        # Domain Layer
│   ├── model/                     # Core Business Models (Crop, Task, Sale, Activity, Weather)
│   └── usecase/                   # Modular Use Cases (AI, Auth, Crop, Finance, Task, Sync, Weather)
├── location/                      # Location Providers & Regional GIS Matcher
├── notifications/                 # Alarm & Reminders Worker & BootReceiver
├── pdf/                           # Canvas-based PDF Report Generators & Templates
├── sync/                          # WorkManager Sync Worker
└── ui/                            # Presentation Layer
    ├── components/                # Custom UI components (Cards, Buttons, Offline Banner, Status Bar)
    ├── navigation/                # NavHost, Routes, and Bottom Navigation Bar
    ├── screens/                   # UI Screens & ViewModels (Home, Crops, Tasks, Prices, Reports, Settings)
    ├── state/                     # UI State holders & Form state abstractions
    └── theme/                     # Color schemes, Typography, Shapes, Theme composables
```

---

## 🚀 Getting Started

### Prerequisites
* **Android Studio**: Ladybug (2024.2.1) or newer
* **JDK**: Java 17 or Java 21
* **Android SDK**: Min SDK 24 (Android 7.0), Target SDK 35 (Android 15)

### Build & Run Instructions
1. Clone the repository:
   ```bash
   git clone https://github.com/your-repo/agriapp.git
   cd agriapp
   ```
2. Open the project in **Android Studio**.
3. Allow Gradle to synchronize dependencies.
4. Run the application on an Android Emulator or physical device:
   ```bash
   ./gradlew assembleDebug
   ```

---

## ⚙️ Configuration & Pre-seeded Data

The app includes bundled assets (`app/src/main/assets/`) which are automatically populated into the Room database on first launch via `DatabaseSeeder`:
* `crops.json`: Crop database with temperature, rainfall, pH, and spacing profiles.
* `growing_steps.json`: Week-by-week cultivation instructions for supported crops.
* `market_prices.json`: Historical price datasets per county/region.
* `regions.json`: Kenyan county coordinates and agricultural zones.
* `advice_rules.json`: Agronomic rules engine parameters.

---

## 📄 License

Copyright © 2025 AgriApp. All rights reserved.
