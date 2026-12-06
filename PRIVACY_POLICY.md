# Aasman360 Privacy Policy

**Last Updated:** December 2026

Aasman360 ("we", "our", "the app") is designed as a privacy-first personal Earth and Space Exploration Control Center.

## 1. AI Token Security
- Your personal AI Token is entered directly by you and encrypted locally on your device using **Android Keystore (AES-256-GCM)**.
- Your token is never hardcoded, never written to application logs, never sent to any third-party analytics server, and can be changed or deleted anytime in **Settings**.
- AI requests are transmitted strictly over **HTTPS** using the `x-goog-api-key` request header.

## 2. Location Data
- Device location (`ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION`) is optional and requested only when you choose to detect your GPS coordinates.
- You may enter or select a city manually without granting GPS permission.
- Coordinates are stored locally in Jetpack DataStore and used solely to compute horizon altitudes, satellite pass predictions, local weather forecasts (Open-Meteo), and nearby ADS-B aircraft queries (`api.adsb.lol`).

## 3. Local Storage & Caching
- Satellite OMM catalogs, weather forecasts, saved favorites, notifications, and AI conversation history are stored locally in an on-device SQLite database (Room).
- Android cloud auto-backup (`android:allowBackup="false"`) is disabled so sensitive local state is not uploaded automatically.

## 4. Network Providers
When online, Aasman360 connects via HTTPS to:
- `celestrak.org` (public satellite orbital elements)
- `api.adsb.lol` (public ADS-B aircraft positions)
- `api.open-meteo.com` & `geocoding-api.open-meteo.com` (public weather forecasts & city search)
- `api.rainviewer.com` & `tilecache.rainviewer.com` (public weather radar tiles)
- `basemaps.cartocdn.com` (OpenStreetMap / CARTO basemap tiles)
- `generativelanguage.googleapis.com` (only when you configure your AI Token and send a prompt)

## 5. User Controls
You can clear AI chat history, remove favorites, clear notifications, switch to manual coordinates, or delete your AI Token directly inside the app at any time.
