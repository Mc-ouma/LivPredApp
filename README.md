# AI ScoreCast

Android football predictions app (`com.soccertips.predictx`) built with Jetpack Compose and Material 3.

## Development

Open the project in Android Studio, configure the Android SDK in `local.properties`, and use the project's Gradle wrapper and configured Gradle JDK. SDK and dependency versions are defined in `gradle/libs.versions.toml`; JVM settings are in `app/build.gradle.kts` and `gradle/gradle-daemon-jvm.properties`.

The local `dot.env` file supplies these configuration keys:

```properties
API_KEY=your_key
API_HOST=your_host
API_BASE_URL=https://your-service/
DAILY_BONUS_BASE_URL=https://your-service/
API_BASE_URL_VALUE=https://your-service/
```

Use the Firebase configuration for the intended environment in `app/google-services.json`. Do not put credentials into documentation or commit local configuration.

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew installDebug
```

## Code organization

Data flows from API/Firebase/Room through repositories and ViewModels to Compose screens. ViewModels expose observable state; Hilt provides dependencies.

- `ui/`: categories, dated prediction lists, favorites, fixture details, teams, subscriptions, and shared UI components.
- `viewmodel/`, `repository/`, `network/`: screen state, data access, and Retrofit/OkHttp services.
- `data/local/`: Room favorite storage and migrations.
- `admob/`: shared ad state, banner/native components, and separate interstitial/app-open managers.
- `notification/`, `util/`: FCM handling, alarms, background jobs, and utilities.
- `Menu.kt`, `AboutDialog.kt`, `FeedbackDialogs.kt`, `LanguagePickerDialog.kt`: menu actions and dialogs.

## UX behavior

- Home and Favorites share a pager. Back from Favorites returns Home; Back on Home uses Android's normal task behavior.
- Prediction lists support per-date pull-to-refresh and bounded retries. Empty results can be retried without reusing the ViewModel's empty cache.
- Banners are shown only when main-screen content is loaded. Fixture details uses a non-collapsible banner; prediction native-ad spacing is unchanged.
- Each fixture tab owns its loading/error/empty state and retry action.
- Favorite changes are observed from Room. Refresh performs a one-shot database read rather than adding another observer.

## Further documentation

- [Project conventions](AGENTS.md)
- [FCM betting-success implementation](FCM_BETTING_SUCCESS_SERVER.md)
- [Betting-success testing](BETTING_SUCCESS_TESTING.md)
- [Timezone conversion](TIMEZONE_CONVERSION.md)
- [Historical experiments and implementation notes](docs/archive/README.md) — retained for context, not current setup instructions.
