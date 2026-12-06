package com.example

import com.example.core.preferences.DistanceUnit
import com.example.core.preferences.TempUnit
import com.example.core.util.FormatUtils
import com.example.data.repository.WeatherRepository
import com.example.domain.astro.AstronomyEngine
import com.example.domain.astro.CelestialCatalog
import com.example.domain.astro.OmmElements
import com.example.domain.astro.Sgp4Propagator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `sgp4 propagates ISS OMM elements to valid LEO altitude speed and passes`() {
        val issOmm = OmmElements(
            noradCatId = 25544,
            objectName = "ISS (ZARYA)",
            objectId = "1998-067A",
            category = "Space Stations",
            epochIso = "2026-12-06T12:00:00.000000",
            meanMotionRevPerDay = 15.495,
            eccentricity = 0.00045,
            inclinationDeg = 51.64,
            raOfAscNodeDeg = 120.5,
            argOfPericenterDeg = 45.2,
            meanAnomalyDeg = 210.0,
            bstar = 0.00012,
            meanMotionDot = 0.00005,
            meanMotionDdot = 0.0
        )
        val epochMillis = Sgp4Propagator.parseEpochMillis(issOmm.epochIso)
        val propagated = Sgp4Propagator.propagate(
            elements = issOmm,
            targetMillis = epochMillis + 15 * 60_000L,
            observerLatDeg = 33.6844,
            observerLonDeg = 73.0479
        )
        assertTrue("ISS altitude should be in LEO (350-460 km), got ${propagated.altitudeKm}", propagated.altitudeKm in 350.0..460.0)
        assertTrue("ISS orbital speed should be ~7.66 km/s, got ${propagated.speedKmS}", propagated.speedKmS in 7.3..7.9)
        assertTrue("Latitude must be within inclination bounds", propagated.latitudeDeg in -52.5..52.5)
        assertTrue("Longitude must be normalized", propagated.longitudeDeg in -180.0..180.0)

        val track = Sgp4Propagator.predictGroundTrack(issOmm, epochMillis)
        assertTrue("Ground track should contain multiple points", track.size > 20)

        val passes = Sgp4Propagator.predictPasses(issOmm, 33.6844, 73.0479, epochMillis, hoursAhead = 48)
        assertTrue("Should predict at least 1 ISS pass over 48 hours", passes.isNotEmpty())
    }

    @Test
    fun `astronomy engine computes valid Sun Moon and all 8 Planet positions`() {
        val sampleMillis = 1_796_574_751_000L // Dec 2026
        val bodies = AstronomyEngine.computeAllCelestialBodies(sampleMillis, 33.6844, 73.0479)
        assertEquals(CelestialCatalog.allObjects.size, bodies.size)

        val moon = bodies.firstOrNull { it.spec.id == "moon" }
        val moonPhase = requireNotNull(moon?.moonPhaseInfo)
        assertTrue(moonPhase.illuminationPercent in 0.0..100.0)
        assertTrue(moonPhase.ageDays in 0.0..29.6)

        val sun = bodies.firstOrNull { it.spec.id == "sun" }
        assertNotNull(sun)
        assertTrue(sun!!.horizontal.azimuthDeg in 0.0..360.0)

        val jupiter = bodies.firstOrNull { it.spec.id == "jupiter" }
        assertNotNull(jupiter)
        assertTrue(jupiter!!.horizontal.azimuthDeg in 0.0..360.0)
        assertTrue(jupiter.horizontal.altitudeDeg in -90.0..90.0)
    }

    @Test
    fun `format utils handles compass bearings and unit conversions`() {
        assertEquals("N", FormatUtils.azimuthToCompass(0.0))
        assertEquals("E", FormatUtils.azimuthToCompass(90.0))
        assertEquals("S", FormatUtils.azimuthToCompass(180.0))
        assertEquals("W", FormatUtils.azimuthToCompass(270.0))
        assertEquals("20°C", FormatUtils.formatTemp(20.0, TempUnit.CELSIUS))
        assertEquals("68°F", FormatUtils.formatTemp(20.0, TempUnit.FAHRENHEIT))
        assertEquals("10.0 km", FormatUtils.formatDistanceKm(10.0, DistanceUnit.METRIC))
        assertEquals("On Ground", FormatUtils.formatAircraftAltitude(0, isOnGround = true, DistanceUnit.METRIC))
        assertEquals("Unavailable", FormatUtils.formatAircraftAltitude(null, isOnGround = false, DistanceUnit.METRIC))
    }

    @Test
    fun `weather repository maps WMO codes and observing quality`() {
        assertEquals("Clear Sky", WeatherRepository.wmoCodeDescription(0))
        assertEquals("Thunderstorm", WeatherRepository.wmoCodeDescription(95))
        assertEquals("Excellent Observing", WeatherRepository.skyObservingQuality(10))
        assertEquals("Cloudy / Poor Visibility", WeatherRepository.skyObservingQuality(85))
    }
}
