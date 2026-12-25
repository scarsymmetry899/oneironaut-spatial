# Oneironaut Spatial

**3D Dream Cinema Wall** for PICO OS 6, built for the Build with AI — PICO Space Program, Track A (Native Spatial SDK, Kotlin / Jetpack Compose).

When the app opens, a curved gallery of floating cinema screens hangs in passthrough. Each screen is a logged dream playing a looping storyboard scene. Select a tile to pull it into a focused cinema view with a media dock, storyboard tray, and companion notes panel. Log a new dream by text or voice; a background pipeline storyboards the entry, paints keyframes, and returns the tile to Ready.

## Track A architecture

The project follows the official PICO Spatial SDK conventions from [native Kotlin setup](https://picospaceprogram.com/setup/native-kotlin.md) and the `@picoxr/pico-cli` **stage** template:

- Android Kotlin + Jetpack Compose
- `compileSdk = 35`, `minSdk = 35`, `targetSdk = 35`
- Spatial SDK BOM `6.3.4` from the public Maven repository `https://artifact.bytedance.com/repository/Volcengine`
- `SpatialUI` inside `PicoTheme`
- `DefaultStage` launch with Progressive immersion so the wall can sit in passthrough or dim cinema
- `SpatialView` + `AttachmentPanel` floating screens arranged on a curved wall
- Gradle 8.13 / AGP 8.13.2, matching current PICO Spatial template and Vibe Lab packaging requirements

Public Maven coordinates used:

```kotlin
implementation(platform("com.pico.spatial:bom:6.3.4"))
implementation("com.pico.spatial.core:core")
implementation("com.pico.spatial.foundation:foundation")
implementation("com.pico.spatial.ui:foundation")
implementation("com.pico.spatial.ui:platform")
implementation("com.pico.spatial.ui:design")
```

These artifacts resolved from the public Volcengine repository. No private PICO Maven credentials were required for this milestone.

## Spatial experience

- **Cinema wall.** Dream tiles sit on a shallow arc with physical framing: frosted-glass chrome, a recessed viewport, title, date, mood pill, looping Ken Burns playback, and an embedded progress bar while a dream is still rendering.
- **Passthrough / Dim Cinema.** A tactile segmented switch keeps the mixed room visible or darkens the cinema session.
- **Pull-to-focus.** Selecting a tile opens a closer cinema screen, a detached media dock with play/pause and timeline scrubber, a storyboard tray, and a companion notes panel for transcript, tone, and symbols.
- **Log Dream.** A spatial panel accepts typed title and description, or voice capture through Android `SpeechRecognizer` with `RECORD_AUDIO` permission, live acoustic level bars, partial/final transcripts, and optional auto-title.

Visual language is optical and grounded: neutral frosted glass, thin rim borders, specular edge highlights, editorial type, and atmospheric seed scenes (twilight orchard, rain corridor, hotel hallway, blue-hour coast).

## Voice logging and AI pipeline

`DreamPipelineOrchestrator` runs a coroutine pipeline per dream:

1. `STORYBOARDING` — Gemini turns the journal entry into 3–5 scene prompts, mood, tone, and symbols.
2. `GENERATING_FRAMES` — Gemini image generation paints a still per beat.
3. `RENDERING_VIDEO` — a pluggable Veo client attempts video generation.
4. `READY` — the tile loops a Ken Burns / crossfade scene from the storyboard frames.

Dreams persist in local JSON (`filesDir/dreams.json`) plus per-dream frame files, so logged dreams survive restarts.

If `GEMINI_API_KEY` is blank, or a network call fails, the app uses a local demo fallback: keyword storyboarding, procedurally painted cinematic frames, and the same live stage badges. The full log → Storyboarding → Generating frames → Rendering video → Ready flow works in the PICO Emulator without API quota.

Four atmospheric sample dreams are seeded on first launch.

## Configure GEMINI_API_KEY

The key is never hardcoded. Provide it in either place:

```properties
# local.properties
sdk.dir=/path/to/Android/sdk
GEMINI_API_KEY=your_key_here
```

```bash
export GEMINI_API_KEY=your_key_here
```

Gradle copies the value into `BuildConfig.GEMINI_API_KEY`. Leave it empty for the offline demo pipeline.

## Build and run

Requirements: JDK 17, Android SDK platform 35, and optionally `@picoxr/pico-cli`.

```bash
./gradlew test
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

With PICO CLI and the PICO Emulator:

```bash
npx --yes @picoxr/pico-cli emulator start
npx --yes @picoxr/pico-cli app install app/build/outputs/apk/debug/app-debug.apk
npx --yes @picoxr/pico-cli app launch com.oneironaut.spatial
```

You can also open the project in Android Studio with the PICO Spatial plugin and run it on the emulator or a PICO OS 6 device.

## Tests

Unit tests cover:

- storyboard JSON parsing and plain-language fallback
- pipeline stage transitions through Ready
- JSON / in-memory repository persistence
- auto-title generation from a spoken transcript
