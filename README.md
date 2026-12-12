# Severed Chains Mobile — Touch Edition

An unofficial Android port of [Severed Chains](https://github.com/Legend-of-Dragoon-Modding/Severed-Chains),
the Java reimplementation of **The Legend of Dragoon**. This fork adds a polished
launcher and a PlayStation-style on-screen gamepad, so the game is playable
without a physical controller.

The APK contains **no game data**. You import your own four disc images, and the
app copies them into its private storage. Nothing is uploaded anywhere.

## What is included

- **Launcher** — disc-by-disc import flow with SCUS ID recognition, storage
  usage, readiness checks, and touch-pad options.
- **PS1 touch pad** — D-pad or analog stick, △ ○ × □ with the original colours,
  L1/L2/R1/R2, Select/Start, true multi-touch, haptics.
- **Live tuning** — opacity, size, stick deadzone, D-pad/analog mode, and an
  option to hide the pad automatically when a controller is connected.
- **Controller support** — physical gamepads still work exactly as before,
  including the engine's own rebinding screen.
- **Pause menu** — tap the ≡ button in game for touch-pad options or to return
  to the launcher.

## Requirements

- Android 8.0 (API 26) or newer
- ARM64 device (`arm64-v8a`)
- OpenGL ES 3.2
- About 4 GB free for the four discs plus extracted data

## Build the APK (no Android SDK needed on your phone)

The build runs on GitHub Actions:

1. Fork or push this repository to GitHub.
2. Open **Actions → Build Android APK → Run workflow**.
3. When the run finishes, download the **severed-chains-touch-debug** artifact
   and install `app-debug.apk`.

The workflow uses JDK 21, Android SDK 35, build-tools 35.0.0 and Gradle 8.9,
then uploads a debug-signed APK. Debug builds use the package
`legend.severedchains.android.debug`, so they can be installed alongside the
upstream release.

To build locally, install JDK 21 plus Android SDK 35 and run, from `android/`:

```text
gradle --no-daemon :app:assembleDebug
```

The APK is written to `android/app/build/outputs/apk/debug/app-debug.apk`.

### Signed release builds

The upstream workflows support signing through repository secrets. If you add
`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and
`ANDROID_KEY_PASSWORD`, you can build `:app:assembleRelease` and keep the
keystore out of the repository. Never commit or share the keystore.

## First start

1. Install the APK and open **Severed Chains Mobile**.
2. Tap **Import disc images** and select all four Legend of Dragoon discs
   (`.bin`/`.cue` or `.iso`). They are copied into app storage.
3. Wait until all four rows show **READY**:
   - Disc 1 — `SCUS94491`
   - Disc 2 — `SCUS94584`
   - Disc 3 — `SCUS94585`
   - Disc 4 — `SCUS94586`
4. Tap **Play**.

The engine unpacks the game data on first launch, which takes a few minutes.
Saves are kept when you clear imported discs.

Useful details:

- Disc images are matched by their disc ID, not by filename.
- Importing is a copy; keep your original files if you want them elsewhere.
- `Clear` removes copied discs and extracted data but **not** saves.

## Controls

The on-screen pad maps to the standard PS1 layout:

| On-screen | Engine action |
| --- | --- |
| D-pad / left stick | Movement and menus |
| △ ○ × □ | Face buttons |
| L1 / R1 | Shoulder buttons |
| L2 / R2 | Triggers |
| Select / Start | Menu and confirm |

Open the launcher's **Touch gamepad** card to change:

- **On-screen pad** on/off
- **D-pad / Analog stick**
- **Opacity** and **Size**
- **Stick deadzone**
- **Haptics**
- **Hide with controller** — the pad disappears while a gamepad is connected

In game, tap the ≡ pill at the top-right for the same options and to quit.

## Status and limitations

The upstream engine is at version 0.9.3 and this port tracks that code. It was
originally validated on an Anbernic RG405V. Other ARM64 devices with GLES 3.2
should work but are not individually tested. The engine still renders at its
native internal resolution and frame pacing; the touch layer only translates
touches into the existing controller input state.

## Legal

This is an unofficial fan project. It is not affiliated with Sony Interactive
Entertainment or the Legend of Dragoon rights holders. No game assets, music,
movies or disc data are distributed. You must own the game and supply your own
disc images. The Severed Chains engine is distributed under the ISC licence;
see `LICENSE` and `CREDITS`.
