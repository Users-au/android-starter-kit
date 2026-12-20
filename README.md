<div align="center">

# Users.au Android Starter Kit

**A Jetpack Compose app for Users.au hosted sign-in.**

[Run the app](#run-the-app) · [Preview](#preview) · [Android guide](https://docs.users.au/integrations/android-client) · [简体中文](https://docs.users.au/zh/integrations/android-client) · [Android SDK](https://github.com/Users-au/android-client)

[![CI](https://img.shields.io/github/actions/workflow/status/Users-au/android-starter-kit/ci.yml?branch=main&style=flat-square)](https://github.com/Users-au/android-starter-kit/actions/workflows/ci.yml) [![MIT](https://img.shields.io/badge/license-MIT-blue?style=flat-square)](LICENSE)

<img src="https://docs.users.au/images/integrations/android.svg" width="650" alt="Android phone displaying Users.au sign-in in a browser Custom Tab">

</div>

The app opens your Users.au sign-in page in a browser Custom Tab when available. After login it displays the UserInfo profile and lets you refresh or end the session. Gradle includes a pinned checkout of the official Android SDK.

## Run the app

1. Clone the repository with its SDK submodule.

   ```sh
   git clone --recurse-submodules https://github.com/Users-au/android-starter-kit.git
   ```

2. Open the project in Android Studio using JDK 17 and Android SDK Platform 35. Run the **app** configuration on a device or emulator with a browser.
3. In your Users.au project, open **Connected applications (OAuth)** and create an **Android** application. Use `au.users.starter.android` as the application ID and register the callback shown below.
4. In the app, enter your project's primary HTTPS URL and the public client ID. Choose **Sign in**.

```text
au.users.starter.android:/oauth/callback
```

The app remembers the project URL and public client ID. Session tokens are kept in memory. If you change `applicationId`, update the registration in Users.au. If you change the callback scheme, update `SignInModel.kt`, the manifest placeholder in `app/build.gradle.kts`, and the callback registered in Users.au.

## Preview

<img src="docs/images/starter-app.png" alt="Users.au starter app on an Android emulator with project URL, public client ID and sign-in controls" width="320">

## Build and preview

```sh
./gradlew :app:assembleDebug :app:lintDebug
```

The [GitHub Actions workflow](https://github.com/Users-au/android-starter-kit/actions/workflows/ci.yml) builds the APK and runs Android Lint. On `main` it launches the app and captures the initial configuration screen as a workflow artifact.

[MIT license](LICENSE)
