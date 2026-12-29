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
    <td align="center" width="25%">
      <img src="docs/screenshots/news-dark.png" width="175" alt="Google News mode in Dark theme" /><br />
      <strong>Google News</strong><br />
      <sub>Category tabs &amp; multi-source coverage worldwide (bars hidden, smart sideways scroll).</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/npr-dark.png" width="175" alt="NPR mode in Dark theme" /><br />
      <strong>NPR News</strong><br />
      <sub>US &amp; world news with inline audio clips &amp; live radio player — sponsor slots hidden, no login required.</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/setup-dark.png" width="175" alt="Redesigned Setup and Preferences screen in Dark mode" /><br />
      <strong>Setup (Dark)</strong><br />
      <sub>Flat Settings-style UI with logo-matched accents, live status, and segmented selectors.</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/setup-light.png" width="175" alt="Redesigned Setup and Preferences screen in Light mode" /><br />
      <strong>Setup (Light)</strong><br />
      <sub>System default, Light, or Dark — synced across the app and overlay feeds.</sub>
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
- **Outside the US / only seeing Search or trending terms?** Unlike the native Google app, Google's mobile web `google.com` homepage does not serve Discover cards in every country (for example, parts of Europe, Italy, Portugal, and Brazil). Switch **Feed source** to **Google News** (works worldwide in your local language, with category tabs and multi-source coverage) or **NPR** (clean US & world news with inline audio clips — no login required).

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
- **Three feed sources (Discover, Google News, or NPR):**
  - **Discover** *(default)*: Personalized mobile web Discover feed (10 stories/batch with 1-tap **Load More Stories**).
  - **Google News**: Full-screen category tabs (`For you`, `Headlines`, `Local`, `World`, `Business`, `Technology`, `Sports`, etc.) and multi-source coverage per story — works worldwide with top and bottom bars hidden and smart horizontal tab scrolling.
  - **NPR**: Clean US and world news with **Sponsor Message** slots and station popups hidden, while keeping inline audio clips (`▶`) and the sticky bottom live-radio/player bar — no login required (optional sign-in available in the menu).
- **System, Light, or Dark theme:** Defaults to **System** (follows Android's light/dark theme automatically, including sunset schedules) and lets you switch to **Light** or **Dark** right in the setup app with zero extra permissions. Uses Google's built-in theme (`cs=2` dark / `cs=1` light) and hides only the top logo/search/tabs area and footer—keeping it lightweight and resilient to layout changes. When **Light** is forced over a Dark system theme, subtle translucent dark bar scrims keep the status and navigation icons readable.
- **Zero-flash reloads:** A theme-matched loading veil hides refreshes until the top bar is removed, so the Google logo and search bar never flash on screen.
- **Fast article reading:** External news links open in **Chrome Custom Tabs** and pressing Back returns you to the exact same scroll spot in your feed.
- **Clean standby handling:** Dismisses the overlay automatically when the screen turns off so it never lingers over your home screen icons.
- **Clean, flat Settings-style app with live diagnostics & update checks:** Organized into **Setup** (overlay permission, Google account marked optional for Google News/NPR, live Nova bind/attach/swipe status, and an optional OEM-agnostic battery tip for older/lower-end devices) and **Preferences** (**Feed source** and **Theme** segmented selectors), plus **Preview feed**, **Copy diagnostics**, and **Check for updates** (checks GitHub Releases with zero extra permissions and opens the `.apk` download in your browser).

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
   - Under **Setup**:
     - Tap **Allow** on **Display over other apps**.
     - Tap **Sign In** on **Google account** to personalize Discover *(optional if you pick Google News or NPR)*.
     - Confirm **Nova Launcher** shows **Ready**.
     - *(Optional)* Most phones work fine without touching **Battery optimization**. If the feed stops responding or closes unexpectedly — especially on older or lower-end devices — tap **Settings** and set Battery to **Unrestricted**.
   - Under **Preferences**:
     - Pick your **Feed source**: **Discover**, **Google News**, or **NPR**.
     - Pick your **Theme**: **System** (default), **Light**, or **Dark**.
4. Open **Nova Settings → Feed page** (or Integrations):
   - Set **Feed provider** to **Google**.
   - Make sure **Infinite scroll** is turned **off** under **Nova Settings → Home screen**.
   - Restart Nova Launcher if needed, confirm **Nova Launcher** shows **Ready**, then swipe right from your leftmost home screen.

Once Setup shows **Ready**, you can close the app—reopen it anytime to switch feed sources, change themes, preview your feed, or copy diagnostics.

## FAQ
**Why is the package name `com.teslacoilsw.launcherclientproxy`?**  
Nova Launcher specifically looks for that hardcoded package name and service (`.GoogleOverlayProxyService`) to recognize a Google Discover companion. Using any other package name prevents Nova from detecting it.

**Why do release APKs have `android:debuggable="true"` (`FLAG_DEBUGGABLE`)?**  
Nova Launcher checks `FLAG_DEBUGGABLE` on `com.teslacoilsw.launcherclientproxy` before binding to `.GoogleOverlayProxyService` (matching the original official Nova Google Companion). Without that flag, Nova sees the app in settings but silently refuses to connect.  
*Security note:* That flag only allows local debugging tools (USB debugging, wireless debugging, or Shizuku) to inspect app data if you explicitly enable and approve them — ordinary apps still cannot read it. With debugging left off (the Android default), it isn't exposed.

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
