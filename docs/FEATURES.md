# App Features and Use Cases

Simple Radio lets you discover and listen to live stations listed in the public [Radio Browser](https://www.radio-browser.info/) directory. Station availability and playback require an internet connection.

## Features

### Search and country selection

Search for stations by name and optionally narrow the results to a country. The country selector has its own search field, and **All countries** removes the country filter. Each result shows the station artwork and name, followed by its technical details when available: format, bitrate, and number of votes (for example, `MP3 · 128 kbps · 1,234 votes`). When **All countries** is selected, the station's country appears on a separate line below (and is left out if the station does not provide one). With a specific country selected, that line is hidden, since every result is already from that country. Select a station to listen or use its star icon to add or remove it from favorites.

<table>
  <tr>
    <td align="center"><img src="images/search-by-name.png" width="260" alt="Search results by station name"><br><sub>Search by station name (all countries)</sub></td>
    <td align="center"><img src="images/country-selector.png" width="260" alt="Country selector screen"><br><sub>Country selector</sub></td>
    <td align="center"><img src="images/search-by-country.png" width="260" alt="Search results filtered by country"><br><sub>Results filtered by country</sub></td>
  </tr>
</table>

### Favorites

The **Favorites** tab displays saved stations in an artwork grid, in the order chosen in **Settings**. Select a station to play it. To remove one, tap the trash icon on its card and confirm, or toggle its star in search results.

<img src="images/favorites-dark.png" width="260" alt="Favorites screen in dark theme">

### Playback

The full-screen player shows the current station and playback status. Play, pause, or stop the stream, and move to the previous or next station in the current list when available. If a stream cannot be reached, the player offers a retry. Tap the star in the top-right corner to add the current station to your favorites, or to remove it; playback continues.

<table>
  <tr>
    <td align="center"><img src="images/player.png" width="260" alt="Full-screen radio player"><br><sub>Full-screen player</sub></td>
    <td align="center"><img src="images/mini-player.png" width="260" alt="Floating mini player over the search results"><br><sub>Floating mini player</sub></td>
    <td align="center"><img src="images/media-notification.png" width="260" alt="Media notification with playback controls"><br><sub>Media notification while playing</sub></td>
  </tr>
</table>

Playback continues when you leave the player. The mini player is a rounded bar that floats over the content, centered and limited in width on wide screens. It shows the station and offers play/pause; tap it to reopen the full player. Lists leave enough space at the end, so the last item can always be scrolled above the mini player. The media notification provides playback and previous/next controls outside the app.

### Android Auto

In Android Auto, the **Favorites** tab lists the saved stations. Play them, move to the previous or next one, or ask by voice for a station. See [Android Auto](ANDROID_AUTO.md).

<table>
  <tr>
    <td align="center"><img src="images/android-auto-favorites.png" width="260" alt="Favorites list in Android Auto"><br><sub>Favorites in the car</sub></td>
    <td align="center"><img src="images/android-auto-player.png" width="260" alt="Android Auto player with previous, pause and next"><br><sub>Car player</sub></td>
    <td align="center"><img src="images/android-auto-empty.png" width="260" alt="Android Auto message asking to add favorites in the phone app"><br><sub>No favorites yet</sub></td>
  </tr>
</table>

### Sleep timer

In the player, set a timer for **15, 30, or 60 minutes** to stop playback automatically. The player displays the remaining time, and the timer can be turned off.

<table>
  <tr>
    <td align="center"><img src="images/sleep-timer-menu.png" width="260" alt="Sleep timer options"><br><sub>Sleep timer options</sub></td>
    <td align="center"><img src="images/sleep-timer-active.png" width="260" alt="Player with an active sleep timer"><br><sub>Active sleep timer</sub></td>
  </tr>
</table>

### Adaptive layouts

The app adapts to the window size. On a phone in portrait, navigation is a bottom bar. In landscape, on tablets, and on Chromebooks (any window wider than it is tall, or at least 600 dp wide), it becomes a navigation rail on the left edge, so the content keeps the full height. **Search** then shows the name and country fields in a pane on the left and the results on the right. On large screens **Settings** and the country selector keep their content centered with a maximum width, and the player has its own landscape layout. Favorite cards stay square at every size.

<table>
  <tr>
    <td align="center"><img src="images/landscape-favorites.png" width="420" alt="Favorites in landscape with the navigation rail on the left"><br><sub>Favorites in landscape</sub></td>
    <td align="center"><img src="images/landscape-search.png" width="420" alt="Search in landscape with the form on the left and the results on the right"><br><sub>Search in landscape</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="images/landscape-player.png" width="420" alt="Full-screen player in landscape"><br><sub>Player in landscape</sub></td>
    <td align="center"><img src="images/tablet-favorites.png" width="420" alt="Favorites on a tablet"><br><sub>Favorites on a tablet</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="images/tablet-search.png" width="420" alt="Search on a tablet with a floating mini player"><br><sub>Search on a tablet</sub></td>
    <td align="center"><img src="images/tablet-country-selector.png" width="420" alt="Country selector centered on a tablet"><br><sub>Country selector on a tablet</sub></td>
  </tr>
</table>

### Settings and connectivity

In **Settings**, choose a light, dark, or system theme, set the default country used by search, including **All countries**, and choose how favorite stations are sorted: by **Name**, **Votes**, or **Most recently added**. **Sort order** switches the direction, for example A–Z or Z–A for names. The default is most recently added, newest first. Search results are not affected by this setting. Your preferences are stored encrypted on the device, with a key held in the Android Keystore.

<table>
  <tr>
    <td align="center"><img src="images/settings-dark.png" width="260" alt="Settings screen in dark theme"><br><sub>Settings (dark theme)</sub></td>
    <td align="center"><img src="images/settings-light.png" width="260" alt="Settings screen in light theme"><br><sub>Settings (light theme)</sub></td>
  </tr>
</table>

The app is available in English, Spanish (Español), and Catalan (Català). On Android 13 and later, the language is chosen outside the app, in the system settings under **System → Languages → App languages → Simple Radio**, independently of the device language. There is no language option inside **Settings**.

An offline banner warns when there is no internet connection. Search and country selection offer retry when loading fails, as does the player if a station cannot be reached.

## Use cases

- **Find and play a station:** Open **Search**, select a country or **All countries**, enter part of a station name, and select a result.
- **Explore another country:** Open the country selector, search for a country, and select it to see matching stations.
- **Build a personal list:** Tap stars in search results or in the full player, then open **Favorites** to play saved stations. Tap the player's star again, or use a card's trash icon and confirm, to remove one.
- **Sort your favorites:** In **Settings**, choose **Name**, **Votes**, or **Most recently added**, then set **Sort order**. Open **Favorites** to see the list in that order.
- **Keep listening while doing something else:** Start a station and leave the player to browse. Use the mini player or media notification to control playback.
- **Use the app on a tablet or in landscape:** Rotate the phone or open the app on a tablet or Chromebook. Switch sections with the rail on the left, and use the Search form on the left to filter the results on the right.
- **Fall asleep to the radio:** Open the player and select a 15-, 30-, or 60-minute sleep timer. Choose **Off** to cancel it.
- **Personalize the app:** In **Settings**, choose a theme and default search country so the app matches your preferences.
- **Use the app in another language:** On Android 13 or later, open the system settings, go to **System → Languages → App languages**, select Simple Radio, and choose English, Español, or Català.
- **Recover from a connection problem:** Check the offline banner or error message, restore your connection, and retry the failed search, country list, or station.
