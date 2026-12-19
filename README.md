# WizardDj
A two-deck offline Android DJ mixer with blue/red decks, large jog wheels, live waveforms, channel meters and faders, EQ knobs, hot cues, pitch control, and a crossfader.

Tap **SET PHOTO** in the library row to choose an image from the device. The app remembers the selected photo between launches.

The first track load or play requests `RECORD_AUDIO` for live Visualizer waveforms; denying it does not block playback. On Android 10 and newer, tap **REC** and approve Android's playback-capture prompt to record. Recording captures the app's 44.1 kHz stereo output—not the microphone—and encodes real 128 kbps MP3 using LAME. Files are named with the date and time and saved as `.mp3` under `Music/WizardDJ`. The timer and blinking red recording indicator appear while capture is active; tap **STOP** to finalize and show the saved path. Granting permission alone does not start recording.

The native LAME 3.100 library is provided by Maven Central (`com.fpliu.ndk.pkg.prefab.android.21:lame:3.100`) under LGPL-2.0-or-later.

On first launch, the app displays a device-specific ID and requires an unlock code. The owner can generate customer codes from the hidden owner screen by long-pressing **WIZARD DJ** on the lock screen. Configure the `WIZARDDJ_UNLOCK_SECRET` GitHub Actions secret as a randomly generated 64-character hexadecimal key and `WIZARDDJ_OWNER_PASSWORD` as the owner password before building. For local builds, supply the matching `wizardDjUnlockSecret` and `wizardDjOwnerPassword` Gradle properties or environment variables. These values are injected at build time and are not stored in the repository. Because validation happens offline, an app-distributed HMAC key can be extracted from the APK; this is a basic unlock gate, not tamper-proof licensing.

## Build

Open the project in Android Studio (JDK 17) or build from a terminal:

```sh
gradle assembleDebug --no-daemon \
  -PwizardDjUnlockSecret="$WIZARDDJ_UNLOCK_SECRET" \
  -PwizardDjOwnerPassword="$WIZARDDJ_OWNER_PASSWORD"
```
