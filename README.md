# SINTHARA Android starter

Initial Android Studio/Gradle project for the SINTHARA mobile editing app.

## Current prototype
- Dark Compose editing layout inspired by common mobile video editors.
- Video import through Android's system picker.
- Playback using AndroidX Media3 / ExoPlayer.
- Timeline and IA panel are visual prototypes only.

## Not implemented yet
- Actual multi-track editing, trimming, transitions, filters and export.
- AI enhancement, denoising, upscaling or restoration.
- 4K export pipeline.

## Build
The GitHub Actions workflow builds a debug APK in the cloud. Push this project to a GitHub repository, then open Actions and run "Build SINTHARA APK". Download the generated artifact.

Compile SDK 35 and Android Gradle Plugin 8.13.2 are used. The project is source code, not a prebuilt APK.
