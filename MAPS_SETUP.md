# TomTom maps setup (free key)

1. Create a free account at developer.tomtom.com and create an API key. Make sure the key can use
   **Map Display** (map tiles) and **Search** (address search and reverse geocoding).
   TomTom has a free daily allowance, so no payment is needed to test; check the current limits on their
   site and watch the usage in your TomTom dashboard.
2. In the project folder (next to `settings.gradle.kts`) open or create the file `local.properties`
   and add one line:

       TOMTOM_API_KEY=your_key_here

   `local.properties` is already in `.gitignore`. Do not put the key in any file you upload or share.
3. In Android Studio run **File > Sync Project with Gradle Files**, then run the apps again.
   The key is compiled into the app (BuildConfig), so after changing it you must rebuild.

Notes
- If the key is missing, the map screens show a message instead of the map.
- The map needs an internet connection. If the tiles cannot load, a red message appears over the map,
  and details are printed to Logcat under the tag `TomTomMap` (filter by that tag).
- Emulator: "Use my current location" returns the emulator's own position, which is California by
  default. Set a position in the emulator's Extended controls > Location (use an image with Google Play
  services), or test on a real phone.
