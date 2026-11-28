# ClearVoice TV 0.1.0 — compatibility prototype

Native Android TV app (Java 17, Android 9 / API 28 and newer). No root, ADB privilege, microphone, internet permission, API keys, analytics, or third-party runtime libraries are required. This is an original implementation using Android's public AudioFX APIs.

## What it does
- Attempts to attach Android DynamicsProcessing (six-band compressor plus a limiter) to legacy output mix session 0. This is a best-effort, deprecated attachment mechanism and is NOT universally supported.
- Falls back to the legacy global Equalizer with relative frequency cuts if DynamicsProcessing is unavailable. EQ-only mode cannot compress loud sounds.
- Dialogue clarity, background reduction and loud sound control are adjustable by TV remote. Movie, Night, Speech and Neutral presets are included. Settings are saved locally.
- Enable starts a foreground service. Home/back leaves the service running; Turn off disables/releases the effect. The service monitors control and enabled state and stops on failure. It does not restart after reboot or Android process death; enable manually.
- The UI reports whether an effect was attached and whether EQ fallback was used. It cannot prove that a particular streaming app or output route is actually being processed.

**This is not AI stem separation.** The background slider cuts spectral regions where music and effects often dominate. It also affects voices in those regions and cannot remove music that overlaps dialogue. The compressor works on total band energy, not a detected music stem. Neither microphone capture nor playback capture is used. HDMI inputs, Dolby passthrough, direct/offload audio, protected output and some vendor implementations may bypass processing. No streaming app compatibility is asserted until tested.

## Build an APK

No binary APK is included in this archive. Android SDK/Gradle were unavailable in the creation environment, so the Android build, lint, UI and audio path have not yet been verified. The build configuration is supplied for reproducibility.

### Option A — GitHub Actions (no local Android SDK)
1. Extract the ZIP. Create a new repository on GitHub (private is fine). Commit the contents of this folder, including the hidden `.github/workflows/build-apk.yml` file. The repository root must contain `settings.gradle`, `app/` and `.github/`.
2. Open the repository's **Actions** tab. Enable workflows if asked. Select **Build Android TV APK** and choose **Run workflow** (or use the automatically triggered build on a push to main/master).
3. If the build succeeds, open the run and download the **ClearVoice-TV-debug** artifact. Extract it to get `app-debug.apk`. The build also produces an Android lint report. If the build fails, inspect the build log; a successful APK is not guaranteed until this workflow has actually run.

### Option B — Android Studio / local CLI (macOS, Windows, Linux)
1. Install Android Studio: https://developer.android.com/studio. Install Android SDK Platform 35 and Build-Tools 35.0.0 through SDK Manager.
2. Use JDK 17 and Gradle 8.9 (https://gradle.org/releases/). Open the extracted project in Android Studio and select a local Gradle 8.9 installation if prompted. A Gradle wrapper binary is not bundled. From the project root you may also run `gradle wrapper --gradle-version 8.9` using an existing compatible Gradle installation.
3. From the project root run `gradle :app:assembleDebug :app:lintDebug` (or `./gradlew` after generating the wrapper). Set `ANDROID_HOME` or `local.properties` to your installed SDK path if needed.
4. The debug-signed APK is at `app/build/outputs/apk/debug/app-debug.apk`. Debug builds are intended for testing, not production distribution. For updates from a different debug signing key, uninstall the old app first (this erases app settings).

## Install on the TV
Transfer the APK using a USB drive or a trusted file-transfer app. Open it with a file manager on the TV, grant Install unknown apps permission to that file manager when prompted, then install. Revoke that permission after installation if desired. Alternatively, with TV debugging enabled and platform-tools installed, connect using `adb pair`/`adb connect` as appropriate for your TV and run `adb install -r app-debug.apk`. Disable debugging when finished.

## First device test
1. Open ClearVoice TV, select Movie and Enable. Note the status text. Grant notification permission if you want a persistent stop control on supported Android versions.
2. Press Home (not Force Stop), play a dialogue-heavy scene in YouTube at a comfortable volume, and compare the same passage with ClearVoice turned off and on. Use Speech or Night to accentuate the difference; keep the TV volume fixed for the comparison.
3. Repeat in Netflix, Prime Video and any other app you use. Test built-in speakers first.
4. If you hear no difference, try PCM/stereo instead of Auto/Bitstream/Passthrough (if your TV offers it), disable competing audio enhancements, and use Recheck audio engine. Restore your original TV sound settings if needed. PCM can reduce surround capabilities.
5. Turn off ClearVoice and verify the original sound returns. Repeat using a soundbar if applicable. If audio remains modified, force stop the app and check the TV's own audio enhancements.
6. Record TV manufacturer/model, Android version, audio output, source app, status, and whether a difference was audible. See `DEVICE-TEST.md`. Start with low/comfortable volume; avoid sudden volume changes.

## Host tests
Run `bash tests/run.sh` with Java installed. The pure Java tests exercise 9,261 control combinations and check preset mappings, parameter clamping, compressor ratios, headroom and nonpositive EQ fallback gains. They passed in the creation environment. These tests do not exercise Android AudioFX or measure actual audio quality.

## Next milestone
Only after we establish an audio route that affects the target streaming apps should we add genuine dialogue/background source separation. This requires a PCM audio path that allows replacement rather than just capture. Standard Android playback capture can be blocked by source apps and does not replace the original stream. A device-specific privileged audio integration may be needed; a universal rootless solution is not promised. Evaluate separation quality and A/V latency before deploying an AI engine.

API references:
- https://developer.android.com/reference/android/media/audiofx/DynamicsProcessing
- https://developer.android.com/reference/android/media/audiofx/Equalizer
- https://developer.android.com/reference/android/media/audiofx/AudioEffect
- https://developer.android.com/develop/background-work/services/fgs/service-types
