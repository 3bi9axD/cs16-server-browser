# CS 1.6 Server Browser for Android

Dark-themed Android Studio project. Add server favorites as `host:port` (port defaults to 27015), refresh their status, map, player count, and ping, remove entries, or try opening a server through Steam's `steam://connect/` link.

## Build without installing Android Studio on your PC (cloud build)

The project includes `.github/workflows/build-apk.yml` for a free GitHub Actions build. GitHub's cloud runner downloads the Android SDK/build tools and Gradle; you do not install those large tools locally.

1. Create a GitHub account (if needed) and a new repository. Public repositories are simplest for Actions; private repositories are subject to GitHub's free usage limits.
2. Upload the **contents** of this project folder to the repository, keeping `.github/workflows/build-apk.yml` in that exact path.
3. Open the repository's **Actions** tab. Select **Build Android APK**, then **Run workflow**. (A push to `main` or `master` also triggers a build.)
4. When the run completes, open it and download the artifact named **CS16ServerBrowser-debug-apk**. It contains `app-debug.apk`.
5. Transfer the APK to your Android phone and install it. If Android asks, allow installing apps from that file manager.

No Android Studio install is needed on your computer, but the build does require internet access and a GitHub account. The Windows `.bat` build helper is an alternative if you already have Android SDK Platform 35 installed locally.

## Notes

- This is a manual-favorites browser, not a public master-server search app.
- It uses UDP server queries. Some routers/hosts block them; a failed query appears as offline/no reply.
- The list is saved on the phone. Queried player count is shown; player names are not implemented in this first Android version.
- **Connect** opens Steam if Android has a compatible app handler. Actual joining requires Steam/CS 1.6 availability on the device; Android support can vary.
