# ZORA EDITOR VIDEO

Android video editor project built with Kotlin and Jetpack Compose.

## Current foundation
- Dark Liquid Glass-inspired interface
- Android photo/video picker with multi-select
- Media selection list
- AndroidX Media3 dependencies prepared for playback and editing pipeline
- GitHub Actions debug APK workflow

## Build
The GitHub Actions workflow builds `app-debug.apk` on every push to `main` and on manual workflow dispatch.

## Planned implementation
1. Media inspection and thumbnail generation
2. Automatic edit planning (clip ordering, trim points, aspect ratio)
3. Preview timeline
4. Music, captions, transitions and visual adjustments
5. MP4 export with progress and cancellation

Auto Edit and final MP4 rendering are not implemented in this initial foundation yet.
