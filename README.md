# WizardDj
A two-deck Android DJ mixer with audio loading, playback, pitch control, hot cues, crossfading, an equalizer, and a customizable photo background.

Tap **SET PHOTO** in the library row to choose an image from the device. The app remembers the selected photo between launches.

On Android 10 and newer, tap **REC** to request audio permission, choose a WAV destination, and approve Android's playback-capture prompt. Recording captures the app's two-deck output only after those approvals; tap **STOP** to finish and save the mix. Granting permission alone does not start recording.

## Build

Open the project in Android Studio (JDK 17) or build from a terminal:

```sh
gradle assembleDebug --no-daemon
```
