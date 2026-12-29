# Multi Pixel Clicker (Android)

Android Kotlin project. Users add multiple independent pixel sensors; each sensor has a screen coordinate, a target RGB color and a separate click coordinate.

## Build
Open this folder in Android Studio or use the included GitHub Actions workflow. The APK is generated as an Actions artifact.

## Permissions
The app requires the user to explicitly enable its Accessibility Service and approve Android screen-capture permission. It does not collect or transmit screen contents.

## Notes
Coordinates are physical screen pixels. The initial MVP checks each sensor every 100 ms and uses a 700 ms per-sensor cooldown. Keep the app visible while configuring sensors. Screen-capture behavior can vary by Android version and device.
