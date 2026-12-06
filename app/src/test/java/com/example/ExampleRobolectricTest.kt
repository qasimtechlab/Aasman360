package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.security.SecureTokenManager
import com.example.core.security.TokenCipher
import com.example.core.util.FormatUtils
import com.example.domain.astro.AstronomyEngine
import com.example.domain.astro.OmmElements
import com.example.domain.astro.Sgp4Propagator
import com.example.ui.screens.OnboardingFlowScreen
import com.example.ui.theme.Aasman360Theme
import com.example.ui.viewmodel.MainViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app name matches Aasman360`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Aasman360", context.getString(R.string.app_name))
    }

    @Test
    fun `sgp4 propagates ISS OMM elements to valid LEO altitude and speed`() {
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
        assertTrue("ISS altitude should be in LEO range (350-460 km), got ${propagated.altitudeKm}", propagated.altitudeKm in 350.0..460.0)
        assertTrue("ISS orbital speed should be ~7.66 km/s, got ${propagated.speedKmS}", propagated.speedKmS in 7.3..7.9)
        assertTrue("Latitude must be within inclination bounds", propagated.latitudeDeg in -52.5..52.5)
        assertTrue("Longitude must be normalized", propagated.longitudeDeg in -180.0..180.0)

        val track = Sgp4Propagator.predictGroundTrack(issOmm, epochMillis)
        assertTrue("Ground track should contain multiple points", track.size > 20)
    }

    @Test
    fun `astronomy engine computes valid Sun Moon and Planet coordinates`() {
        val sampleMillis = 1_796_574_751_000L // Dec 2026
        val bodies = AstronomyEngine.computeAllCelestialBodies(sampleMillis, 33.6844, 73.0479)
        assertTrue("Catalog should include >30 bodies", bodies.size > 30)

        val moon = bodies.firstOrNull { it.spec.id == "moon" }
        assertNotNull(moon?.moonPhaseInfo)
        assertTrue(moon!!.moonPhaseInfo!!.illuminationPercent in 0.0..100.0)

        val jupiter = bodies.firstOrNull { it.spec.id == "jupiter" }
        assertNotNull(jupiter)
        assertTrue(jupiter!!.horizontal.azimuthDeg in 0.0..360.0)
        assertTrue(jupiter.horizontal.altitudeDeg in -90.0..90.0)
    }

    @Test
    fun `secure token manager saves retrieves and deletes encrypted token`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val xorTestCipher = object : TokenCipher {
            override fun encrypt(plainText: String): Pair<ByteArray, ByteArray> {
                val iv = byteArrayOf(1, 2, 3, 4)
                val out = plainText.toByteArray().mapIndexed { i, b -> (b.toInt() xor iv[i % iv.size].toInt()).toByte() }.toByteArray()
                return iv to out
            }

            override fun decrypt(iv: ByteArray, cipherText: ByteArray): String {
                val plain = cipherText.mapIndexed { i, b -> (b.toInt() xor iv[i % iv.size].toInt()).toByte() }.toByteArray()
                return String(plain)
            }
        }
        val manager = SecureTokenManager(context, xorTestCipher)
        manager.deleteToken()
        assertFalse(manager.hasToken())

        assertTrue(manager.saveToken("test_token_value_123"))
        assertTrue(manager.hasToken())
        assertEquals("test_token_value_123", manager.getToken())

        manager.deleteToken()
        assertFalse(manager.hasToken())
        assertNull(manager.getToken())
    }

    @Test
    fun `onboarding flow navigates from Welcome to Location to AI Token step`() {
        val app = ApplicationProvider.getApplicationContext<AasmanApp>()
        val vm = MainViewModel.Factory(app.container).create(MainViewModel::class.java)

        composeRule.setContent {
            Aasman360Theme {
                OnboardingFlowScreen(viewModel = vm)
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Welcome to Aasman360").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_welcome_next").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Set Your Observation Site").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_location_next").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Connect Your AI Assistant").assertIsDisplayed()
        composeRule.onNodeWithTag("get_ai_token_button").assertIsDisplayed()
        composeRule.onNodeWithTag("skip_for_now_button").assertIsDisplayed()
    }

    @Test
    fun `format utils handles compass bearings and unit conversions`() {
        assertEquals("N", FormatUtils.azimuthToCompass(0.0))
        assertEquals("E", FormatUtils.azimuthToCompass(90.0))
        assertEquals("S", FormatUtils.azimuthToCompass(180.0))
        assertEquals("W", FormatUtils.azimuthToCompass(270.0))
        assertEquals("20°C", FormatUtils.formatTemp(20.0, com.example.core.preferences.TempUnit.CELSIUS))
        assertEquals("68°F", FormatUtils.formatTemp(20.0, com.example.core.preferences.TempUnit.FAHRENHEIT))
    }
}
