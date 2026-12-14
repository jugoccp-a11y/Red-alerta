package com.example.data

import java.text.Normalizer

data class BarrioOption(
    val id: String,
    val name: String,
    val municipality: String,
    val lat: Double,
    val lng: Double
)

data class EmergencyContactItem(
    val title: String,
    val subtitle: String,
    val phone: String,
    val category: String
)

data class MunicipalityData(
    val name: String,
    val officialDomain: String,
    val portalUrl: String,
    val barrios: List<BarrioOption>,
    val localDirectory: List<EmergencyContactItem>
)

object BuenosAiresCatalog {

    val nationalEmergencies = listOf(
        EmergencyContactItem("Policía", "Emergencias policiales 24 hs", "911", "Urgente"),
        EmergencyContactItem("Bomberos", "Incendios y rescates", "100", "Urgente"),
        EmergencyContactItem("SAME", "Emergencias médicas y ambulancia", "107", "Urgente"),
        EmergencyContactItem("Defensa Civil", "Temporal, árboles caídos y riesgos", "103", "Municipal"),
        EmergencyContactItem("Línea 144", "Asistencia por violencia de género", "144", "Asistencia")
    )

    val municipalities: List<MunicipalityData> = listOf(
        MunicipalityData(
            name = "Moreno",
            officialDomain = "moreno.gob.ar",
            portalUrl = "https://www.moreno.gob.ar/",
            barrios = listOf(
                BarrioOption("moreno_la_reja", "La Reja", "Moreno", -34.6365, -58.8267),
                BarrioOption("moreno_bicentenario", "Bicentenario", "Moreno", -34.6148, -58.8095),
                BarrioOption("moreno_paso_del_rey", "Paso del Rey", "Moreno", -34.6562, -58.7618),
                BarrioOption("moreno_centro", "Moreno Centro", "Moreno", -34.6487, -58.7914),
                BarrioOption("moreno_francisco_alvarez", "Francisco Álvarez", "Moreno", -34.6226, -58.8672),
                BarrioOption("moreno_cuartel_v", "Cuartel V", "Moreno", -34.5685, -58.8072),
                BarrioOption("moreno_las_catonas", "Las Catonas", "Moreno", -34.6122, -58.7798),
                BarrioOption("moreno_trujui", "Trujui", "Moreno", -34.5964, -58.7580)
            ),
            localDirectory = listOf(
                EmergencyContactItem("Comisaría 7ª La Reja", "Seguridad jurisdiccional La Reja", "02374621100", "Comisaría"),
                EmergencyContactItem("Centro de Monitoreo Moreno", "Patrulla Urbana Municipal", "08002221122", "Municipio"),
                EmergencyContactItem("Bomberos Voluntarios Moreno", "Cuartel Central y Destacamento La Reja", "02374620022", "Bomberos"),
                EmergencyContactItem("Hospital Mariano y Luciano de la Vega", "Guardia de emergencias", "02374635000", "Hospital")
            )
        ),
        MunicipalityData(
            name = "General Rodríguez",
            officialDomain = "generalrodriguez.gob.ar",
            portalUrl = "https://www.generalrodriguez.gob.ar/",
            barrios = listOf(
                BarrioOption("general_rodriguez_centro", "General Rodríguez Centro", "General Rodríguez", -34.6079, -58.9522),
                BarrioOption("general_rodriguez_las_malvinas", "Las Malvinas", "General Rodríguez", -34.6215, -58.9218),
                BarrioOption("general_rodriguez_agua_de_oro", "Agua de Oro", "General Rodríguez", -34.6124, -58.9102),
                BarrioOption("general_rodriguez_parque_irigoyen", "Parque Irigoyen", "General Rodríguez", -34.6020, -58.9690),
                BarrioOption("general_rodriguez_altos_del_oeste", "Altos del Oeste", "General Rodríguez", -34.6261, -58.9722)
            ),
            localDirectory = listOf(
                EmergencyContactItem("COM General Rodríguez", "Centro de Operaciones Municipal (24 hs)", "08006661907", "Municipio"),
                EmergencyContactItem("Comisaría 1ª General Rodríguez", "Guardia policial central", "02374840013", "Comisaría"),
                EmergencyContactItem("Bomberos Voluntarios Gral. Rodríguez", "Incendios y rescates", "02374842222", "Bomberos"),
                EmergencyContactItem("Hospital Vicente López y Planes", "Guardia general de emergencias", "02374840024", "Hospital")
            )
        ),
        MunicipalityData(
            name = "Luján",
            officialDomain = "lujan.gob.ar",
            portalUrl = "https://www.lujan.gob.ar/",
            barrios = listOf(
                BarrioOption("lujan_centro", "Luján Centro", "Luján", -34.5703, -59.1050),
                BarrioOption("lujan_jauregui", "Jáuregui", "Luján", -34.6025, -59.1802),
                BarrioOption("lujan_open_door", "Open Door", "Luján", -34.4961, -59.0762)
            ),
            localDirectory = listOf(
                EmergencyContactItem("COM Luján", "Protección Ciudadana Municipal", "02323435722", "Municipio"),
                EmergencyContactItem("Comisaría Luján 1ª", "Seguridad jurisdiccional", "02323420101", "Comisaría"),
                EmergencyContactItem("Bomberos Voluntarios de Luján", "Cuartel central", "02323420222", "Bomberos"),
                EmergencyContactItem("Hospital Zonal Nuestra Señora de Luján", "Guardia médica 24 hs", "02323420411", "Hospital")
            )
        ),
        MunicipalityData(
            name = "Merlo",
            officialDomain = "merlo.gob.ar",
            portalUrl = "https://www.merlo.gob.ar/",
            barrios = listOf(
                BarrioOption("merlo_padua", "San Antonio de Padua", "Merlo", -34.6669, -58.6989),
                BarrioOption("merlo_centro", "Merlo Centro", "Merlo", -34.6656, -58.7279),
                BarrioOption("merlo_parque_san_martin", "Parque San Martín", "Merlo", -34.6873, -58.7422),
                BarrioOption("merlo_libertad", "Libertad", "Merlo", -34.6962, -58.6928)
            ),
            localDirectory = listOf(
                EmergencyContactItem("Comisaría 2ª S. A. de Padua", "Guardia policial zonal", "02204821212", "Comisaría"),
                EmergencyContactItem("Subsecretaría de Protección Ciudadana", "Alerta municipal Merlo", "02204832222", "Municipio"),
                EmergencyContactItem("Bomberos Voluntarios de Merlo", "Cuartel central", "02204822222", "Bomberos"),
                EmergencyContactItem("Hospital Eva Perón", "Guardia 24 hs", "02204820188", "Hospital")
            )
        ),
        MunicipalityData(
            name = "Morón",
            officialDomain = "moron.gob.ar",
            portalUrl = "https://www.moron.gob.ar/",
            barrios = listOf(
                BarrioOption("moron_castelar", "Castelar", "Morón", -34.6525, -58.6416),
                BarrioOption("moron_centro", "Morón Centro", "Morón", -34.6534, -58.6198),
                BarrioOption("moron_haedo", "Haedo", "Morón", -34.6442, -58.5919),
                BarrioOption("moron_palomar", "El Palomar", "Morón", -34.6075, -58.5931)
            ),
            localDirectory = listOf(
                EmergencyContactItem("Comisaría Morón 7ª Castelar", "Seguridad barrial", "01146292222", "Comisaría"),
                EmergencyContactItem("Seguridad Ciudadana Morón", "Ojos en Alerta / Monitoreo", "08006666766", "Municipio"),
                EmergencyContactItem("Bomberos Voluntarios de Morón", "Emergencias e incendios", "01146292222", "Bomberos"),
                EmergencyContactItem("Hospital Municipal de Morón", "Guardia médica", "01144896000", "Hospital")
            )
        ),
        MunicipalityData(
            name = "Ituzaingó",
            officialDomain = "miituzaingo.gov.ar",
            portalUrl = "https://www.miituzaingo.gov.ar/",
            barrios = listOf(
                BarrioOption("ituzaingo_norte", "Ituzaingó Norte", "Ituzaingó", -34.6510, -58.6725),
                BarrioOption("ituzaingo_sur", "Ituzaingó Sur", "Ituzaingó", -34.6632, -58.6675),
                BarrioOption("ituzaingo_leloir", "Parque Leloir", "Ituzaingó", -34.6305, -58.6852)
            ),
            localDirectory = listOf(
                EmergencyContactItem("Comisaría 1ª Ituzaingó", "Atención vecinal 24 hs", "01146240013", "Comisaría"),
                EmergencyContactItem("Centro de Monitoreo Ituzaingó", "Protección Ciudadana", "08003331030", "Municipio"),
                EmergencyContactItem("Bomberos Voluntarios Ituzaingó", "Cuartel local", "01146242222", "Bomberos"),
                EmergencyContactItem("Hospital del Bicentenario", "Emergencias médicas", "01144589000", "Hospital")
            )
        ),
        MunicipalityData(
            name = "La Matanza",
            officialDomain = "lamatanza.gov.ar",
            portalUrl = "https://www.lamatanza.gov.ar/",
            barrios = listOf(
                BarrioOption("matanza_ramos_mejia", "Ramos Mejía", "La Matanza", -34.6407, -58.5649),
                BarrioOption("matanza_san_justo", "San Justo", "La Matanza", -34.6788, -58.5605),
                BarrioOption("matanza_lomas_del_mirador", "Lomas del Mirador", "La Matanza", -34.6642, -58.5328)
            ),
            localDirectory = listOf(
                EmergencyContactItem("Comisaría Ramos Mejía", "Jurisdicción Norte", "01146583333", "Comisaría"),
                EmergencyContactItem("Centro Operativo La Matanza", "Protección Ciudadana", "08002227478", "Municipio"),
                EmergencyContactItem("Bomberos Voluntarios La Matanza", "Cuartel central Ramos Mejía", "01146582222", "Bomberos"),
                EmergencyContactItem("Hospital Paroissien", "Guardia de emergencias", "01144864000", "Hospital")
            )
        ),
        MunicipalityData(
            name = "Pilar",
            officialDomain = "pilar.gov.ar",
            portalUrl = "https://www.pilar.gov.ar/",
            barrios = listOf(
                BarrioOption("pilar_centro", "Pilar Centro", "Pilar", -34.4587, -58.9142),
                BarrioOption("pilar_del_viso", "Del Viso", "Pilar", -34.4552, -58.8022),
                BarrioOption("pilar_derqui", "Presidente Derqui", "Pilar", -34.4926, -58.8364)
            ),
            localDirectory = listOf(
                EmergencyContactItem("COM Pilar", "Centro de Operaciones y Alerta", "08001470107", "Municipio"),
                EmergencyContactItem("Comisaría 1ª Pilar", "Seguridad zonal", "02304420113", "Comisaría"),
                EmergencyContactItem("Bomberos Voluntarios de Pilar", "Cuartel central", "02304420222", "Bomberos"),
                EmergencyContactItem("Hospital Central de Pilar", "Guardia 24 hs", "02304420400", "Hospital")
            )
        ),
        MunicipalityData(
            name = "San Miguel",
            officialDomain = "msm.gov.ar",
            portalUrl = "https://www.msm.gov.ar/",
            barrios = listOf(
                BarrioOption("san_miguel_centro", "San Miguel Centro", "San Miguel", -34.5425, -58.7126),
                BarrioOption("san_miguel_muniz", "Muñiz", "San Miguel", -34.5504, -58.7042),
                BarrioOption("san_miguel_bella_vista", "Bella Vista", "San Miguel", -34.5670, -58.6902)
            ),
            localDirectory = listOf(
                EmergencyContactItem("Ojos en Alerta San Miguel", "COM / Guardia Urbana", "01146644444", "Municipio"),
                EmergencyContactItem("Comisaría 1ª San Miguel", "Atención 24 hs", "01146640113", "Comisaría"),
                EmergencyContactItem("Hospital Larcade", "Guardia de emergencias", "01146641800", "Hospital")
            )
        ),
        MunicipalityData(
            name = "Tigre",
            officialDomain = "tigre.gob.ar",
            portalUrl = "https://www.tigre.gob.ar/",
            barrios = listOf(
                BarrioOption("tigre_centro", "Tigre Centro", "Tigre", -34.4260, -58.5796),
                BarrioOption("tigre_pacheco", "General Pacheco", "Tigre", -34.4552, -58.6361),
                BarrioOption("tigre_don_torcuato", "Don Torcuato", "Tigre", -34.4962, -58.6272)
            ),
            localDirectory = listOf(
                EmergencyContactItem("COT Tigre", "Centro de Operaciones Tigre", "08001228447", "Municipio"),
                EmergencyContactItem("Comisaría Tigre 1ª", "Seguridad zonal", "01147490133", "Comisaría"),
                EmergencyContactItem("Bomberos Voluntarios Tigre", "Cuartel central", "01147492222", "Bomberos"),
                EmergencyContactItem("Hospital Materno Infantil / Zonal", "Guardia 24 hs", "01145124500", "Hospital")
            )
        ),
        MunicipalityData(
            name = "CABA",
            officialDomain = "buenosaires.gob.ar",
            portalUrl = "https://www.buenosaires.gob.ar/emergencias",
            barrios = listOf(
                BarrioOption("caba_caballito", "Caballito", "CABA", -34.6186, -58.4426),
                BarrioOption("caba_flores", "Flores", "CABA", -34.6286, -58.4628),
                BarrioOption("caba_palermo", "Palermo", "CABA", -34.5889, -58.4305),
                BarrioOption("caba_villa_urquiza", "Villa Urquiza", "CABA", -34.5736, -58.4882),
                BarrioOption("caba_belgrano", "Belgrano", "CABA", -34.5627, -58.4582),
                BarrioOption("caba_centro", "San Nicolás / Centro", "CABA", -34.6037, -58.3816)
            ),
            localDirectory = listOf(
                EmergencyContactItem("Atención Ciudadana CABA", "Luminarias y vía pública", "147", "Municipio"),
                EmergencyContactItem("SAME CABA", "Ambulancia y urgencias", "107", "Hospital"),
                EmergencyContactItem("Emergencias CABA", "Defensa Civil / Guardia Auxilio", "103", "Municipio"),
                EmergencyContactItem("Policía de la Ciudad", "Despacho inmediato 911", "911", "Comisaría")
            )
        )
    )

    private val knownArgentinaMunicipalities = mapOf(
        "caba" to "CABA",
        "capital federal" to "CABA",
        "ciudad autonoma de buenos aires" to "CABA",
        "cordoba" to "Córdoba",
        "san miguel de tucuman" to "San Miguel de Tucumán",
        "tucuman" to "San Miguel de Tucumán",
        "mar del plata" to "General Pueyrredón",
        "general pueyrredon" to "General Pueyrredón",
        "rosario" to "Rosario",
        "la plata" to "La Plata",
        "lanus" to "Lanús",
        "avellaneda" to "Avellaneda",
        "lomas de zamora" to "Lomas de Zamora",
        "quilmes" to "Quilmes",
        "san isidro" to "San Isidro",
        "vicente lopez" to "Vicente López",
        "general san martin" to "General San Martín",
        "san martin" to "General San Martín",
        "tres de febrero" to "Tres de Febrero",
        "hurlingham" to "Hurlingham",
        "jose c paz" to "José C. Paz",
        "jose c. paz" to "José C. Paz",
        "malvinas argentinas" to "Malvinas Argentinas",
        "escobar" to "Escobar",
        "belen de escobar" to "Escobar",
        "campana" to "Campana",
        "zarate" to "Zárate",
        "ezeiza" to "Ezeiza",
        "esteban echeverria" to "Esteban Echeverría",
        "almirante brown" to "Almirante Brown",
        "florencio varela" to "Florencio Varela",
        "berazategui" to "Berazategui",
        "neuquen" to "Neuquén",
        "parana" to "Paraná",
        "rio cuarto" to "Río Cuarto",
        "bahia blanca" to "Bahía Blanca",
        "mendoza" to "Mendoza",
        "salta" to "Salta",
        "santa fe" to "Santa Fe",
        "resistencia" to "Resistencia",
        "corrientes" to "Corrientes",
        "posadas" to "Posadas",
        "san juan" to "San Juan",
        "san luis" to "San Luis",
        "san salvador de jujuy" to "San Salvador de Jujuy",
        "jujuy" to "San Salvador de Jujuy",
        "san carlos de bariloche" to "San Carlos de Bariloche",
        "bariloche" to "San Carlos de Bariloche"
    )

    fun findMunicipality(name: String): MunicipalityData? {
        val norm = normalizeText(name)
        if (norm.isBlank()) return null
        if (norm.contains("ciudad autonoma") || norm == "caba" || norm.contains("capital federal") || norm.matches(Regex("^comuna\\s+\\d+.*"))) {
            return municipalities.firstOrNull { it.name == "CABA" }
        }
        return municipalities.firstOrNull {
            val mNorm = normalizeText(it.name)
            mNorm == norm || norm.contains(mNorm) || mNorm.contains(norm)
        }
    }

    fun findBarrioByName(name: String): BarrioOption? {
        val norm = normalizeText(name)
        if (norm.length < 3) return null
        val allBarrios = municipalities.flatMap { it.barrios }
        return allBarrios.firstOrNull { normalizeText(it.name) == norm }
            ?: allBarrios.firstOrNull {
                val bNorm = normalizeText(it.name)
                bNorm.contains(norm) || norm.contains(bNorm)
            }
    }

    fun directoryForMunicipality(municipalityName: String): List<EmergencyContactItem> {
        val local = findMunicipality(municipalityName)?.localDirectory.orEmpty()
        return nationalEmergencies + local
    }

    fun municipalityChatId(municipalityName: String): String {
        val clean = sanitizeBarrioId(canonicalMunicipalityLabel(municipalityName), "chat")
        return clean.take(64)
    }

    fun canonicalMunicipalityLabel(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank()) return ""
        val stripped = trimmed
            .replace("^Partido de\\s+".toRegex(RegexOption.IGNORE_CASE), "")
            .replace("^Departamento de\\s+".toRegex(RegexOption.IGNORE_CASE), "")
            .replace("^Departamento\\s+".toRegex(RegexOption.IGNORE_CASE), "")
            .replace("^Municipio de\\s+".toRegex(RegexOption.IGNORE_CASE), "")
            .replace("^Municipalidad de\\s+".toRegex(RegexOption.IGNORE_CASE), "")
            .replace("^Ciudad de\\s+".toRegex(RegexOption.IGNORE_CASE), "")
            .trim()
        if (stripped.isBlank()) return ""

        val norm = normalizeText(stripped)
        if (norm.contains("ciudad autonoma") ||
            norm.contains("autonomous city of buenos aires") ||
            norm == "caba" ||
            norm.contains("capital federal") ||
            norm.matches(Regex("^comuna\\s+\\d+.*"))
        ) {
            return "CABA"
        }

        findMunicipality(stripped)?.let { return it.name }
        knownArgentinaMunicipalities[norm]?.let { return it }

        val particles = setOf("de", "del", "la", "las", "los", "y", "en")
        return stripped
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .mapIndexed { idx, word ->
                val lowerWord = word.lowercase()
                if (idx > 0 && lowerWord in particles) {
                    lowerWord
                } else {
                    lowerWord.replaceFirstChar { ch -> ch.titlecase() }
                }
            }
            .joinToString(" ")
            .take(60)
    }

    fun cleanMunicipalityLabel(raw: String?): String = canonicalMunicipalityLabel(raw)

    fun sanitizeBarrioId(municipality: String, barrioName: String): String {
        val raw = "${municipality}_${barrioName}".lowercase()
        val normalized = Normalizer.normalize(raw, Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
        return normalized
            .replace("[^a-z0-9]+".toRegex(), "_")
            .trim('_')
            .take(64)
            .ifBlank { "argentina_barrio" }
    }

    fun resolveActiveZone(
        profile: UserProfile,
        gpsLat: Double?,
        gpsLng: Double?,
        gpsMunicipalityHint: String?,
        gpsLocalityHint: String?,
        followCurrentGps: Boolean
    ): ActiveZoneInfo {
        val rawHomeMuni = canonicalMunicipalityLabel(profile.municipality).ifBlank { profile.municipality }
        val homeMuni = if (findMunicipality(rawHomeMuni) != null) {
            rawHomeMuni
        } else {
            findBarrioByName(rawHomeMuni)?.municipality ?: rawHomeMuni
        }

        if (!followCurrentGps || gpsLat == null || gpsLng == null) {
            val resolvedHomeBarrioId = profile.barrioId.ifBlank {
                sanitizeBarrioId(homeMuni, profile.barrioName)
            }
            return ActiveZoneInfo(
                municipality = homeMuni,
                muniChatId = municipalityChatId(homeMuni),
                barrioId = resolvedHomeBarrioId,
                barrioName = profile.barrioName,
                centerLat = profile.latitude,
                centerLng = profile.longitude,
                trackingLiveGps = false,
                awayFromHome = false
            )
        }

        val distanceFromHome = GeoUtils.distanceMeters(profile.latitude, profile.longitude, gpsLat, gpsLng)
        val away = distanceFromHome > 1_200.0

        if (!away) {
            val resolvedHomeBarrioId = profile.barrioId.ifBlank {
                sanitizeBarrioId(homeMuni, profile.barrioName)
            }
            return ActiveZoneInfo(
                municipality = homeMuni,
                muniChatId = municipalityChatId(homeMuni),
                barrioId = resolvedHomeBarrioId,
                barrioName = profile.barrioName,
                centerLat = gpsLat,
                centerLng = gpsLng,
                trackingLiveGps = true,
                awayFromHome = false
            )
        }

        // Si está lejos de casa, detectamos el municipio y barrio de forma uniforme en cualquier parte de Argentina
        val cleanedMuniHint = canonicalMunicipalityLabel(gpsMunicipalityHint)
        val cleanLocalityHint = canonicalMunicipalityLabel(gpsLocalityHint).take(50)
        val matchedMuniByHint = cleanedMuniHint.takeIf { it.isNotBlank() }?.let { findMunicipality(it) }
        val matchedMuniByBarrioHint = findBarrioByName(cleanedMuniHint)?.municipality
            ?: findBarrioByName(cleanLocalityHint)?.municipality

        val allBarrios = municipalities.flatMap { it.barrios }
        val closestBarrio = allBarrios.minByOrNull { GeoUtils.distanceMeters(gpsLat, gpsLng, it.lat, it.lng) }
        val closestDist = closestBarrio?.let { GeoUtils.distanceMeters(gpsLat, gpsLng, it.lat, it.lng) } ?: Double.MAX_VALUE

        val resolvedMunicipality = when {
            matchedMuniByHint != null -> matchedMuniByHint.name
            matchedMuniByBarrioHint != null -> matchedMuniByBarrioHint
            closestDist < 6_000.0 && closestBarrio != null -> closestBarrio.municipality
            cleanedMuniHint.isNotBlank() -> cleanedMuniHint
            closestDist < 12_000.0 && closestBarrio != null -> closestBarrio.municipality
            else -> homeMuni
        }

        val hintNorm = normalizeText(cleanLocalityHint)
        val muniNorm = normalizeText(resolvedMunicipality)
        val hintIsJustMunicipality = hintNorm.isBlank() || hintNorm == muniNorm

        val resolvedBarrio = if (
            closestBarrio != null &&
            closestBarrio.municipality.equals(resolvedMunicipality, ignoreCase = true) &&
            (
                closestDist < 3_500.0 ||
                    (closestDist < 6_000.0 && (
                        hintIsJustMunicipality ||
                            normalizeText(closestBarrio.name).contains(hintNorm) ||
                            hintNorm.contains(normalizeText(closestBarrio.name))
                        ))
                )
        ) {
            closestBarrio
        } else {
            val cleanLocalName = cleanLocalityHint
                .takeIf { it.isNotBlank() && !hintIsJustMunicipality }
                ?: closestBarrio?.takeIf { closestDist < 8_000.0 && it.municipality.equals(resolvedMunicipality, ignoreCase = true) }?.name
                ?: cleanLocalityHint.takeIf { it.isNotBlank() }
                ?: resolvedMunicipality.takeIf { it.isNotBlank() }
                ?: "Zona actual"
            BarrioOption(
                id = sanitizeBarrioId(resolvedMunicipality, cleanLocalName),
                name = cleanLocalName,
                municipality = resolvedMunicipality,
                lat = gpsLat,
                lng = gpsLng
            )
        }

        return ActiveZoneInfo(
            municipality = resolvedMunicipality,
            muniChatId = municipalityChatId(resolvedMunicipality),
            barrioId = resolvedBarrio.id,
            barrioName = resolvedBarrio.name,
            centerLat = gpsLat,
            centerLng = gpsLng,
            trackingLiveGps = true,
            awayFromHome = true
        )
    }

    private fun normalizeText(input: String): String {
        return Normalizer.normalize(input.lowercase().trim(), Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
    }
}
