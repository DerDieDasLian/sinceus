# Roadmap

What is planned for Since Us. This list is a plan, not a promise, and it changes when new ideas come in. Why some ideas won't be added is explained in [SCOPE.md](SCOPE.md).

*Last updated: December 3, 2026*

## Next version

- Long distance: find the other place in a built-in list of about 34,000 cities with country and UTC offset, or add your own place by name and country. A [time zone map](https://sinceus.de/timezones.html) on the website helps if you are not sure ([#92](https://github.com/DerDieDasLian/sinceus/issues/92))
- Moments over several days, for example a vacation: an optional end date, every day marked in the calendar, anniversaries still from the first day ([#77](https://github.com/DerDieDasLian/sinceus/issues/77))
- Moments calendar: tap a day to see only its moments and add a new moment right on that day ([#69](https://github.com/DerDieDasLian/sinceus/issues/69))
- New "Tips" page in the settings ("Help & info") explains the available actions, including the calendar ([#69](https://github.com/DerDieDasLian/sinceus/issues/69))
- Supporting Since Us is easier to find in the app (right below "About the app") and explains exactly what the money pays for

- Sync through a folder that another app keeps the same on your devices, for example on your own server ([#46](https://github.com/DerDieDasLian/sinceus/issues/46)). Since Us itself stays offline, and several devices per person work too
- Pair your phones from afar by sharing a code, for example in a long-distance relationship

## Soon

- Launch on Google Play (the closed test is running, [testers wanted](README.md#help-test-on-google-play))
- More languages once they are (almost) complete on [Weblate](https://hosted.weblate.org/engage/since-us/): Spanish and French are in progress
- More reliable home screen widgets
- An iOS version ([#53](https://github.com/DerDieDasLian/sinceus/issues/53)): work has started, a first test version via TestFlight is planned for early 2027 (no fixed date yet). The first step moves calculations and storage into code that runs on Android and iPhone alike. A first iPhone preview opens a backup from the Android app and shows the counter, upcoming special days and your moments, without editing yet. The Apple developer fee is covered by voluntary support on [Open Collective](https://opencollective.com/sinceus). It starts with the same folder sync. Because iPhones have only a few folder sync apps, the iPhone version may later need the internet to sync with your own server ([why](SCOPE.md#an-honest-note-about-the-iphone-version)). The Android app stays offline

## Maybe, one day

- Syncing with your own server right inside the app, only if the folder sync is not enough. Never with a Since Us cloud. If it comes, possibly only in the iPhone version (for example WebDAV), encrypted and only if you turn it on. The Android app keeps its promise and stays offline
- A countdown in the status bar (Live Updates on Android 16) when you are on your way to each other or a planned moment is coming up today

## Recently done

- 3.4.0: missed reminders are caught up, the moment editor asks before it throws away changes, safer restoring when storage is almost full, easier to use with a screen reader, and Dutch
- 3.3.0: choose which part of a moment's photo is shown, also in the photo book, and tap a photo to see it in full size ([#49](https://github.com/DerDieDasLian/sinceus/issues/49))
- 3.2.0: a preview when you swipe back inside the app (predictive back)
- 3.1.1: colors: Ocean, Jade, Lavender or a color of your own besides Wine, or the colors of your wallpaper on Android 12 and newer, a color for each relationship ([#43](https://github.com/DerDieDasLian/sinceus/issues/43)) and fewer fonts that clearly differ from each other
- 3.1.0: clearer settings with a search field, special days and each relationship on their own page, and setup also asks about long distance, birthdays and holidays
- 3.0.0: a year in review around your anniversary, report a bug or suggest an idea right from the settings, new moments take their date from the first photo, easier on the battery and more reliable backups
- 2.15.0: choose how you travel to each other on long distance ([#23](https://github.com/DerDieDasLian/sinceus/issues/23)) and Italian and Chinese
- 2.14.0: moments with tags and places, a memory widget, a photo book as PDF, a title of your own for your first day, holidays you can turn off one by one, and the day you have been together for half of someone's life
