# Android Auto

## What it does

- A single **Favorites** tab with the stations saved on the phone, in the order chosen in Settings.
- Play, pause, stop, previous and next across the favorites.
- Voice: "Play <station> on Simple Radio" looks in the favorites first and then in the Radio Browser directory. A request with no station name plays the first favorite. A request that cannot be served shows the reason for a few seconds.
- With no favorites and nothing playing, a message says to add them in the phone app. While a station is loaded the list is just empty, so the playback controls stay.
- Station logos: the car shows a generic radio icon when a station has no logo, the logo is SVG or cannot be downloaded, and while it downloads. Logos are cached together with the phone app's, and one that fails is tried again the next time the app starts.
- Besides this app, only the car and controllers the system trusts can connect to playback, and only this app, the car and the system can read the logos.

There is no search screen, sleep timer or favorite button in the car, and no Android Automotive OS build.

## Test it without a car and without Google Play

You need an Android phone (Android 9 or later) and a computer with the Android SDK. An emulator is not enough: it ships only a placeholder of Android Auto.

1. Install the debug build on the phone: `./gradlew :app:installDebug`. Open it once and add two or three favorites.
2. On the phone, open the Android Auto settings, tap **Version** ten times to enable developer mode, and turn on **Unknown sources** in the developer settings.
3. In Android Studio, open **SDK Manager > SDK Tools** and install **Android Auto Desktop Head Unit Emulator**.
4. In the Android Auto developer menu on the phone, choose **Start head unit server**.
5. Connect the phone over USB and run:

   ```bash
   adb forward tcp:5277 tcp:5277
   "$ANDROID_HOME/extras/google/auto/desktop-head-unit"
   ```

See the [Desktop Head Unit guide](https://developer.android.com/training/cars/testing/dhu) for other connection modes.

## Manual checklist

- [ ] Simple Radio shows up in the car launcher with a Favorites tab.
- [ ] The favorites appear in the same order as on the phone, with their logos or the generic icon, in the list and in the player.
- [ ] Selecting one plays it, and previous and next move through the list.
- [ ] Adding or removing a favorite on the phone updates the car list.
- [ ] With no favorites and nothing playing, the car says to add them in the phone app.
- [ ] With that message showing, playing a station from the phone removes it and the car can pause.
- [ ] Removing the last favorite while it plays keeps the playback controls.
- [ ] Voice: a favorite by name, a station that is not a favorite, and "play Simple Radio".
- [ ] Voice with no network, or for a station that does not exist: a message appears.
- [ ] On the phone, playback, mini player, notification and sleep timer work as before.

## Known limitation

If the phone app is already open when playback starts from the car, the mini player only appears after the app is reopened.
