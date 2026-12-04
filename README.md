# App Blocker

A simple Android study-focus app. Select distracting apps, optionally set a daily time window, and redirect attempts to open selected apps to WhatsApp.

## Build
Open this repository in Android Studio, or push a commit to run **Build APK** under GitHub Actions. The workflow uploads a debug APK as an artifact.

## Setup on your phone
1. Install the generated APK.
2. Open App Blocker and choose the apps to block.
3. Optionally enable a daily schedule and choose its start/end times.
4. Tap **Enable app detection** and enable App Blocker's Accessibility Service in Android Settings.

Accessibility access is required because Android does not let ordinary apps reliably detect which app is currently in the foreground. The service only checks app package names against the block list stored locally on your device.

## Behaviour
- With scheduling off, selected apps are blocked whenever the service is enabled.
- With scheduling on, selected apps are blocked only during the configured daily time window.
- If the time window crosses midnight, it is handled correctly.
- When a blocked app is opened, App Blocker opens WhatsApp. If WhatsApp is not installed, it opens App Blocker instead.
- You can turn off app detection or clear an app's checkbox at any time.

This is a personal-use utility. Android may show an Accessibility permission warning because the service observes app-window changes.
