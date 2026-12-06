package com.example.domain.astro

object CelestialCatalog {
    val allObjects: List<CelestialObjectSpec> = listOf(
        // Star System & Moon
        CelestialObjectSpec(
            id = "sun",
            name = "Sun",
            category = CelestialCategory.STAR_SYSTEM,
            subtitle = "G2V Main-Sequence Star",
            description = "The central star of the Solar System, containing 99.86% of its total mass. Surface photosphere temperature averages 5,778 K.",
            magnitude = -26.74,
            distanceLabel = "1.00 AU (~149.6M km)",
            spectralOrType = "G2V Yellow Dwarf"
        ),
        CelestialObjectSpec(
            id = "moon",
            name = "Moon",
            category = CelestialCategory.MOON,
            subtitle = "Earth's Natural Satellite",
            description = "Tidally locked rocky satellite orbiting Earth every 27.3 days sidereal (29.53 days synodic phase cycle).",
            magnitude = -12.74,
            distanceLabel = "~384,400 km",
            spectralOrType = "Terrestrial Satellite"
        ),
        // Planets
        CelestialObjectSpec(
            id = "mercury",
            name = "Mercury",
            category = CelestialCategory.PLANET,
            subtitle = "Innermost Terrestrial Planet",
            description = "Smallest and innermost Solar System planet, completing an orbit in 88 Earth days with extreme surface temperature swings.",
            magnitude = -0.4,
            distanceLabel = "0.39 AU from Sun",
            spectralOrType = "Terrestrial Planet"
        ),
        CelestialObjectSpec(
            id = "venus",
            name = "Venus",
            category = CelestialCategory.PLANET,
            subtitle = "Second Planet • Evening/Morning Star",
            description = "Brightest planetary object in Earth's sky due to highly reflective sulfuric acid cloud decks and a dense CO2 greenhouse atmosphere.",
            magnitude = -4.1,
            distanceLabel = "0.72 AU from Sun",
            spectralOrType = "Terrestrial Planet"
        ),
        CelestialObjectSpec(
            id = "earth",
            name = "Earth",
            category = CelestialCategory.PLANET,
            subtitle = "Our Home Observation Platform",
            description = "Third planet from the Sun; reference frame for all topocentric azimuth, altitude, satellite, and atmospheric observations in Aasman360.",
            magnitude = null,
            distanceLabel = "1.00 AU from Sun",
            spectralOrType = "Oceanic Terrestrial Planet"
        ),
        CelestialObjectSpec(
            id = "mars",
            name = "Mars",
            category = CelestialCategory.PLANET,
            subtitle = "The Red Planet",
            description = "Fourth planet from the Sun, distinguished by iron-oxide regolith, Olympus Mons, Valles Marineris, and two small moons (Phobos & Deimos).",
            magnitude = -0.8,
            distanceLabel = "1.52 AU from Sun",
            spectralOrType = "Terrestrial Planet"
        ),
        CelestialObjectSpec(
            id = "jupiter",
            name = "Jupiter",
            category = CelestialCategory.PLANET,
            subtitle = "Largest Gas Giant",
            description = "Massive hydrogen-helium planet famous for banded cloud belts, the Great Red Spot, and its four Galilean moons observable with binoculars.",
            magnitude = -2.3,
            distanceLabel = "5.20 AU from Sun",
            spectralOrType = "Gas Giant"
        ),
        CelestialObjectSpec(
            id = "saturn",
            name = "Saturn",
            category = CelestialCategory.PLANET,
            subtitle = "Ringed Gas Giant",
            description = "Sixth planet from the Sun, surrounded by an expansive system of water-ice rings and 146+ known moons including Titan.",
            magnitude = 0.5,
            distanceLabel = "9.54 AU from Sun",
            spectralOrType = "Gas Giant"
        ),
        CelestialObjectSpec(
            id = "uranus",
            name = "Uranus",
            category = CelestialCategory.PLANET,
            subtitle = "Tilted Ice Giant",
            description = "Seventh planet from the Sun rotating on a 97.8-degree axial tilt, composed primarily of water, ammonia, and methane ices.",
            magnitude = 5.7,
            distanceLabel = "19.19 AU from Sun",
            spectralOrType = "Ice Giant"
        ),
        CelestialObjectSpec(
            id = "neptune",
            name = "Neptune",
            category = CelestialCategory.PLANET,
            subtitle = "Outermost Major Planet",
            description = "Eighth planet from the Sun, driven by supersonic winds exceeding 2,000 km/h and orbited by retrograde moon Triton.",
            magnitude = 7.8,
            distanceLabel = "30.07 AU from Sun",
            spectralOrType = "Ice Giant"
        ),
        // Major Bright Stars (J2000 Hipparcos/Gaia coordinates)
        CelestialObjectSpec("star_sirius", "Sirius", CelestialCategory.BRIGHT_STAR, "Alpha Canis Majoris", "Brightest star in Earth's night sky, a binary pair of an A1V main-sequence star and white dwarf Sirius B.", 6.7525, -16.7161, -1.46, "8.6 ly", "A1V + DA2", "Canis Major"),
        CelestialObjectSpec("star_canopus", "Canopus", CelestialCategory.BRIGHT_STAR, "Alpha Carinae", "Second brightest star in the night sky and a bright F0 supergiant used as a spacecraft navigation reference.", 6.3992, -52.6957, -0.74, "310 ly", "A9II Supergiant", "Carina"),
        CelestialObjectSpec("star_arcturus", "Arcturus", CelestialCategory.BRIGHT_STAR, "Alpha Bootis", "Brightest star in the northern celestial hemisphere, an orange giant moving swiftly across the galactic disk.", 14.2610, 19.1824, -0.05, "36.7 ly", "K1.5III Orange Giant", "Bootes"),
        CelestialObjectSpec("star_vega", "Vega", CelestialCategory.BRIGHT_STAR, "Alpha Lyrae", "Zero-point photometric reference star in Lyra, surrounded by a dusty debris disk.", 18.6156, 38.7837, 0.03, "25.0 ly", "A0Va", "Lyra"),
        CelestialObjectSpec("star_capella", "Capella", CelestialCategory.BRIGHT_STAR, "Alpha Aurigae", "Quadruple star system dominated by two golden G-type giant stars.", 5.2782, 45.9980, 0.08, "42.9 ly", "G8III + G0III", "Auriga"),
        CelestialObjectSpec("star_rigel", "Rigel", CelestialCategory.BRIGHT_STAR, "Beta Orionis", "Luminous blue-white supergiant marking Orion's foot, shining ~120,000 times brighter than the Sun.", 5.2423, -8.2016, 0.13, "863 ly", "B8Ia Blue Supergiant", "Orion"),
        CelestialObjectSpec("star_procyon", "Procyon", CelestialCategory.BRIGHT_STAR, "Alpha Canis Minoris", "Nearby bright F5 star paired with a faint white dwarf companion.", 7.6550, 5.2250, 0.34, "11.5 ly", "F5IV-V", "Canis Minor"),
        CelestialObjectSpec("star_betelgeuse", "Betelgeuse", CelestialCategory.BRIGHT_STAR, "Alpha Orionis", "Semi-regular variable red supergiant at Orion's shoulder, nearing the late stages of stellar evolution.", 5.9195, 7.4071, 0.42, "548 ly", "M1-M2 Red Supergiant", "Orion"),
        CelestialObjectSpec("star_altair", "Altair", CelestialCategory.BRIGHT_STAR, "Alpha Aquilae", "Rapidly spinning A7 star flattened at the poles, forming the Summer Triangle with Vega and Deneb.", 19.8464, 8.8683, 0.76, "16.7 ly", "A7V", "Aquila"),
        CelestialObjectSpec("star_aldebaran", "Aldebaran", CelestialCategory.BRIGHT_STAR, "Alpha Tauri", "Orange giant star appearing in front of the Hyades open star cluster.", 4.5987, 16.5093, 0.86, "65.3 ly", "K5III Orange Giant", "Taurus"),
        CelestialObjectSpec("star_antares", "Antares", CelestialCategory.BRIGHT_STAR, "Alpha Scorpii", "Vast red supergiant at the heart of Scorpius whose ruddy hue rivals Mars.", 16.4901, -26.4320, 0.96, "550 ly", "M1.5Iab Red Supergiant", "Scorpius"),
        CelestialObjectSpec("star_spica", "Spica", CelestialCategory.BRIGHT_STAR, "Alpha Virginis", "Close spectroscopic binary of two hot blue B-type stars orbiting every 4 days.", 13.4199, -11.1613, 0.97, "250 ly", "B1III-IV", "Virgo"),
        CelestialObjectSpec("star_pollux", "Pollux", CelestialCategory.BRIGHT_STAR, "Beta Geminorum", "Brightest star in Gemini and an orange giant hosting an extrasolar planet.", 7.7553, 28.0262, 1.14, "33.8 ly", "K0III", "Gemini"),
        CelestialObjectSpec("star_fomalhaut", "Fomalhaut", CelestialCategory.BRIGHT_STAR, "Alpha Piscis Austrini", "Young A3 star surrounded by a prominent icy debris ring.", 22.9608, -29.6222, 1.16, "25.1 ly", "A3V", "Piscis Austrinus"),
        CelestialObjectSpec("star_deneb", "Deneb", CelestialCategory.BRIGHT_STAR, "Alpha Cygni", "Extremely luminous white supergiant marking the tail of Cygnus the Swan.", 20.6905, 45.2803, 1.25, "~2,615 ly", "A2Ia Supergiant", "Cygnus"),
        CelestialObjectSpec("star_regulus", "Regulus", CelestialCategory.BRIGHT_STAR, "Alpha Leonis", "Quadruple star system sitting nearly directly on the ecliptic plane in Leo.", 10.1395, 11.9672, 1.35, "79.3 ly", "B8IVn", "Leo"),
        CelestialObjectSpec("star_polaris", "Polaris", CelestialCategory.BRIGHT_STAR, "Alpha Ursae Minoris", "Current northern pole star within 0.7 degrees of the north celestial pole, a Cepheid variable supergiant.", 2.5303, 89.2641, 1.98, "433 ly", "F7Ib Cepheid", "Ursa Minor"),
        CelestialObjectSpec("star_bellatrix", "Bellatrix", CelestialCategory.BRIGHT_STAR, "Gamma Orionis", "Hot blue giant forming Orion's western shoulder.", 5.4189, 6.3497, 1.64, "250 ly", "B2III", "Orion"),
        CelestialObjectSpec("star_alnilam", "Alnilam", CelestialCategory.BRIGHT_STAR, "Epsilon Orionis", "Center star of Orion's Belt, a superluminous B0 supergiant.", 5.6036, -1.2019, 1.69, "1,340 ly", "B0Ia", "Orion"),
        CelestialObjectSpec("star_mintaka", "Mintaka", CelestialCategory.BRIGHT_STAR, "Delta Orionis", "Western star of Orion's Belt situated almost directly on the celestial equator.", 5.5334, -0.2991, 2.23, "1,200 ly", "O9.5II", "Orion"),
        CelestialObjectSpec("star_alnitak", "Alnitak", CelestialCategory.BRIGHT_STAR, "Zeta Orionis", "Eastern star of Orion's Belt near the Horsehead and Flame nebulae.", 5.6793, -1.9426, 1.77, "1,260 ly", "O9.7Ib", "Orion"),
        CelestialObjectSpec("star_saiph", "Saiph", CelestialCategory.BRIGHT_STAR, "Kappa Orionis", "Blue supergiant marking Orion's southeastern knee.", 5.7959, -9.6696, 2.09, "650 ly", "B0.5Ia", "Orion"),
        CelestialObjectSpec("star_dubhe", "Dubhe", CelestialCategory.BRIGHT_STAR, "Alpha Ursae Majoris", "Northern pointer star of the Big Dipper bowl.", 11.0621, 61.7510, 1.79, "123 ly", "K0III", "Ursa Major"),
        CelestialObjectSpec("star_merak", "Merak", CelestialCategory.BRIGHT_STAR, "Beta Ursae Majoris", "Southern pointer star of the Big Dipper bowl aligned toward Polaris.", 11.0307, 56.3824, 2.37, "79.7 ly", "A1IVps", "Ursa Major"),
        CelestialObjectSpec("star_phecda", "Phecda", CelestialCategory.BRIGHT_STAR, "Gamma Ursae Majoris", "Lower-left bowl star of the Big Dipper.", 11.8972, 53.6948, 2.44, "83.2 ly", "A0Ve", "Ursa Major"),
        CelestialObjectSpec("star_megrez", "Megrez", CelestialCategory.BRIGHT_STAR, "Delta Ursae Majoris", "Connecting star between the Big Dipper's bowl and handle.", 12.2570, 57.0326, 3.31, "80.5 ly", "A3V", "Ursa Major"),
        CelestialObjectSpec("star_alioth", "Alioth", CelestialCategory.BRIGHT_STAR, "Epsilon Ursae Majoris", "Brightest star in Ursa Major, first star in the Big Dipper handle.", 12.9005, 55.9598, 1.77, "82.6 ly", "A1III-IVp", "Ursa Major"),
        CelestialObjectSpec("star_mizar", "Mizar", CelestialCategory.BRIGHT_STAR, "Zeta Ursae Majoris", "Famous quadruple star system forming a visual double with Alcor.", 13.3988, 54.9254, 2.23, "82.9 ly", "A2Vp", "Ursa Major"),
        CelestialObjectSpec("star_alkaid", "Alkaid", CelestialCategory.BRIGHT_STAR, "Eta Ursae Majoris", "End star of the Big Dipper handle.", 13.7923, 49.3133, 1.86, "104 ly", "B3V", "Ursa Major"),
        CelestialObjectSpec("star_caph", "Caph", CelestialCategory.BRIGHT_STAR, "Beta Cassiopeiae", "Delta Scuti variable star on the western edge of Cassiopeia's W.", 0.1529, 59.1498, 2.28, "54.7 ly", "F2III", "Cassiopeia"),
        CelestialObjectSpec("star_schedar", "Schedar", CelestialCategory.BRIGHT_STAR, "Alpha Cassiopeiae", "Orange giant star forming the brightest vertex of Cassiopeia.", 0.6751, 56.5373, 2.24, "228 ly", "K0IIIa", "Cassiopeia"),
        CelestialObjectSpec("star_gamma_cas", "Navi", CelestialCategory.BRIGHT_STAR, "Gamma Cassiopeiae", "Rapidly rotating Be eruptive star at the center of Cassiopeia's W.", 0.9451, 60.7167, 2.47, "550 ly", "B0.5IVe", "Cassiopeia"),
        CelestialObjectSpec("star_ruchbah", "Ruchbah", CelestialCategory.BRIGHT_STAR, "Delta Cassiopeiae", "Eclipsing binary star in Cassiopeia.", 1.4303, 60.2353, 2.68, "99.4 ly", "A5IV", "Cassiopeia"),
        CelestialObjectSpec("star_segin", "Segin", CelestialCategory.BRIGHT_STAR, "Epsilon Cassiopeiae", "Blue-white giant marking the eastern tip of Cassiopeia.", 1.9066, 63.6701, 3.37, "410 ly", "B3III", "Cassiopeia"),
        // Deep-Sky Objects: Galaxies, Nebulae, Star Clusters
        CelestialObjectSpec("dso_m31", "Andromeda Galaxy (M31)", CelestialCategory.DEEP_SKY, "Spiral Galaxy", "Nearest major spiral galaxy to the Milky Way, visible to the unaided eye under dark skies.", 0.7123, 41.2687, 3.44, "2.537M ly", "SA(s)b Spiral Galaxy", "Andromeda"),
        CelestialObjectSpec("dso_m42", "Orion Nebula (M42)", CelestialCategory.DEEP_SKY, "Diffuse Emission Nebula", "Closest massive star-forming region to Earth, illuminated by the young Trapezium OB cluster.", 5.5881, -5.3911, 4.0, "1,344 ly", "H II Emission Nebula", "Orion"),
        CelestialObjectSpec("dso_m45", "Pleiades (M45)", CelestialCategory.DEEP_SKY, "Open Star Cluster", "The Seven Sisters — a prominent young open cluster wrapped in faint blue reflection nebulosity.", 3.7900, 24.1167, 1.6, "444 ly", "Open Star Cluster", "Taurus"),
        CelestialObjectSpec("dso_m13", "Hercules Cluster (M13)", CelestialCategory.DEEP_SKY, "Globular Cluster", "Dense spherical cluster containing over 300,000 ancient stars.", 16.6950, 36.4614, 5.8, "22,200 ly", "Globular Cluster", "Hercules"),
        CelestialObjectSpec("dso_m57", "Ring Nebula (M57)", CelestialCategory.DEEP_SKY, "Planetary Nebula", "Glowing shell of ionized gas expelled by an aging sun-like star.", 18.8931, 33.0292, 8.8, "2,570 ly", "Planetary Nebula", "Lyra"),
        CelestialObjectSpec("dso_m1", "Crab Nebula (M1)", CelestialCategory.DEEP_SKY, "Supernova Remnant", "Expanding pulsar wind nebula from the bright supernova observed in 1054 CE.", 5.5755, 22.0145, 8.4, "6,500 ly", "Supernova Remnant", "Taurus"),
        CelestialObjectSpec("dso_m51", "Whirlpool Galaxy (M51)", CelestialCategory.DEEP_SKY, "Grand-Design Spiral Galaxy", "Face-on spiral galaxy interacting gravitationally with companion NGC 5195.", 13.4979, 47.1953, 8.4, "31M ly", "SA(s)bc Spiral Galaxy", "Canes Venatici"),
        CelestialObjectSpec("dso_m8", "Lagoon Nebula (M8)", CelestialCategory.DEEP_SKY, "Giant Interstellar Cloud", "Bright H II emission nebula and open cluster toward the Sagittarius Milky Way core.", 18.0603, -24.3867, 6.0, "4,100 ly", "Emission Nebula", "Sagittarius"),
        CelestialObjectSpec("dso_m33", "Triangulum Galaxy (M33)", CelestialCategory.DEEP_SKY, "Spiral Galaxy", "Third-largest member of the Local Group after Andromeda and the Milky Way.", 1.5642, 30.6602, 5.72, "2.73M ly", "SA(s)cd Spiral Galaxy", "Triangulum"),
        CelestialObjectSpec("dso_m27", "Dumbbell Nebula (M27)", CelestialCategory.DEEP_SKY, "Planetary Nebula", "Bright, large planetary nebula in Vulpecula formed by an expanding stellar envelope.", 19.9934, 22.7212, 7.5, "1,360 ly", "Planetary Nebula", "Vulpecula")
    )

    val constellations: List<ConstellationDef> = listOf(
        ConstellationDef(
            id = "orion",
            name = "Orion",
            starPairs = listOf(
                "star_betelgeuse" to "star_bellatrix",
                "star_betelgeuse" to "star_alnitak",
                "star_bellatrix" to "star_mintaka",
                "star_mintaka" to "star_alnilam",
                "star_alnilam" to "star_alnitak",
                "star_mintaka" to "star_rigel",
                "star_alnitak" to "star_saiph",
                "star_rigel" to "star_saiph"
            )
        ),
        ConstellationDef(
            id = "ursa_major",
            name = "Ursa Major (Big Dipper)",
            starPairs = listOf(
                "star_dubhe" to "star_merak",
                "star_merak" to "star_phecda",
                "star_phecda" to "star_megrez",
                "star_megrez" to "star_dubhe",
                "star_megrez" to "star_alioth",
                "star_alioth" to "star_mizar",
                "star_mizar" to "star_alkaid"
            )
        ),
        ConstellationDef(
            id = "cassiopeia",
            name = "Cassiopeia",
            starPairs = listOf(
                "star_caph" to "star_schedar",
                "star_schedar" to "star_gamma_cas",
                "star_gamma_cas" to "star_ruchbah",
                "star_ruchbah" to "star_segin"
            )
        ),
        ConstellationDef(
            id = "summer_triangle",
            name = "Summer Triangle",
            starPairs = listOf(
                "star_vega" to "star_deneb",
                "star_deneb" to "star_altair",
                "star_altair" to "star_vega"
            )
        )
    )
}
