# WizardDj
A two-deck offline Android DJ mixer with blue/red decks, large jog wheels, live waveforms, channel meters and faders, EQ knobs, hot cues, pitch control, and a crossfader.

Tap **SET PHOTO** in the library row to choose an image from the device. The app remembers the selected photo between launches.

On Android 10 and newer, tap **REC** to request audio permission and approve Android's playback-capture prompt. Recording captures the app's two-deck output—not the microphone—and saves AAC audio as an `.m4a` file in `Music/WizardDJ`. The timer and recording indicator appear while capture is active; tap **STOP** to finish. Granting permission alone does not start recording.

## Build

Open the project in Android Studio (JDK 17) or build from a terminal:

```sh
gradle assembleDebug --no-daemon
```
