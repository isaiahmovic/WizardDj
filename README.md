# WizardDj
A landscape, two-deck offline Android DJ mixer. The mixer has a centered **ISAIAH MOVIC** wordmark, A/B track controls and stacked waveforms, circular jog wheels, pitch and volume faders, beat lock, cue preview, beat loops, sampler tone pads, crossfader, and a persistent settings page. The default look is a black/charcoal interface with white jog wheels, blue play controls, and colored sampler pads; Dark, Light, Blue, and Black / Gold palettes are also available.

Open **SETTINGS > Samples** to manage eight manual sample pads. Long-press a pad to import an MP3 or WAV from the phone. Imported files are copied into app-private storage, so they remain available after restarting the app. Tap a loaded pad to trigger it over the decks; use the Samples manager to rename, replace, delete, set volume, or enable loop playback.

Deck playback continues when the app is minimized or the screen is off. The playback notification provides play/pause and next-deck controls.

Jog wheels scrub while touched and show a locked state for the duration of contact. The AI stems control is intentionally marked unavailable: this app does not yet include a source-separation model or the PCM playback pipeline needed to run one on-device. EQ-based approximations are not presented as separated stems.
Jog wheels scratch while touched and resume playback on release; Slip restores the original position. Bottom CUE sets a point during playback, jumps to it on tap while paused, and previews from it while held. The four lower pads on each side switch between sampler tones, beat loops, hot cues, and deck EQ effects. Android's MediaPlayer backend does not provide production-grade Echo/Flanger/Reverb processing, key detection, headphone cue routing, or low-latency control.

The settings page persists the supported skin, accent/waveform/jog colors, pitch range, scratch sensitivity, vinyl/slip/quantize modes, crossfader curve/reverse, MP3 quality, and recording folder. Four-deck playback and WAV/AAC recording are not implemented; selecting those recording formats is rejected rather than silently producing the wrong file type. 4-deck mode is shown as unavailable.

The first play requests `RECORD_AUDIO` for live Visualizer waveforms; denying it does not block playback. On Android 10 and newer, tap **REC** and approve Android's playback-capture prompt to record. Recording captures the app's 44.1 kHz stereo output—not the microphone—and encodes MP3 at the selected 128, 192, or 320 kbps using LAME. Files are named with the date and time and saved under `Music/<selected folder>`. The timer appears while capture is active; tap **STOP** to finalize and show the saved path. Granting permission alone does not start recording.

The native LAME 3.100 library is provided by Maven Central (`com.fpliu.ndk.pkg.prefab.android.21:lame:3.100`) under LGPL-2.0-or-later.

On first launch, the app displays a device-specific ID and requires an unlock code. The owner can generate customer codes from the hidden owner screen by long-pressing **WIZARD DJ** on the lock screen. Configure the `WIZARDDJ_UNLOCK_SECRET` GitHub Actions secret as a randomly generated 64-character hexadecimal key and `WIZARDDJ_OWNER_PASSWORD` as the owner password before building. For local builds, supply the matching `wizardDjUnlockSecret` and `wizardDjOwnerPassword` Gradle properties or environment variables. These values are injected at build time and are not stored in the repository. Because validation happens offline, an app-distributed HMAC key can be extracted from the APK; this is a basic unlock gate, not tamper-proof licensing.

## Build

Open the project in Android Studio (JDK 17) or build from a terminal:

```sh
gradle assembleDebug --no-daemon \
  -PwizardDjUnlockSecret="$WIZARDDJ_UNLOCK_SECRET" \
  -PwizardDjOwnerPassword="$WIZARDDJ_OWNER_PASSWORD"
```
