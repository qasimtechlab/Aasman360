package com.example.domain.astro

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class OmmElements(
    val noradCatId: Int,
    val objectName: String,
    val objectId: String,
    val category: String,
    val epochIso: String,
    val meanMotionRevPerDay: Double,
    val eccentricity: Double,
    val inclinationDeg: Double,
    val raOfAscNodeDeg: Double,
    val argOfPericenterDeg: Double,
    val meanAnomalyDeg: Double,
    val bstar: Double,
    val meanMotionDot: Double,
    val meanMotionDdot: Double,
    val classificationType: String = "U",
    val revAtEpoch: Int = 0,
    val isActiveOperational: Boolean = true,
    val dataSource: String = "CelesTrak OMM",
    val cachedAtMillis: Long = System.currentTimeMillis()
)

data class PropagatedSatellite(
    val elements: OmmElements,
    val latitudeDeg: Double,
    val longitudeDeg: Double,
    val altitudeKm: Double,
    val speedKmS: Double,
    val orbitalPeriodMinutes: Double,
    val azimuthDeg: Double,
    val elevationDeg: Double,
    val rangeKm: Double,
    val isAboveHorizon: Boolean,
    val isSunlit: Boolean,
    val isOpticallyVisible: Boolean,
    val propagatedAtMillis: Long
)

data class SatellitePass(
    val noradCatId: Int,
    val objectName: String,
    val aosMillis: Long,
    val tcaMillis: Long,
    val losMillis: Long,
    val maxElevationDeg: Double,
    val aosAzimuthDeg: Double,
    val losAzimuthDeg: Double,
    val durationSeconds: Long,
    val isOpticallyVisible: Boolean
)

data class GroundTrackPoint(
    val latitudeDeg: Double,
    val longitudeDeg: Double,
    val timestampMillis: Long
)

/**
 * Pure-Kotlin SGP4 / Keplerian-Perturbed Orbital Propagator using WGS-72 constants
 * matching CCSDS OMM orbital elements.
 */
object Sgp4Propagator {
    private const val TWO_PI = 2.0 * PI
    private const val DEG_TO_RAD = PI / 180.0
    private const val RAD_TO_DEG = 180.0 / PI
    private const val MIN_PER_DAY = 1440.0

    // WGS-72 Constants (Vallado Revisiting Spacetrack Report #3)
    private const val MU = 398600.8 // km^3 / s^2
    private const val XKE = 0.07436691613317342 // sqrt(MU) / RE^(3/2) * 60
    private const val EARTH_RADIUS_KM = 6378.135
    private const val J2 = 1.082616e-3
    private const val J3 = -2.53881e-6
    private const val J4 = -1.65597e-6
    private const val CK2 = 0.5 * J2
    private const val CK4 = -0.375 * J4
    private const val QOMS2T = 1.8802791590152706e-9
    private const val S_PARAM = 1.0122292801892716
    private const val XJ3 = J3

    // WGS-84 Geodetic Constants
    private const val WGS84_A = 6378.137
    private const val WGS84_F = 1.0 / 298.257223563
    private const val WGS84_E2 = WGS84_F * (2.0 - WGS84_F)

    fun parseEpochMillis(epochIso: String): Long {
        val cleaned = epochIso.trim().removeSuffix("Z")
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSS",
            "yyyy-MM-dd'T'HH:mm:ss.SSS",
            "yyyy-MM-dd'T'HH:mm:ss"
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(cleaned)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return System.currentTimeMillis()
    }

    fun millisToJulianDate(millis: Long): Double {
        return millis / 86_400_000.0 + 2440587.5
    }

    fun julianDateToGmstRad(jd: Double): Double {
        val tut1 = (jd - 2451545.0) / 36525.0
        var gmstSec = 67310.54841 +
            (876600.0 * 3600.0 + 8640184.812866) * tut1 +
            0.093104 * tut1 * tut1 -
            6.2e-6 * tut1 * tut1 * tut1
        gmstSec = ((gmstSec % 86400.0) + 86400.0) % 86400.0
        return (gmstSec / 240.0) * DEG_TO_RAD
    }

    fun propagate(
        elements: OmmElements,
        targetMillis: Long,
        observerLatDeg: Double,
        observerLonDeg: Double,
        observerAltKm: Double = 0.0
    ): PropagatedSatellite {
        val epochMillis = parseEpochMillis(elements.epochIso)
        val tsinceMin = (targetMillis - epochMillis) / 60_000.0

        val n0 = elements.meanMotionRevPerDay * TWO_PI / MIN_PER_DAY // rad/min
        val e0 = elements.eccentricity.coerceIn(1e-7, 0.99)
        val i0 = elements.inclinationDeg * DEG_TO_RAD
        val node0 = elements.raOfAscNodeDeg * DEG_TO_RAD
        val omega0 = elements.argOfPericenterDeg * DEG_TO_RAD
        val m0 = elements.meanAnomalyDeg * DEG_TO_RAD
        val bstar = elements.bstar

        // Recover Kozai -> Brouwer mean motion (a1, ao, xnodp)
        val a1 = (XKE / n0).pow(2.0 / 3.0)
        val cosio = cos(i0)
        val sinio = sin(i0)
        val theta2 = cosio * cosio
        val x3thm1 = 3.0 * theta2 - 1.0
        val eosq = e0 * e0
        val betao2 = 1.0 - eosq
        val betao = sqrt(betao2)
        val del1 = 1.5 * CK2 * x3thm1 / (a1 * a1 * betao * betao2)
        val ao = a1 * (1.0 - del1 * (1.0 / 3.0 + del1 * (1.0 + 134.0 / 81.0 * del1)))
        val delo = 1.5 * CK2 * x3thm1 / (ao * ao * betao * betao2)
        val xnodp = n0 / (1.0 + delo)
        val aodp = ao / (1.0 - delo)

        val perigee = (aodp * (1.0 - e0) - 1.0) * EARTH_RADIUS_KM
        var sFour = S_PARAM
        var qoms24 = QOMS2T
        if (perigee < 156.0) {
            sFour = if (perigee <= 98.0) 20.0 else perigee - 78.0
            qoms24 = ((120.0 - sFour) / EARTH_RADIUS_KM).pow(4.0)
            sFour = sFour / EARTH_RADIUS_KM + 1.0
        }

        val pinvsq = 1.0 / (aodp * aodp * betao2 * betao2)
        val tsi = 1.0 / (aodp - sFour)
        val eta = aodp * e0 * tsi
        val etasq = eta * eta
        val eeta = e0 * eta
        val psisq = abs(1.0 - etasq)
        val coef = qoms24 * tsi.pow(4.0)
        val coef1 = coef / psisq.pow(3.5)

        val c2 = coef1 * xnodp * (aodp * (1.0 + 1.5 * etasq + eeta * (4.0 + etasq)) +
            0.75 * CK2 * tsi / psisq * x3thm1 * (8.0 + 3.0 * etasq * (8.0 + etasq)))
        val c1 = bstar * c2
        val c4 = 2.0 * xnodp * coef1 * aodp * betao2 * (
            eta * (2.0 + 0.5 * etasq) + e0 * (0.5 + 2.0 * etasq) -
                2.0 * CK2 * tsi / (aodp * psisq) * (
                    -3.0 * x3thm1 * (1.0 - 2.0 * eeta + etasq * (1.5 - 0.5 * eeta)) +
                        0.75 * (1.0 - theta2) * (2.0 * etasq - eeta * (1.0 + etasq)) * cos(2.0 * omega0)
                    )
            )
        val c5 = 2.0 * coef1 * aodp * betao2 * (1.0 + 2.75 * (etasq + eeta) + eeta * etasq)

        val x1mth2 = 1.0 - theta2
        val x7thm1 = 7.0 * theta2 - 1.0
        val temp1 = 3.0 * CK2 * pinvsq * xnodp
        val temp2 = temp1 * CK2 * pinvsq
        val temp3 = 1.25 * CK4 * pinvsq * pinvsq * xnodp

        val xmdot = xnodp + 0.5 * temp1 * betao * x3thm1 +
            0.0625 * temp2 * betao * (13.0 - 78.0 * theta2 + 137.0 * theta2 * theta2)
        val omgdot = -0.5 * temp1 * (1.0 - 5.0 * theta2) +
            0.0625 * temp2 * (7.0 - 114.0 * theta2 + 395.0 * theta2 * theta2) +
            temp3 * (3.0 - 36.0 * theta2 + 49.0 * theta2 * theta2)
        val xhdot1 = -temp1 * cosio
        val xnodot = xhdot1 + (0.5 * temp2 * (4.0 - 19.0 * theta2) +
            2.0 * temp3 * (3.0 - 7.0 * theta2)) * cosio

        val omgcof = bstar * c3(e0, omega0, i0, aodp, xnodp, coef, sFour)
        val xmcof = if (e0 > 1e-4) (-2.0 / 3.0) * coef * bstar / eeta else 0.0
        val xnodcf = 3.5 * betao2 * xhdot1 * c1
        val t2cof = 1.5 * c1

        val isDeepSpace = (TWO_PI / xnodp) >= 225.0

        // Secular updates
        val xmdf = m0 + xmdot * tsinceMin
        val omgadf = omega0 + omgdot * tsinceMin
        val xnoddf = node0 + xnodot * tsinceMin

        val tsq = tsinceMin * tsinceMin
        val xnode = xnoddf + xnodcf * tsq

        val (tempa, tempe, templ, omega, xmp) = if (!isDeepSpace) {
            val delomg = omgcof * tsinceMin
            val delm = if (e0 > 1e-4) {
                xmcof * ((1.0 + eta * cos(xmdf)).pow(3.0) - (1.0 + eta * cos(m0)).pow(3.0))
            } else 0.0
            val temp = delomg + delm
            val xm = xmdf + temp
            val om = omgadf - temp
            val ta = 1.0 - c1 * tsinceMin - (if (perigee >= 220.0) (c4 * tsinceMin + t2cof * tsq) else 0.0)
            val te = bstar * (c4 * tsinceMin + c5 * (sin(xm) - sin(m0)))
            val tl = t2cof * tsq
            FiveDoubles(ta, te, tl, om, xm)
        } else {
            FiveDoubles(
                1.0 - c1 * tsinceMin,
                bstar * c4 * tsinceMin,
                t2cof * tsq,
                omgadf,
                xmdf
            )
        }

        val a = aodp * tempa * tempa
        val e = (e0 - tempe).coerceIn(1e-6, 0.99)
        val xl = xmp + omega + xnode + xnodp * templ

        val beta = sqrt(1.0 - e * e)
        val xn = XKE / a.pow(1.5)

        // Long period periodics
        val axn = e * cos(omega)
        val temp = 1.0 / (a * beta * beta)
        val xlcof = if (abs(cosio + 1.0) > 1.5e-12) {
            0.125 * XJ3 / CK2 * sinio * (3.0 + 5.0 * cosio) / (1.0 + cosio)
        } else {
            0.125 * XJ3 / CK2 * sinio * (3.0 + 5.0 * cosio) / 1.5e-12
        }
        val aycof = 0.25 * XJ3 / CK2 * sinio
        val xll = temp * xlcof * axn
        val aynl = temp * aycof
        val xlt = xl + xll
        val ayn = e * sin(omega) + aynl

        // Solve Kepler's Equation
        val capu = normalizeTwoPi(xlt - xnode)
        var epw = capu
        for (iter in 0 until 10) {
            val sinepw = sin(epw)
            val cosepw = cos(epw)
            val epwDelta = (capu - ayn * cosepw + axn * sinepw - epw) /
                (1.0 - cosepw * axn - sinepw * ayn)
            epw += epwDelta
            if (abs(epwDelta) < 1e-10) break
        }

        val sinepw = sin(epw)
        val cosepw = cos(epw)
        val ecose = axn * cosepw + ayn * sinepw
        val esine = axn * sinepw - ayn * cosepw
        val elsq = axn * axn + ayn * ayn
        val pl = a * (1.0 - elsq)
        val r = a * (1.0 - ecose)
        val rdot = XKE * sqrt(a) * esine / r
        val rfdot = XKE * sqrt(pl) / r

        val betal = sqrt(1.0 - elsq)
        val tempE = esine / (1.0 + betal)
        val cosu = (cosepw - axn + ayn * tempE) * a / r
        val sinu = (sinepw - ayn - axn * tempE) * a / r
        val u = atan2(sinu, cosu)
        val sin2u = 2.0 * sinu * cosu
        val cos2u = 2.0 * cosu * cosu - 1.0

        val tempPl = 1.0 / pl
        val tempPl2 = CK2 * tempPl * tempPl
        val rk = r * (1.0 - 1.5 * tempPl2 * betal * x3thm1) + 0.5 * CK2 * tempPl * x1mth2 * cos2u
        val uk = u - 0.25 * tempPl2 * x7thm1 * sin2u
        val xnodek = xnode + 1.5 * tempPl2 * cosio * sin2u
        val xinck = i0 + 1.5 * tempPl2 * cosio * sinio * cos2u
        val rdotk = rdot - xn * CK2 * tempPl * x1mth2 * sin2u
        val rfdotk = rfdot + xn * CK2 * tempPl * (x1mth2 * cos2u + 1.5 * x3thm1)

        // Orientation vectors
        val sinuk = sin(uk)
        val cosuk = cos(uk)
        val sinik = sin(xinck)
        val cosik = cos(xinck)
        val sinnok = sin(xnodek)
        val cosnok = cos(xnodek)

        val xmx = -sinnok * cosik
        val xmy = cosnok * cosik
        val ux = xmx * sinuk + cosnok * cosuk
        val uy = xmy * sinuk + sinnok * cosuk
        val uz = sinik * sinuk

        val vx = xmx * cosuk - cosnok * sinuk
        val vy = xmy * cosuk - sinnok * sinuk
        val vz = sinik * cosuk

        // TEME position (km) and velocity (km/s)
        val xTeme = rk * ux * EARTH_RADIUS_KM
        val yTeme = rk * uy * EARTH_RADIUS_KM
        val zTeme = rk * uz * EARTH_RADIUS_KM

        val vFactor = EARTH_RADIUS_KM / 60.0
        val vxTeme = (rdotk * ux + rfdotk * vx) * vFactor
        val vyTeme = (rdotk * uy + rfdotk * vy) * vFactor
        val vzTeme = (rdotk * uz + rfdotk * vz) * vFactor
        val speedKmS = sqrt(vxTeme * vxTeme + vyTeme * vyTeme + vzTeme * vzTeme)

        // TEME -> ECEF via GMST
        val jd = millisToJulianDate(targetMillis)
        val gmst = julianDateToGmstRad(jd)
        val cosG = cos(gmst)
        val sinG = sin(gmst)
        val xEcef = cosG * xTeme + sinG * yTeme
        val yEcef = -sinG * xTeme + cosG * yTeme
        val zEcef = zTeme

        // ECEF -> Geodetic (WGS-84 iterative)
        val lonRad = atan2(yEcef, xEcef)
        val p = sqrt(xEcef * xEcef + yEcef * yEcef)
        var latRad = atan2(zEcef, p * (1.0 - WGS84_E2))
        var altKm = 0.0
        for (k in 0 until 6) {
            val sinLat = sin(latRad)
            val nVal = WGS84_A / sqrt(1.0 - WGS84_E2 * sinLat * sinLat)
            altKm = p / cos(latRad).coerceAtLeast(1e-9) - nVal
            latRad = atan2(zEcef, p * (1.0 - WGS84_E2 * nVal / (nVal + altKm)))
        }

        val latDeg = latRad * RAD_TO_DEG
        val lonDeg = normalizeLonDeg(lonRad * RAD_TO_DEG)

        // Observer Topocentric Look Angles (Azimuth, Elevation, Range)
        val obsLatRad = observerLatDeg * DEG_TO_RAD
        val obsLonRad = observerLonDeg * DEG_TO_RAD
        val sinObsLat = sin(obsLatRad)
        val cosObsLat = cos(obsLatRad)
        val nObs = WGS84_A / sqrt(1.0 - WGS84_E2 * sinObsLat * sinObsLat)
        val obsX = (nObs + observerAltKm) * cosObsLat * cos(obsLonRad)
        val obsY = (nObs + observerAltKm) * cosObsLat * sin(obsLonRad)
        val obsZ = (nObs * (1.0 - WGS84_E2) + observerAltKm) * sinObsLat

        val dx = xEcef - obsX
        val dy = yEcef - obsY
        val dz = zEcef - obsZ
        val rangeKm = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-3)

        val sinObsLon = sin(obsLonRad)
        val cosObsLon = cos(obsLonRad)
        val south = sinObsLat * cosObsLon * dx + sinObsLat * sinObsLon * dy - cosObsLat * dz
        val east = -sinObsLon * dx + cosObsLon * dy
        val up = cosObsLat * cosObsLon * dx + cosObsLat * sinObsLon * dy + sinObsLat * dz

        val elevationDeg = asin((up / rangeKm).coerceIn(-1.0, 1.0)) * RAD_TO_DEG
        var azimuthDeg = atan2(east, -south) * RAD_TO_DEG
        if (azimuthDeg < 0.0) azimuthDeg += 360.0

        // Check solar illumination at satellite & darkness at observer
        val sunVec = AstronomyEngine.sunPositionEcefKm(targetMillis)
        val satSunlit = isSatelliteSunlit(xEcef, yEcef, zEcef, sunVec)
        val sunHorizon = AstronomyEngine.sunHorizontal(targetMillis, observerLatDeg, observerLonDeg)
        val observerInDarkness = sunHorizon.altitudeDeg < -4.0

        return PropagatedSatellite(
            elements = elements,
            latitudeDeg = latDeg,
            longitudeDeg = lonDeg,
            altitudeKm = altKm,
            speedKmS = speedKmS,
            orbitalPeriodMinutes = MIN_PER_DAY / elements.meanMotionRevPerDay.coerceAtLeast(0.01),
            azimuthDeg = azimuthDeg,
            elevationDeg = elevationDeg,
            rangeKm = rangeKm,
            isAboveHorizon = elevationDeg > 0.0,
            isSunlit = satSunlit,
            isOpticallyVisible = elevationDeg > 10.0 && satSunlit && observerInDarkness,
            propagatedAtMillis = targetMillis
        )
    }

    fun predictGroundTrack(
        elements: OmmElements,
        centerMillis: Long,
        minutesBefore: Int = 45,
        minutesAfter: Int = 55,
        stepMinutes: Int = 2
    ): List<GroundTrackPoint> {
        val points = mutableListOf<GroundTrackPoint>()
        var m = -minutesBefore
        while (m <= minutesAfter) {
            val t = centerMillis + m * 60_000L
            val state = propagate(elements, t, 0.0, 0.0)
            points.add(GroundTrackPoint(state.latitudeDeg, state.longitudeDeg, t))
            m += stepMinutes
        }
        return points
    }

    fun predictPasses(
        elements: OmmElements,
        observerLatDeg: Double,
        observerLonDeg: Double,
        startMillis: Long,
        hoursAhead: Int = 48,
        minMaxElevationDeg: Double = 10.0
    ): List<SatellitePass> {
        val passes = mutableListOf<SatellitePass>()
        val stepMs = 30_000L
        val endMillis = startMillis + hoursAhead * 3_600_000L

        var inPass = false
        var aosMillis = 0L
        var aosAz = 0.0
        var maxEl = -90.0
        var tcaMillis = 0L
        var lastAz = 0.0
        var anyOpticallyVisible = false

        var t = startMillis
        while (t <= endMillis) {
            val state = propagate(elements, t, observerLatDeg, observerLonDeg)
            if (state.elevationDeg > 0.0) {
                if (!inPass) {
                    inPass = true
                    aosMillis = t
                    aosAz = state.azimuthDeg
                    maxEl = state.elevationDeg
                    tcaMillis = t
                    anyOpticallyVisible = state.isOpticallyVisible
                } else {
                    if (state.elevationDeg > maxEl) {
                        maxEl = state.elevationDeg
                        tcaMillis = t
                    }
                    if (state.isOpticallyVisible) anyOpticallyVisible = true
                }
                lastAz = state.azimuthDeg
            } else if (inPass) {
                inPass = false
                if (maxEl >= minMaxElevationDeg) {
                    passes.add(
                        SatellitePass(
                            noradCatId = elements.noradCatId,
                            objectName = elements.objectName,
                            aosMillis = aosMillis,
                            tcaMillis = tcaMillis,
                            losMillis = t,
                            maxElevationDeg = maxEl,
                            aosAzimuthDeg = aosAz,
                            losAzimuthDeg = lastAz,
                            durationSeconds = ((t - aosMillis) / 1000L).coerceAtLeast(30L),
                            isOpticallyVisible = anyOpticallyVisible
                        )
                    )
                }
                if (passes.size >= 8) break
            }
            t += stepMs
        }
        return passes
    }

    private fun isSatelliteSunlit(
        satX: Double,
        satY: Double,
        satZ: Double,
        sunEcefKm: Triple<Double, Double, Double>
    ): Boolean {
        val sx = sunEcefKm.first
        val sy = sunEcefKm.second
        val sz = sunEcefKm.third
        val sunMag = sqrt(sx * sx + sy * sy + sz * sz).coerceAtLeast(1.0)
        val ux = sx / sunMag
        val uy = sy / sunMag
        val uz = sz / sunMag
        val dot = satX * ux + satY * uy + satZ * uz
        if (dot >= 0.0) return true
        val perpSq = (satX * satX + satY * satY + satZ * satZ) - dot * dot
        return perpSq > EARTH_RADIUS_KM * EARTH_RADIUS_KM
    }

    private fun c3(e0: Double, omega0: Double, i0: Double, aodp: Double, xnodp: Double, coef: Double, sFour: Double): Double {
        if (e0 <= 1e-4) return 0.0
        val sinio = sin(i0)
        val tsi = 1.0 / (aodp - sFour)
        return coef * tsi * XJ3 * xnodp * EARTH_RADIUS_KM * sinio / e0
    }

    private fun normalizeTwoPi(angle: Double): Double {
        var a = angle % TWO_PI
        if (a < 0.0) a += TWO_PI
        return a
    }

    private fun normalizeLonDeg(lon: Double): Double {
        var l = ((lon + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
        if (l == -180.0 && lon > 0) l = 180.0
        return l
    }

    private data class FiveDoubles(
        val a: Double,
        val b: Double,
        val c: Double,
        val d: Double,
        val e: Double
    )
}
