# IoT-MI Student Hub

A Kotlin Android course project for Sheridan College students to manage daily academic and financial tasks.

## Open in Android Studio

Choose **Clone Repository** and enter `https://github.com/jayrajsinhdabhi/IoT-MI-Student-Hub.git`.
Open the repository root, allow Gradle sync to finish, select the **app** run configuration,
and run on an Android device or emulator (API 23 or later). The project compiles with SDK 35.
On the first launch, enter a name and semester to open the dashboard.

## Project structure

| Component | Responsibility |
| --- | --- |
| StudentDataStoreManager | Student profile, grade attempts, program type and named tax profiles |
| GpaCalculator | Grade validation, weighted GPA, repeat selection and academic standing |
| TaxCalculator | Federal and Ontario employment tax, tuition and RRSP scenarios for 2026 |
| WeatherAPIAccess | Retrofit and Moshi client for current campus weather |

## Android components

- Dedicated Activities connected by intents
- Jetpack Preferences DataStore for asynchronous local persistence
- Retrofit and Moshi for REST requests and JSON parsing
- RecyclerView for dynamic lists

## Running campus weather

Set `OPENWEATHER_API_KEY=your_key` in your user Gradle properties file
(`%USERPROFILE%\.gradle\gradle.properties` on Windows or `~/.gradle/gradle.properties`
on Linux/macOS). An environment variable of the same name also works.
Sync Gradle, rebuild the app and open **Campus weather** on the dashboard.
Use an OpenWeather key with access to the Current Weather API. The key is embedded
in the built app for classroom testing. Keep your personal key out of the repository.
