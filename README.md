# IoT-MI Student Hub

A Kotlin Android course project for Sheridan College students to manage daily academic and financial tasks.

## Planned architecture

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
