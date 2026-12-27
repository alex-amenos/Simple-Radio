# Android Auto

## What it does

- A single **Favorites** tab with the stations saved on the phone, in the order chosen in Settings.
- Play, pause, stop, previous and next across the favorites.
- Voice: "Play <station> on Simple Radio" looks in the favorites first and then in the Radio Browser directory. A request with no station name plays the first favorite.

There is no search screen, sleep timer or favorite button in the car, and no Android Automotive OS build.

## Test it without a car and without Google Play

You need an Android phone (Android 9 or later) and a computer with the Android SDK.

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
- [ ] The favorites appear in the same order as on the phone, with their logos.
- [ ] Selecting one plays it, and previous and next move through the list.
- [ ] Adding or removing a favorite on the phone updates the car list.
- [ ] With no favorites, the list says to add them on the phone.
- [ ] Voice: a favorite by name, a station that is not a favorite, and "play Simple Radio".
- [ ] With no network, a message appears.
- [ ] On the phone, playback, mini player, notification and sleep timer work as before.

## Known limitation

If the phone app is already open when playback starts from the car, the mini player only appears after the app is reopened.
