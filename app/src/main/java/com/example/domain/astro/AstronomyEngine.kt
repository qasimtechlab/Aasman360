package com.example.domain.astro

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class CelestialCategory {
    STAR_SYSTEM,
    MOON,
    PLANET,
    BRIGHT_STAR,
    DEEP_SKY
}

data class CelestialObjectSpec(
    val id: String,
    val name: String,
    val category: CelestialCategory,
    val subtitle: String,
    val description: String,
    val raHoursJ2000: Double? = null,
    val decDegJ2000: Double? = null,
    val magnitude: Double? = null,
    val distanceLabel: String,
    val spectralOrType: String,
    val constellation: String? = null
)

data class ConstellationDef(
    val id: String,
    val name: String,
    val starPairs: List<Pair<String, String>>
)

data class HorizontalCoordinates(
    val azimuthDeg: Double,
    val altitudeDeg: Double,
    val raHours: Double,
    val decDeg: Double,
    val isVisibleAboveHorizon: Boolean
)

data class MoonPhaseInfo(
    val phaseFraction: Double,
    val illuminationPercent: Double,
    val ageDays: Double,
    val phaseName: String
)

data class ComputedCelestialBody(
    val spec: CelestialObjectSpec,
    val horizontal: HorizontalCoordinates,
    val magnitude: Double?,
    val riseTimeMillis: Long?,
    val setTimeMillis: Long?,
    val distanceFromEarthAu: Double? = null,
    val moonPhaseInfo: MoonPhaseInfo? = null
)

/**
 * Pure-Kotlin Astronomical Ephemeris Engine (Jean Meeus / Standish JPL Keplerian Elements).
 * Computes real-time horizontal coordinates, rise/set times, solar sub-point, and Moon phase.
 */
object AstronomyEngine {
    private const val DEG_TO_RAD = PI / 180.0
    private const val RAD_TO_DEG = 180.0 / PI

    fun julianDate(millis: Long): Double = millis / 86_400_000.0 + 2440587.5

    fun julianCenturiesSinceJ2000(jd: Double): Double = (jd - 2451545.0) / 36525.0

    fun localSiderealTimeDeg(millis: Long, longitudeDeg: Double): Double {
        val jd = julianDate(millis)
        val t = julianCenturiesSinceJ2000(jd)
        var gmst = 280.46061837 + 360.98564736629 * (jd - 2451545.0) +
            0.000387933 * t * t - (t * t * t) / 38710000.0
        gmst = normalizeDeg(gmst)
        return normalizeDeg(gmst + longitudeDeg)
    }

    fun equatorialToHorizontal(
        raHours: Double,
        decDeg: Double,
        millis: Long,
        latDeg: Double,
        lonDeg: Double
    ): HorizontalCoordinates {
        val lstDeg = localSiderealTimeDeg(millis, lonDeg)
        val raDeg = raHours * 15.0
        val haRad = normalizeDeg(lstDeg - raDeg) * DEG_TO_RAD
        val decRad = decDeg * DEG_TO_RAD
        val latRad = latDeg * DEG_TO_RAD

        val sinAlt = sin(decRad) * sin(latRad) + cos(decRad) * cos(latRad) * cos(haRad)
        val rawAltDeg = asin(sinAlt.coerceIn(-1.0, 1.0)) * RAD_TO_DEG

        // Bennett atmospheric refraction near horizon
        val refractedAltDeg = if (rawAltDeg > -1.0) {
            val rArcMin = 1.02 / tan((rawAltDeg + 10.3 / (rawAltDeg + 5.11)) * DEG_TO_RAD)
            rawAltDeg + rArcMin / 60.0
        } else {
            rawAltDeg
        }

        val y = -sin(haRad) * cos(decRad)
        val x = sin(decRad) * cos(latRad) - cos(decRad) * sin(latRad) * cos(haRad)
        val azDeg = normalizeDeg(atan2(y, x) * RAD_TO_DEG)

        return HorizontalCoordinates(
            azimuthDeg = azDeg,
            altitudeDeg = refractedAltDeg,
            raHours = normalizeHours(raHours),
            decDeg = decDeg,
            isVisibleAboveHorizon = refractedAltDeg > 0.0
        )
    }

    fun sunEquatorial(millis: Long): Triple<Double, Double, Double> {
        val jd = julianDate(millis)
        val d = jd - 2451545.0
        val g = normalizeDeg(357.529 + 0.98560028 * d) * DEG_TO_RAD
        val q = normalizeDeg(280.459 + 0.98564736 * d)
        val l = normalizeDeg(q + 1.915 * sin(g) + 0.020 * sin(2.0 * g)) * DEG_TO_RAD
        val e = (23.439 - 0.00000036 * d) * DEG_TO_RAD

        val raRad = atan2(cos(e) * sin(l), cos(l))
        val decRad = asin(sin(e) * sin(l))
        val distAu = 1.00014 - 0.01671 * cos(g) - 0.00014 * cos(2.0 * g)

        return Triple(normalizeHours(raRad * RAD_TO_DEG / 15.0), decRad * RAD_TO_DEG, distAu)
    }

    fun sunHorizontal(millis: Long, latDeg: Double, lonDeg: Double): HorizontalCoordinates {
        val (raH, decD, _) = sunEquatorial(millis)
        return equatorialToHorizontal(raH, decD, millis, latDeg, lonDeg)
    }

    fun sunSubSolarLatLon(millis: Long): Pair<Double, Double> {
        val (raH, decD, _) = sunEquatorial(millis)
        val gmstDeg = localSiderealTimeDeg(millis, 0.0)
        var lon = normalizeDeg(raH * 15.0 - gmstDeg)
        if (lon > 180.0) lon -= 360.0
        return decD to lon
    }

    fun sunPositionEcefKm(millis: Long): Triple<Double, Double, Double> {
        val (lat, lon) = sunSubSolarLatLon(millis)
        val r = 149_597_870.7
        val latR = lat * DEG_TO_RAD
        val lonR = lon * DEG_TO_RAD
        return Triple(
            r * cos(latR) * cos(lonR),
            r * cos(latR) * sin(lonR),
            r * sin(latR)
        )
    }

    fun moonEquatorialAndPhase(millis: Long): Pair<Triple<Double, Double, Double>, MoonPhaseInfo> {
        val jd = julianDate(millis)
        val d = jd - 2451545.0
        val t = d / 36525.0

        val l0 = normalizeDeg(218.316 + 13.176396 * d)
        val m = normalizeDeg(134.963 + 13.064993 * d) * DEG_TO_RAD
        val f = normalizeDeg(93.272 + 13.229350 * d) * DEG_TO_RAD

        val lonDeg = l0 + 6.289 * sin(m)
        val latDeg = 5.128 * sin(f)
        val distKm = 385001.0 - 20905.0 * cos(m)

        val eclLon = lonDeg * DEG_TO_RAD
        val eclLat = latDeg * DEG_TO_RAD
        val obliq = (23.4393 - 0.0130 * t) * DEG_TO_RAD

        val x = cos(eclLat) * cos(eclLon)
        val y = cos(obliq) * cos(eclLat) * sin(eclLon) - sin(obliq) * sin(eclLat)
        val z = sin(obliq) * cos(eclLat) * sin(eclLon) + cos(obliq) * sin(eclLat)

        val raH = normalizeHours(atan2(y, x) * RAD_TO_DEG / 15.0)
        val decD = asin(z.coerceIn(-1.0, 1.0)) * RAD_TO_DEG

        // Synodic lunar phase calculation
        val sunL = normalizeDeg(280.459 + 0.98564736 * d)
        val sunG = normalizeDeg(357.529 + 0.98560028 * d) * DEG_TO_RAD
        val sunTrueLon = normalizeDeg(sunL + 1.915 * sin(sunG) + 0.020 * sin(2.0 * sunG))
        val elongationDeg = normalizeDeg(lonDeg - sunTrueLon)
        val phaseFraction = elongationDeg / 360.0
        val illumination = 0.5 * (1.0 - cos(elongationDeg * DEG_TO_RAD)) * 100.0
        val synodicMonth = 29.53058867
        val ageDays = phaseFraction * synodicMonth

        val phaseName = when {
            ageDays < 1.85 || ageDays > 27.68 -> "New Moon"
            ageDays < 5.54 -> "Waxing Crescent"
            ageDays < 9.23 -> "First Quarter"
            ageDays < 12.92 -> "Waxing Gibbous"
            ageDays < 16.61 -> "Full Moon"
            ageDays < 20.30 -> "Waning Gibbous"
            ageDays < 23.99 -> "Last Quarter"
            else -> "Waning Crescent"
        }

        return Triple(raH, decD, distKm / 149_597_870.7) to MoonPhaseInfo(
            phaseFraction = phaseFraction,
            illuminationPercent = illumination,
            ageDays = ageDays,
            phaseName = phaseName
        )
    }

    private data class PlanetOrbitalElements(
        val a0: Double, val aDot: Double,
        val e0: Double, val eDot: Double,
        val i0: Double, val iDot: Double,
        val l0: Double, val lDot: Double,
        val wBar0: Double, val wBarDot: Double,
        val omega0: Double, val omegaDot: Double,
        val baseMag: Double
    )

    private val planetElementsMap = mapOf(
        "earth" to PlanetOrbitalElements(
            1.00000261, 0.00000562, 0.01671123, -0.00004392,
            -0.00001531, -0.01294668, 100.46457166, 35999.37244981,
            102.93768193, 0.32327364, 0.0, 0.0, -3.86
        ),
        "mercury" to PlanetOrbitalElements(
            0.38709927, 0.00000037, 0.20563593, 0.00001906,
            7.00497902, -0.00594749, 252.25032350, 149472.67411175,
            77.45779628, 0.16047689, 48.33076593, -0.12534081, -0.42
        ),
        "venus" to PlanetOrbitalElements(
            0.72333566, 0.00000390, 0.00677672, -0.00004107,
            3.39467605, -0.00078890, 181.97909950, 58517.81538729,
            131.60246718, 0.00268329, 76.67984255, -0.27769418, -4.40
        ),
        "mars" to PlanetOrbitalElements(
            1.52371034, 0.00001847, 0.09339410, 0.00007882,
            1.84969142, -0.00813131, -4.55343205, 19140.30268499,
            -23.94362959, 0.44441088, 49.55953891, -0.29257343, -1.52
        ),
        "jupiter" to PlanetOrbitalElements(
            5.20288700, -0.00011607, 0.04838624, -0.00013253,
            1.30439695, -0.00183714, 34.39644051, 3034.74612775,
            14.72847983, 0.21252668, 100.47390909, 0.20469106, -9.40
        ),
        "saturn" to PlanetOrbitalElements(
            9.53667594, -0.00125060, 0.05386179, -0.00050991,
            2.48599187, 0.00193609, 49.95424423, 1222.49362201,
            92.59887831, -0.41897216, 113.66242448, -0.28867794, -8.88
        ),
        "uranus" to PlanetOrbitalElements(
            19.18916464, -0.00196176, 0.04725744, -0.00004397,
            0.77263783, -0.00242939, 313.23810451, 428.48202785,
            170.95427630, 0.40805281, 74.01692503, 0.04240589, -7.19
        ),
        "neptune" to PlanetOrbitalElements(
            30.06992276, 0.00026291, 0.00859048, 0.00005105,
            1.77004347, 0.00035372, -55.12002969, 218.45945325,
            44.96476227, -0.32241464, 131.78422574, -0.00508664, -6.87
        )
    )

    private fun heliocentricEclipticJ2000(el: PlanetOrbitalElements, t: Double): Triple<Double, Double, Double> {
        val a = el.a0 + el.aDot * t
        val e = el.e0 + el.eDot * t
        val i = (el.i0 + el.iDot * t) * DEG_TO_RAD
        val l = el.l0 + el.lDot * t
        val wBar = el.wBar0 + el.wBarDot * t
        val omega = (el.omega0 + el.omegaDot * t) * DEG_TO_RAD
        val w = (wBar - (el.omega0 + el.omegaDot * t)) * DEG_TO_RAD
        val mDeg = ((l - wBar) % 360.0 + 360.0) % 360.0
        val m = (if (mDeg > 180.0) mDeg - 360.0 else mDeg) * DEG_TO_RAD

        var E = m + e * sin(m)
        for (iter in 0 until 8) {
            val dE = (m - (E - e * sin(E))) / (1.0 - e * cos(E))
            E += dE
            if (abs(dE) < 1e-8) break
        }

        val xOrb = a * (cos(E) - e)
        val yOrb = a * sqrt(1.0 - e * e) * sin(E)

        val cosW = cos(w); val sinW = sin(w)
        val cosO = cos(omega); val sinO = sin(omega)
        val cosI = cos(i); val sinI = sin(i)

        val xEcl = (cosW * cosO - sinW * sinO * cosI) * xOrb + (-sinW * cosO - cosW * sinO * cosI) * yOrb
        val yEcl = (cosW * sinO + sinW * cosO * cosI) * xOrb + (-sinW * sinO + cosW * cosO * cosI) * yOrb
        val zEcl = (sinW * sinI) * xOrb + (cosW * sinI) * yOrb
        return Triple(xEcl, yEcl, zEcl)
    }

    fun planetEquatorial(planetId: String, millis: Long): Triple<Double, Double, Double> {
        val jd = julianDate(millis)
        val t = julianCenturiesSinceJ2000(jd)
        val earth = heliocentricEclipticJ2000(planetElementsMap.getValue("earth"), t)
        val target = planetElementsMap[planetId.lowercase()] ?: return Triple(0.0, 0.0, 1.0)
        val p = heliocentricEclipticJ2000(target, t)

        val dx = p.first - earth.first
        val dy = p.second - earth.second
        val dz = p.third - earth.third
        val distAu = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-5)

        val obliq = (23.439291 - 0.013004 * t) * DEG_TO_RAD
        val xEq = dx
        val yEq = dy * cos(obliq) - dz * sin(obliq)
        val zEq = dy * sin(obliq) + dz * cos(obliq)

        val raH = normalizeHours(atan2(yEq, xEq) * RAD_TO_DEG / 15.0)
        val decD = asin((zEq / distAu).coerceIn(-1.0, 1.0)) * RAD_TO_DEG
        return Triple(raH, decD, distAu)
    }

    fun computeAllCelestialBodies(
        millis: Long,
        latDeg: Double,
        lonDeg: Double
    ): List<ComputedCelestialBody> {
        val results = mutableListOf<ComputedCelestialBody>()
        for (spec in CelestialCatalog.allObjects) {
            when (spec.id) {
                "sun" -> {
                    val (raH, decD, distAu) = sunEquatorial(millis)
                    val horiz = equatorialToHorizontal(raH, decD, millis, latDeg, lonDeg)
                    val (rise, set) = estimateRiseSet(millis, latDeg, lonDeg) { sunEquatorial(it).let { s -> s.first to s.second } }
                    results.add(ComputedCelestialBody(spec, horiz, -26.74, rise, set, distAu))
                }
                "moon" -> {
                    val (eq, phase) = moonEquatorialAndPhase(millis)
                    val horiz = equatorialToHorizontal(eq.first, eq.second, millis, latDeg, lonDeg)
                    val (rise, set) = estimateRiseSet(millis, latDeg, lonDeg) {
                        val m = moonEquatorialAndPhase(it).first
                        m.first to m.second
                    }
                    val approxMag = -12.7 + 2.5 * kotlin.math.log10(100.0 / phase.illuminationPercent.coerceAtLeast(1.0))
                    results.add(ComputedCelestialBody(spec, horiz, approxMag, rise, set, eq.third, phase))
                }
                "earth" -> {
                    results.add(
                        ComputedCelestialBody(
                            spec = spec,
                            horizontal = HorizontalCoordinates(0.0, -90.0, 0.0, 0.0, false),
                            magnitude = null,
                            riseTimeMillis = null,
                            setTimeMillis = null,
                            distanceFromEarthAu = 0.0
                        )
                    )
                }
                in planetElementsMap.keys -> {
                    val (raH, decD, distAu) = planetEquatorial(spec.id, millis)
                    val horiz = equatorialToHorizontal(raH, decD, millis, latDeg, lonDeg)
                    val (rise, set) = estimateRiseSet(millis, latDeg, lonDeg) {
                        val pe = planetEquatorial(spec.id, it)
                        pe.first to pe.second
                    }
                    results.add(ComputedCelestialBody(spec, horiz, spec.magnitude, rise, set, distAu))
                }
                else -> {
                    val raH = spec.raHoursJ2000 ?: 0.0
                    val decD = spec.decDegJ2000 ?: 0.0
                    val horiz = equatorialToHorizontal(raH, decD, millis, latDeg, lonDeg)
                    val (rise, set) = estimateRiseSet(millis, latDeg, lonDeg) { raH to decD }
                    results.add(ComputedCelestialBody(spec, horiz, spec.magnitude, rise, set, null))
                }
            }
        }
        return results
    }

    private fun estimateRiseSet(
        refMillis: Long,
        latDeg: Double,
        lonDeg: Double,
        raDecProvider: (Long) -> Pair<Double, Double>
    ): Pair<Long?, Long?> {
        // Scan 24 hours centered around local day in 20-min steps, refining zero crossings
        val dayStart = refMillis - (refMillis % 86_400_000L)
        var rise: Long? = null
        var set: Long? = null
        val stepMs = 20 * 60_000L
        var prevAlt: Double? = null
        var t = dayStart
        while (t <= dayStart + 86_400_000L) {
            val (ra, dec) = raDecProvider(t)
            val alt = equatorialToHorizontal(ra, dec, t, latDeg, lonDeg).altitudeDeg
            if (prevAlt != null) {
                if (prevAlt <= 0.0 && alt > 0.0 && rise == null) {
                    val frac = (-prevAlt) / (alt - prevAlt)
                    rise = t - stepMs + (frac * stepMs).toLong()
                } else if (prevAlt >= 0.0 && alt < 0.0 && set == null) {
                    val frac = prevAlt / (prevAlt - alt)
                    set = t - stepMs + (frac * stepMs).toLong()
                }
            }
            prevAlt = alt
            t += stepMs
        }
        return rise to set
    }

    private fun normalizeDeg(deg: Double): Double {
        var d = deg % 360.0
        if (d < 0.0) d += 360.0
        return d
    }

    private fun normalizeHours(hours: Double): Double {
        var h = hours % 24.0
        if (h < 0.0) h += 24.0
        return h
    }
}
