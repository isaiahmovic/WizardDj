# WizardDj
A two-deck offline Android DJ mixer with top-mounted A/B waveforms and track loading, a searchable phone library, responsive jog wheels, tempo and volume faders, pitch control, BPM estimation, deck sync, FX controls, and a bottom-center crossfader. The mixer offers Midnight, Graphite, and Violet skins.

Open **SETTINGS > Samples** to manage eight manual sample pads. Long-press a pad to import an MP3 or WAV from the phone. Imported files are copied into app-private storage, so they remain available after restarting the app. Tap a loaded pad to trigger it over the decks; use the Samples manager to rename, replace, delete, set volume, or enable loop playback.

Deck playback continues when the app is minimized or the screen is off. The playback notification provides play/pause and next-deck controls.

Jog wheels scrub while touched and show a locked state for the duration of contact. The AI stems control is intentionally marked unavailable: this app does not yet include a source-separation model or the PCM playback pipeline needed to run one on-device. EQ-based approximations are not presented as separated stems.

Tap **PHOTO** in the top bar to choose an image from the device. The app remembers the selected photo between launches.

The first play requests `RECORD_AUDIO` for live Visualizer waveforms; denying it does not block playback. On Android 10 and newer, tap **REC** and approve Android's playback-capture prompt to record. Recording captures the app's 44.1 kHz stereo output—not the microphone—and encodes real 128 kbps MP3 using LAME. Files are named with the date and time and saved as `.mp3` under `Music/WizardDJ`. The timer and blinking red recording indicator appear while capture is active; tap **STOP** to finalize and show the saved path. Granting permission alone does not start recording.

The native LAME 3.100 library is provided by Maven Central (`com.fpliu.ndk.pkg.prefab.android.21:lame:3.100`) under LGPL-2.0-or-later.

On first launch, the app displays a device-specific ID and requires an unlock code. The owner can generate customer codes from the hidden owner screen by long-pressing **WIZARD DJ** on the lock screen. Configure the `WIZARDDJ_UNLOCK_SECRET` GitHub Actions secret as a randomly generated 64-character hexadecimal key and `WIZARDDJ_OWNER_PASSWORD` as the owner password before building. For local builds, supply the matching `wizardDjUnlockSecret` and `wizardDjOwnerPassword` Gradle properties or environment variables. These values are injected at build time and are not stored in the repository. Because validation happens offline, an app-distributed HMAC key can be extracted from the APK; this is a basic unlock gate, not tamper-proof licensing.

## Build

Open the project in Android Studio (JDK 17) or build from a terminal:

```sh
gradle assembleDebug --no-daemon \
  -PwizardDjUnlockSecret="$WIZARDDJ_UNLOCK_SECRET" \
  -PwizardDjOwnerPassword="$WIZARDDJ_OWNER_PASSWORD"
```
