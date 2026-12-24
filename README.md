<p align="center">
  <img src="docs/icon.png" width="96" height="96" alt="Nova Rediscovery Companion icon" />
</p>

<h1 align="center">Nova Rediscovery Companion</h1>

<p align="center">
  <strong>A no-root, no-Shizuku, no-ADB replacement for Nova Google Companion.</strong><br />
  Restore your personalized left-swipe Google Discover feed in Nova Launcher in under a minute.
</p>

<p align="center">
  <img src="docs/trailer.gif" width="480" alt="Nova Rediscovery Companion overview trailer" />
</p>

---

## Screenshots

<table align="center">
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/feed-dark.png" width="210" alt="Discover feed in Dark mode" /><br />
      <strong>Discover Feed (Dark)</strong><br />
      <sub>Personalized stories in Google's native dark theme—no logo, search bar, or footer clutter.</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/feed-dark-bottom.png" width="210" alt="Bottom of Discover feed with Load More Stories button" /><br />
      <strong>Load More Stories</strong><br />
      <sub>1-tap refresh pill at the bottom of each 10-card batch (pull-to-refresh at the top works too).</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/feed-light.png" width="210" alt="Discover feed in Light mode" /><br />
      <strong>Discover Feed (Light)</strong><br />
      <sub>Native light mode synced automatically with your chosen theme or Android system setting.</sub>
    </td>
  </tr>
</table>

<table align="center">
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/news-dark.png" width="210" alt="Google News mode in Dark theme" /><br />
      <strong>Google News Mode</strong><br />
      <sub>Full-screen feed with category tabs &amp; multi-source story coverage — great worldwide or for finer topic control (header &amp; bottom bar hidden, smart horizontal scrolling).</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/setup-dark.png" width="210" alt="5-step setup screen in Dark mode" /><br />
      <strong>Setup Checklist (System / Dark)</strong><br />
      <sub>Live diagnostics, Battery tip, Theme selector, and Feed source toggle (Discover or worldwide Google News).</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/setup-light.png" width="210" alt="5-step setup screen in Light mode" /><br />
      <strong>Setup Checklist (Light)</strong><br />
      <sub>Switch between System default, Light, or Dark anytime — applies to both Discover and Google News.</sub>
    </td>
  </tr>
</table>

## Why I Built This
When a Google change broke the official **Nova Google Companion**, the main workaround from the community required **root or Shizuku** just to keep the left-swipe Discover feed working.

If you're like me and just want your normal left-swipe Google Discover feed back in **Nova Launcher** without rooting your phone, setting up Shizuku, or running ADB commands—that's what **Nova Rediscovery Companion** is for.

You just install the APK, flip one permission, sign into Google once, and swipe right from your home screen like you used to.

## Who It's For
- **Nova Launcher users** whose official **Nova Google Companion** stopped working.
- Anyone who wants a **personalized Google Discover feed** on their leftmost home screen page **without root, Shizuku, or ADB**.
- Users who prefer a clean **light or dark mode feed** without the Google logo, search bar, or footer clutter.

## Limitations (and Outside the US)
Because this uses Google's mobile web feed rather than the native Google app overlay:
- **10 story cards per batch (Discover mode):** Google's mobile web homepage only serves 10 Discover cards at a time (the same limit you get opening `google.com` in mobile Chrome). Pull down to refresh at the top or tap **Load More Stories** at the bottom for a fresh batch.
- **Outside the US / only seeing Search or trending terms?** Unlike the native Google app, Google's mobile web `google.com` homepage does not serve Discover cards in every country (for example, parts of Europe, Italy, Portugal, and Brazil). Switch **Step 5: Feed source** to **Google News** — it works worldwide in your local language, and is also a great choice even in the US if you prefer fine-tuned category tabs and multiple sources per story.

## How It Compares

| | Official Nova Google Companion | Other Community Fixes | **Nova Rediscovery Companion** |
| :--- | :---: | :---: | :---: |
| Works after Google's change | ❌ Broken | ✅ | ✅ |
| Requires Root | No | Often yes | **No** |
| Requires Shizuku / ADB | No | Yes | **No** |
| Personalized Google Discover | ✅ | ✅ | ✅ |
| Stories per batch | Infinite | Infinite | **10 at a time** (1-tap refresh) |

## Features
- **True native Nova swipe gesture:** Implements Nova Launcher's overlay AIDL interface (`com.google.android.libraries.launcherclient.ILauncherOverlay` and `com.android.launcher3.ILauncherOverlay`) so the feed slides smoothly in and out from your leftmost home screen.
- **Two feed sources (Discover or Google News):** Default to personalized **Google Discover** (10 stories/batch), or switch anytime to full-screen **Google News** for fine-tuned category tabs (`For you`, `Headlines`, `Local`, `World`, `Business`, `Technology`, `Sports`, etc.), multi-source coverage per story (`See more`), and reliable worldwide availability—with both top and bottom bars hidden and smart horizontal category scrolling.
- **System, Light, or Dark theme:** Defaults to **System** (follows Android's light/dark theme automatically, including sunset schedules) and lets you switch to **Light** or **Dark** right in the setup app with zero extra permissions. Uses Google's built-in theme (`cs=2` dark / `cs=1` light) and hides only the top logo/search/tabs area and footer—keeping it lightweight and resilient to layout changes. When **Light** is forced over a Dark system theme, subtle translucent dark bar scrims keep the status and navigation icons readable.
- **Zero-flash reloads:** A theme-matched loading veil (`#202124` in dark mode, `#FFFFFF` in light mode) hides refreshes until the top bar is removed, so the Google logo and search bar never flash on screen.
- **Fast article reading:** External news links open in **Chrome Custom Tabs** and pressing Back returns you to the exact same scroll spot in your feed.
- **Clean standby handling:** Dismisses the overlay automatically when the screen turns off so it never lingers over your home screen icons.
- **Instant 4-step setup app with live self-diagnostics:** Confirms overlay permission, Google Sign-In, actual Nova Launcher bind/attach/swipe status, a Battery optimization tip when restricted, a **System / Light / Dark** theme selector, and a 1-tap **Copy Diagnostics** button for troubleshooting.

## Compatibility & Requirements
- **Android version:** **Android 10 (API 29) and newer** — supports Android 10, 11, 12, 13, 14, 15, and 16+. (`minSdk 29`, `targetSdk 34`.)
- **Device architecture:** **Universal APK** (no native `.so` libraries) — works on `arm64-v8a`, `armeabi-v7a`, `x86`, and `x86_64` phones, tablets, foldables, and emulators.
- **Required software:**
  - **Nova Launcher** with the **Google** Feed provider option.
  - **Android System WebView** (or Chrome) kept reasonably up to date.
  - **Original Nova Google Companion uninstalled** (conflicts with package name `com.teslacoilsw.launcherclientproxy`).
- **Required permissions:** Only **Internet**, **Network State**, and **Display over other apps** (`SYSTEM_ALERT_WINDOW`). No root, no Shizuku, no ADB, no accessibility service.
- **Browser for article links:** Uses **Chrome Custom Tabs** if a supporting browser (Chrome, Edge, Brave, Firefox, etc.) is installed, and falls back to your default browser otherwise.

## Installation & Setup
1. **Uninstall** the original **Nova Google Companion** APK if it's still installed.  
   *(Android only allows one app with package name `com.teslacoilsw.launcherclientproxy`.)*
2. Download and install the latest APK from **Releases**.
3. Open **Nova Rediscovery Companion** once:
   - **Step 1:** Tap **Allow** to grant **Display over other apps**.
   - **Step 2:** Tap **Sign In**, log into your Google account so Discover shows your interests, then tap **Done**.
   - **Step 3:** Confirm **Nova Launcher** shows **Ready**.
   - **Step 4:** Choose **System** (default), **Light**, or **Dark** theme.
   - **Step 5:** Keep **Discover** (personalized, 10 stories/batch) or switch to **Google News** (category tabs, multiple sources per story, works worldwide).
4. Open **Nova Settings → Feed page** (or Integrations):
   - Set **Feed provider** to **Google**.
   - Make sure **Infinite scroll** is turned **off** under **Nova Settings → Home screen**.
   - Restart Nova Launcher if needed, confirm **Step 3** shows **Ready**, then swipe right from your leftmost home screen.

Once steps 1–3 say **Ready** (and you've picked a theme if you don't want **System** default), you can close the setup app—you can reopen it anytime to switch between **System**, **Light**, and **Dark**.

## FAQ
**Why is the package name `com.teslacoilsw.launcherclientproxy`?**  
Nova Launcher specifically looks for that hardcoded package name and service (`.GoogleOverlayProxyService`) to recognize a Google Discover companion. Using any other package name prevents Nova from detecting it.

**Why do release APKs have `android:debuggable="true"` (`FLAG_DEBUGGABLE`)?**  
Nova Launcher checks `FLAG_DEBUGGABLE` on `com.teslacoilsw.launcherclientproxy` before binding to `.GoogleOverlayProxyService` (matching the original official Nova Google Companion). Without that flag, Nova sees the app in settings but silently refuses to connect.

**Why did Google break the original companion / why might I need to update someday?**  
This app depends on Google's mobile web `google.com` Discover layout. If Google changes that page's HTML in a major way, the tiny cleanup script in `app/src/main/assets/glass_theme.js` may need a quick update.

**Is my Google login sent anywhere else?**  
No. You sign in directly on `accounts.google.com` inside Android's standard `WebView`, and cookies stay strictly on your device. There are no trackers, analytics, or third-party servers.

**Does it work on every Android phone and Nova Launcher version?**  
It targets Android 10+ (`minSdk 29`, `targetSdk 34`) across all CPU architectures and has been live-tested on a Samsung Galaxy S22 Ultra running Android 16. It should work on any modern Nova Launcher version that offers the Google Feed provider option.

## Building from Source
Requires Android SDK (API 35) and JDK 17+.

```bash
./gradlew assembleDebug
```

On Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## License
MIT — see [LICENSE](LICENSE).
