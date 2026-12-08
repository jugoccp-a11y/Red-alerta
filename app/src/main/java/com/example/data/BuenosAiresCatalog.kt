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
            name = "Merlo",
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
            name = "Tigre",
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
            barrios = listOf(
                BarrioOption("caba_caballito", "Caballito", "CABA", -34.6186, -58.4426),
                BarrioOption("caba_flores", "Flores", "CABA", -34.6286, -58.4628),
                BarrioOption("caba_palermo", "Palermo", "CABA", -34.5889, -58.4305),
                BarrioOption("caba_villa_urquiza", "Villa Urquiza", "CABA", -34.5736, -58.4882),
                BarrioOption("caba_belgrano", "Belgrano", "CABA", -34.5627, -58.4582)
            ),
            localDirectory = listOf(
                EmergencyContactItem("Atención Ciudadana CABA", "Luminarias y vía pública", "147", "Municipio"),
                EmergencyContactItem("SAME CABA", "Ambulancia y urgencias", "107", "Hospital"),
                EmergencyContactItem("Emergencias CABA", "Defensa Civil / Guardia Auxilio", "103", "Municipio"),
                EmergencyContactItem("Policía de la Ciudad", "Despacho inmediato 911", "911", "Comisaría")
            )
        )
    )

    fun directoryForMunicipality(municipalityName: String): List<EmergencyContactItem> {
        val local = municipalities.firstOrNull { it.name.equals(municipalityName, ignoreCase = true) }?.localDirectory.orEmpty()
        return nationalEmergencies + local
    }

    fun sanitizeBarrioId(municipality: String, barrioName: String): String {
        val raw = "${municipality}_${barrioName}".lowercase()
        val normalized = Normalizer.normalize(raw, Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
        return normalized
            .replace("[^a-z0-9]+".toRegex(), "_")
            .trim('_')
            .take(64)
            .ifBlank { "buenos_aires_barrio" }
    }
}
