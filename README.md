# Aasman360 (آسمان 360)

**Explore Everything Above You.**

Aasman360 is a native Android Earth and Space Exploration Control Center built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, Android Keystore, MapLibre, and pure-Kotlin SGP4 & astronomical ephemeris engines.

## Implemented Features

1. **First-Time Onboarding & Personal AI Token Setup**
   - Welcome overview, runtime GPS location permission & manual city search (Open-Meteo Geocoding + curated cities).
   - User-owned AI Token configuration (`GET AI TOKEN` -> `https://aistudio.google.com/app/apikey`), `Show Token` / `Hide Token`, `Test Token`, `Save Token`, `Skip for Now`, and `AI CONNECTION SUCCESSFUL` verification.
   - Tokens are encrypted on-device using Android Keystore (`AES/GCM/NoPadding`) and transmitted only via `x-goog-api-key` headers without logging.

2. **Main Control Center Dashboard**
   - Top bar with Aasman360 orbital logo, current observation site, live Local & UTC clocks, notifications, and settings.
   - Interactive 3D-projected Earth Globe with touch rotation, real-time solar terminator shadow, ISS marker & ground track, cataloged satellites, nearby aircraft, and user beacon.
   - Live weather, Moon phase, visible planets, ISS status, Quick Access tiles, and Live/Cached data freshness indicators.

3. **Sky Explorer & Interactive Earth Map (`Explore`)**
   - Real-time astronomical ephemeris (Sun, Moon phase/illumination, Mercury through Neptune, 34 bright stars, Orion/Ursa Major/Cassiopeia/Summer Triangle constellations, and 10 Messier deep-sky objects).
   - Interactive 2D sky dome with touch pan + optional Sensor AR sky orientation mode with figure-8 calibration guidance.
   - Observation time shifter (`Live`, `-3h`, `-1h`, `+1h`, `+3h`, `+6h`, `+12h`), rise/set times, altitude/azimuth, and search.
   - Unified MapLibre Earth Map with CARTO Dark Matter basemap, RainViewer radar, ISS track, satellite markers, aircraft markers, and city search.

4. **Global Satellite Tracker & Dedicated ISS Tracker (`Satellites`)**
   - Live CelesTrak GP OMM JSON integration across 9 categories (Space Stations, Starlink, Weather, Navigation, Communication, Earth Observation, Scientific Missions, Bright & Research, Debris & Rocket Bodies) with 6-hour Room caching.
   - Pure-Kotlin Vallado SGP4 propagator calculating real-time lat/lon, altitude, orbital speed, observer elevation/azimuth, sunlight illumination, ground tracks, and 48-hour pass predictions.
   - Dedicated ISS Tracker with visible-pass notification toggle (`POST_NOTIFICATIONS` runtime check).

5. **Live Aircraft Radar (`Flights`)**
   - Real-time `api.adsb.lol` v2 open-data integration with tap-to-scan MapLibre map, callsign/ICAO24 search, 15-second rate-limit throttling, 429 backoff, and strict null-preservation (missing registration/type fields are never invented).

6. **Weather Intelligence & Global Radar (`Weather`)**
   - Open-Meteo current analysis, 24h hourly strip, 7-day forecast, sunrise/sunset, atmospheric pressure, visibility, and sky observing quality.
   - Animated RainViewer precipitation radar overlay with timeline scrubber and Play/Pause controls.

7. **Aasman AI & Object Detail Pages (`AI`)**
   - Object detail sheets for stars, planets, deep-sky objects, satellites, and aircraft with Favorites and "Ask Aasman AI" handoff passing verified telemetry context.
   - Supports English and Urdu (`اردو`) responses, Simple vs Technical explanation modes, conversation history in Room, copyable replies, and graceful offline/error handling.

## Data Sources & Attribution

- **Satellite Orbital Elements:** CelesTrak GP OMM (`https://celestrak.org/`)
- **ADS-B Aircraft Telemetry:** adsb.lol Open Data API (`https://api.adsb.lol/`)
- **Weather & Geocoding:** Open-Meteo (`https://open-meteo.com/`)
- **Weather Radar Tiles:** RainViewer (`https://www.rainviewer.com/api.html`)
- **Map Basemap:** © OpenStreetMap contributors © CARTO
- **Celestial Calculations:** Meeus / Standish JPL Keplerian ephemeris & Hipparcos/Messier public catalogs

## Known Limitations

- **SGP4 Propagated Estimates:** Satellite and ISS coordinates are mathematical SGP4 propagations from CelesTrak OMM elements, not live spacecraft telemetry. High-altitude deep-space orbits (GEO/GPS) use secular near-Earth perturbation approximations when orbital period exceeds 225 minutes.
- **ADS-B Coverage:** `adsb.lol` is community-fed; regions without nearby receivers will report fewer or zero aircraft.
- **Catalog Size Cap:** Large constellations (e.g., Starlink) are capped at 150 active entries per category refresh to protect mobile memory, bandwidth, and battery on older/ARMv7 devices.
- **Offline Maps & AI:** Live AI queries, geocoding, radar tiles, and fresh ADS-B data require internet access; previously fetched weather and OMM satellite catalogs remain available offline with visible "CACHED" / "OFFLINE CACHE" badges.
