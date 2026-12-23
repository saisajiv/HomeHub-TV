# Home Hub TV 📺

Android TV app that opens **https://saisajiv.github.io/HomeHub/** fullscreen,
made for the TV remote: arrow keys move a purple focus ring, OK/Enter clicks,
Back goes back a page (then asks before closing), Menu reloads.
Mouse and touch work too. Internet required — it's the live Home Hub website
inside an app shell, so it always shows the newest version.

- Package: `com.saisajiv.homehubtv` · Version 1.0 · Android 6.0+ (API 23+)
- Works on Android TV / Google TV (shows in the apps row with a banner)
  and also installs on phones/tablets.
- Signed with a debug key — perfect for installing on your own TV,
  not for the Play Store.

## Install on your TV

1. Copy **HomeHub-TV.apk** to the TV — easiest ways:
   - USB stick into the TV, open it with the TV's file manager, tap the APK, or
   - Install the free **Downloader** app / **Send Files to TV** app on the TV
     and send the APK from your phone/computer.
2. If the TV asks, allow **install from unknown apps** for that file manager /
   Downloader app (Settings → Apps → Special app access → Install unknown apps).
3. Tap **Install**, then open **Home Hub TV** from the TV apps row.
4. Remote: ↑ ↓ ← → move · OK open · Back back/close · Menu reload.

## Rebuild from source

Needs JDK 17 + Android build-tools 34 + platform android-34, then:

```bash
bash build.sh
```

That regenerates icons/banner (`make-icons.py`), compiles the Java WebView
activity, and produces `../HomeHub-TV.apk` (debug-signed).
