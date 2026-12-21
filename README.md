# Kith

**Kith** is a private, invite-only Android app for close friend groups and families. Everything stays inside your circle — no public followers, no ads, and no algorithmic feeds.

---

## Features

- **Friends & Family Circles**
  - Create or join private circles via invite codes.
  - Choose between **Friends** and **Family** circle modes to tailor tabs and planning labels for hangouts or shared calendars, trips, and household lists.
  - Quick circle switching with built-in **Circle settings** (invite codes, cover photo, admins, members, and owner deletion).
- **Feed, Moments & Photo Editor**
  - Share photos, short videos, music tracks (powered by Deezer search + 30-second previews), and notes.
  - Built-in photo filter presets (`Original`, `Warm`, `Film`, `Noir`, `Fade`, `Vivid`), brightness/contrast/warmth adjustments, and 90° rotation baked directly into uploaded images.
  - Cleaner post composer with expandable **Advanced settings** for location tagging, group space links, and music links.
  - Heart and edit post replies (self-likes on your own posts and replies are disabled).
- **Direct & Group Chats**
  - Direct messages and customizable group spaces with long-press **Group Quick Actions** (settings, linked space, delete).
  - Live **typing indicator** showing who is currently typing in group chats.
  - **Message info** on long-press showing who read each message and when (privacy-respecting, toggleable in Settings).
  - Voice notes with live waveform recording, scrubbing, and playback speed control.
  - Small file attachments (up to 200 KB) with tap-to-open/share via `FileProvider`.
  - Material Symbol icon reactions with double-tap quick picker and animated particle bursts.
  - Deezer music sharing right from the `+` attachment menu.
- **Plans, Calendar & Bill Splitting**
  - Shared calendar with week/month views, date voting polls, countdowns, and a shared list.
  - Private on-device **My calendar** view (never uploaded or shared).
  - **Split the bill** directly inside confirmed plans with payer selection, even splitting, per-person settle toggles, and a **Balances** summary banner.
  - Group-scoped plans automatically post and pin to their linked group chat.
  - Travel-time ETA estimates using your preferred mode (**Walk**, **Bike**, or **Drive**).
- **Interactive Circle Map**
  - Real-time shared check-ins, saved places, home pins, battery % freshness, and travel-time ETAs.
  - Recent **check-in history** per member with one-tap navigation.
- **Profiles & Music**
  - Multiple **Spinning Songs** (up to 8) synced across your profile.
  - Optional debounced **auto-save** for profile edits.
  - Photo albums and pinned posts.
- **Home Screen Widgets**
  - **Kith Hub (4×2)**: At-a-glance circle status and quick navigation.
  - **Who's Free (2×2)**: See how many friends are free right now.
  - **Next Countdown (2×2)**: Track your next upcoming plan or milestone.
- **Customization & Push Notifications**
  - 10 built-in themes (5 light, 5 dark) plus matching floating navigation bar style (`Auto`, `Light`, `Dark`).
  - Organized Settings for chat privacy, default photo filter, travel mode, haptics, auto-save, data saver, and per-category push notifications.
  - Deep-link routing from push notifications straight into the right circle, chat thread, DM, or Plans section.

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3 (Edge-to-Edge, adaptive layouts)
- **Architecture:** MVVM with `StateFlow` / `collectAsStateWithLifecycle`
- **Backend:** Firebase Authentication (Google Sign-In via Credential Manager), Cloud Firestore, Firebase Cloud Messaging (FCM), Cloud Functions (`functions/index.js`)
- **Local Storage:** Jetpack DataStore (user preferences & theme settings)
- **Music Search:** Deezer public search API with 30-second audio previews

---

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt              # App shell, navigation, deep-link routing
├── data/
│   ├── model/KithModels.kt      # Firestore data models & helpers
│   ├── KithRepository.kt        # Core Firestore CRUD, chat, posts, locations
│   ├── KithPlanningRepository.kt# Events, polls, countdowns, list, bill splits
│   ├── SettingsPreferences.kt   # DataStore user settings
│   ├── KithMessagingService.kt  # FCM push receiver
│   ├── KithNotificationHelper.kt# Notification channels & deep-link intents
│   └── TravelTimeHelper.kt      # Distance & ETA calculation
├── ui/
│   ├── KithViewModel.kt         # State management & actions
│   ├── auth/                    # Sign-in, CircleGate, Onboarding
│   ├── components/              # Shared M3 components, PhotoFilterEditor, Bill Split
│   ├── screens/                 # Feed, Chats, Map, Plans, Profile, Settings
│   └── theme/                   # 10 color presets, typography, Material Symbols
└── widget/                      # Hub, Who's Free & Next Countdown widgets
functions/
└── index.js                     # Cloud Functions for push notifications
firestore.rules                  # Firestore security rules
```

---

## Setup & Building

1. **Firebase Project**
   - Place your `app/google-services.json` from the Firebase Console.
   - Enable **Google Sign-In** in Firebase Authentication.
   - Enable **Cloud Firestore** and **Firebase Cloud Messaging**.
   - Deploy security rules:
     ```bash
     firebase deploy --only firestore:rules
     ```
   - Deploy Cloud Functions (for background push notifications):
     ```bash
     cd functions && npm install && cd ..
     firebase deploy --only functions
     ```

2. **Build & Run (Android)**
   - Open the project in Android Studio (JDK 17+).
   - Sync Gradle and run on a physical device or emulator running Android 8.0+.

3. **Run Unit Tests**
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

4. **Push Notifications Troubleshooting**
   - Ensure `POST_NOTIFICATIONS` permission is granted on Android 13+.
   - Open **Settings → Notifications → Refresh push notifications** to re-register your FCM token.
   - Confirm `functions/index.js` is deployed and your device has Google Play Services.

---

## Privacy

- Personal device calendar events remain strictly local and are never uploaded to Firestore.
- Location check-ins, home pins, battery percentage, read receipts, and typing indicators are all user-controlled inside **Settings**.
