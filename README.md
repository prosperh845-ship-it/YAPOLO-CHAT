# YAPOLO CHAT — first Android prototype

## Included in version 0.1
- Android app screen
- Local text-message entry
- Local saving of messages on this phone
- No advertising SDKs or paid SDKs included

## Not implemented yet
This is not yet a complete messenger. It does not yet send messages to other phones, verify phone numbers, transfer photos/audio/video, discover nearby devices, or make calls. Those features need to be built and tested in later versions.

Free hosting, SMS verification, and mobile data are not guaranteed to be free. Operators may charge for SMS or data.

## Build the APK using only an Android phone (GitHub Actions)
1. Create or sign in to a GitHub account in your phone browser.
2. Create a new repository named `YAPOLO-CHAT`.
3. Upload all files and folders from this project ZIP to the repository, keeping their folder structure. Include the hidden `.github` folder.
4. Open the repository's **Actions** tab. If GitHub asks, enable Actions.
5. Select **Build YAPOLO CHAT APK** and press **Run workflow** (or push to `main` to trigger it).
6. Wait for the workflow to finish successfully.
7. Open the completed workflow run and download the artifact named `YAPOLO-CHAT-debug-APK`.
8. Extract the downloaded artifact ZIP. It contains `app-debug.apk`. Open it on your Android phone to install.

## Technical requirements
- JDK 17
- Gradle 8.7
- Android SDK platform 35
- Minimum Android version: Android 9 (API 28)
