# Patches

> Generated from `patches-list.json` — **v1.3.0** (`main`) · **4 patches** across **1 app** · back to [README](README.md)

---

## Glovo (com.glovo)

**Supported versions:** `2026.49.0`

| Patch | Details |
|---|---|
| **Disable telemetry** | Disables Firebase Analytics, Crashlytics, Performance and Sessions, Google Analytics events, Adjust attribution/events, Perseus analytics and Datadog RUM. Push notifications and Firebase Messaging keep working. No residential-proxy SDK is present in this app version. |
| **Hide ads** | Removes the advertising components from the home feed and other BDUI screens, the sticky ad bar and the ad slot on the ongoing order screen. |
| **MicroG-RE maps support** | Draws Google Maps with MicroG-RE's Mapbox renderer, which needs no API key and does not check the app's signing certificate. Fixes the black map in a re-signed app. Needs MicroG-RE 7.0.0 or later installed. Without it the app keeps using Google Play Services. |
| **Skip splash intro** | Skips Glovo's animated launch screen and opens the main screen directly. |

---
