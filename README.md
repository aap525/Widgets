# App Group Widget

An Android home-screen widget that shows a group of app shortcuts, where the active
group can switch automatically by time of day, by location (geofence), or manually
via a button. Also includes an in-app "Live Widget Dashboard" that does the same thing
for real, live Android widgets (weather, calendar, etc).

## Features

**Home-screen widget (app shortcuts)**
- **Profiles**: each profile bundles a set of app groups, switch rules, and a look.
  Place multiple widgets on your home screen and bind them to the *same* profile to
  keep them fully in sync — same active group, switching together.
- Multiple named groups per profile, each with any number of app shortcuts, chosen
  from every launchable app installed on your phone.
- Time-based and location-based (geofence) switch rules, plus a manual cycle button
  on the widget (can be hidden per-profile).
- Appearance customization per profile: transparent / solid / gradient background,
  preset color swatches or a custom RGB picker, pattern overlays (dots/stripes/grid),
  adjustable opacity and corner radius, with a live preview.
- Manage profiles from the app's launcher icon, independent of any widget placement.

**Live Widget Dashboard (real widgets, in-app)**
- A screen inside the app — not a home-screen widget — that hosts actual, live
  third-party widgets (weather, calendar, clock, whatever's installed) and switches
  which group of them is shown by time, location, or a manual button, same rule
  engine as above.
- **Why not on the home screen?** Android doesn't allow any app to embed another
  app's live widget inside its own home-screen widget — only the launcher app that
  owns the home screen can host arbitrary widgets there. A regular app *can* host
  widgets in its own screens (that's what this feature does), just not on the home
  screen itself. Open it from the app icon → "Live Widget Dashboards".

## Building the APK (no Android Studio required)

This repo includes a GitHub Actions workflow that builds a debug APK automatically.

1. Push this code to a GitHub repository using `git` from the command line — not
   GitHub's web drag-and-drop uploader, which is known to silently skip hidden
   folders like `.github/` and can corrupt binary files like `gradle-wrapper.jar`.

   ```
   cd widget-app
   git init
   git add .
   git commit -m "Initial commit"
   git branch -M main
   git remote add origin https://github.com/YOUR-USERNAME/YOUR-REPO-NAME.git
   git push -u origin main
   ```

2. Go to the repo's **Actions** tab. The "Build APK" workflow runs automatically on
   push (or trigger it manually via "Run workflow").
3. Download the **app-debug** artifact from the finished run — contains `app-debug.apk`.
4. Transfer it to your phone, allow "install unknown apps" when prompted, install.

## Building locally instead (optional)

With Android Studio or a JDK 17 + Android SDK installed:
```
./gradlew assembleDebug
```
APK lands at `app/build/outputs/apk/debug/app-debug.apk`.

## First-time setup on your phone

**Home-screen widget:**
1. Long-press home screen → Widgets → "App Group Widget" → drag it out.
2. Pick a profile (create new, or pick an existing one to sync with other widgets).
3. Add a group, pick apps, optionally add rules, customize appearance, toggle the
   manual button visibility. Tap Done.

**Live Widget Dashboard:**
1. Open the app from your app drawer → tap "Live Widget Dashboards".
2. Create a new dashboard, name it.
3. Add a widget group → "+ Add Widget" → pick any widget on your device → confirm/
   configure it if asked. Add more widgets to the same group if you want them shown
   together, or create more groups for different times/places.
4. Add time/location rules if wanted.
5. Tap "Open Dashboard" to view it live, or "Done" to just save it for later.

## Permissions

- **Location (foreground/background)**: needed for location-based switch rules.
  Android prompts for background access separately — grant "All the time" if asked.
- **Exact alarms**: needed for precise time-based switching.
- Adding a widget to a Live Widget Dashboard may trigger a one-time system dialog
  asking you to confirm you want to allow this app to add that specific widget —
  that's normal and required by Android for any app hosting widgets outside a launcher.

## Known limitations

- Location picking uses "use my current location" rather than a map picker, to avoid
  requiring a Google Maps API key for a self-build project.
- Geofence transitions use `ENTER` only, with a 30s loitering delay to reduce flapping.
- The home-screen widget's appearance bitmap is generated at its current size; resizing
  the widget refreshes it.
- Deleting a profile still linked to a placed home-screen widget doesn't remove the
  widget — it'll just show empty until reconfigured.
- Some third-party widgets may decline to render outside their home app's launcher,
  or may look slightly different than on your actual home screen (this is up to each
  widget's own implementation, not something this app controls).
