# Chess Club Android

Native Android client in Java for the Chess Club backend. It uses the REST API; it never connects directly to PostgreSQL.

## Open and run

1. Start PostgreSQL and the backend from the repository root:

   ```bash
   docker compose --env-file .env --project-name chess-club -f backend/docker-compose.yml up -d --wait
   ```

2. In Android Studio choose **Open** and select this `android-client` directory.
3. Let Gradle Sync finish. Install Android SDK 37 and create an emulator (API 35 or newer is recommended).
4. Run the `app` configuration. Debug builds use `http://10.0.2.2:8080/api/` to reach the host computer from the emulator.

For a physical device connected by USB, run `adb reverse tcp:8080 tcp:8080` and set the Gradle property `CHESS_DEBUG_API_URL=http://127.0.0.1:8080/api/` in the IDE's Gradle arguments. Release builds require a deployed HTTPS API URL through `CHESS_API_URL`.

## Included flows

- Login, forced password change, refresh-session restoration, and logout.
- Access JWT in process memory; encrypted refresh JWT using AES/GCM and Android Keystore.
- Role-based menu, analytics, tournaments/reference list and admin management, admin users, and audit events.
- Registration search/filter, server pagination, pull-to-refresh, details, versioned editing, status changes, archive/restore, admin permanent deletion, notes, pinned notes, tags, and bulk actions.
- CSV import with preview before apply and export through Android's document picker.
- Unit tests for password length, rating-range validation, and status labels.

## Build

The project targets Java 17, Android Gradle Plugin 8.13.2, and Gradle 8.13. The checked-in `gradlew` scripts bootstrap the pinned Gradle distribution on first use and verify its SHA-256 checksum. From this directory:

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

The APK is written under `app/build/outputs/apk/debug/`.
