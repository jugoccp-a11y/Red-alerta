package com.example.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Xml
import com.example.data.BuenosAiresCatalog
import com.example.data.MunicipalBulletinCategory
import com.example.data.MunicipalBulletinItem
import com.example.data.MunicipalWeatherInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object MunicipalBulletinFetcher {

    suspend fun fetchWeatherForCoordinates(
        latitude: Double,
        longitude: Double,
        locationName: String
    ): MunicipalWeatherInfo? = withContext(Dispatchers.IO) {
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$latitude" +
            "&longitude=$longitude" +
            "&current=temperature_2m,apparent_temperature,relative_humidity_2m,precipitation,rain,weather_code,wind_speed_10m" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
            "&timezone=auto" +
            "&forecast_days=1"

        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6_000
            readTimeout = 6_000
            setRequestProperty("User-Agent", "RedActivaAndroid/1.0")
        }
        try {
            if (connection.responseCode !in 200..299) return@withContext null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val current = json.optJSONObject("current") ?: return@withContext null
            val daily = json.optJSONObject("daily")

            val temp = current.optDouble("temperature_2m", 20.0).roundToInt()
            val feelsLike = current.optDouble("apparent_temperature", temp.toDouble()).roundToInt()
            val humidity = current.optDouble("relative_humidity_2m", 60.0).roundToInt()
            val wind = current.optDouble("wind_speed_10m", 10.0).roundToInt()
            val code = current.optInt("weather_code", 0)

            val minTemp = daily?.optJSONArray("temperature_2m_min")?.optDouble(0, temp.toDouble())?.roundToInt() ?: temp
            val maxTemp = daily?.optJSONArray("temperature_2m_max")?.optDouble(0, temp.toDouble())?.roundToInt() ?: temp
            val rainChance = daily?.optJSONArray("precipitation_probability_max")?.optDouble(0, 0.0)?.roundToInt() ?: 0

            val (conditionLabel, isStormOrHeavy) = decodeWmoWeatherCode(code)
            val updatedLabel = SimpleDateFormat("HH:mm", Locale("es", "AR")).format(Date())

            MunicipalWeatherInfo(
                locationName = locationName,
                conditionLabel = conditionLabel,
                temperatureC = temp,
                feelsLikeC = feelsLike,
                minTempC = minTemp,
                maxTempC = maxTemp,
                humidityPct = humidity,
                windKmh = wind,
                rainChancePct = rainChance,
                isStormOrHeavyRain = isStormOrHeavy,
                updatedAtLabel = updatedLabel,
                sourceUrl = "https://www.smn.gob.ar/"
            )
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private fun decodeWmoWeatherCode(code: Int): Pair<String, Boolean> {
        return when (code) {
            0 -> "Despejado" to false
            1 -> "Mayormente despejado" to false
            2 -> "Parcialmente nublado" to false
            3 -> "Nublado" to false
            45, 48 -> "Niebla / neblina" to false
            51, 53, 55 -> "Llovizna" to false
            56, 57 -> "Llovizna fría" to false
            61 -> "Lluvioso (lluvia leve)" to true
            63 -> "Lluvioso (lluvia moderada)" to true
            65 -> "Lluvioso (lluvia fuerte)" to true
            66, 67 -> "Lluvia intensa" to true
            71, 73, 75, 77 -> "Nieve / agua nieve" to true
            80, 81 -> "Chaparrones" to true
            82 -> "Chaparrones fuertes" to true
            95 -> "Tormenta eléctrica" to true
            96, 99 -> "Tormenta eléctrica con posible granizo" to true
            else -> "Variable" to false
        }
    }

    suspend fun fetchBulletinsForMunicipality(
        municipality: String,
        weather: MunicipalWeatherInfo? = null
    ): List<MunicipalBulletinItem> =
        withContext(Dispatchers.IO) {
            val muniData = BuenosAiresCatalog.findMunicipality(municipality)
            val domainClause = if (muniData != null && muniData.officialDomain.isNotBlank()) {
                "site:${muniData.officialDomain} OR \"Municipio de $municipality\""
            } else {
                "\"Municipio de $municipality\""
            }
            val query = "($domainClause) (tormenta OR alerta OR corte OR siniestro OR accidente OR obras OR emergencia OR defensa civil) Argentina"
            val encoded = URLEncoder.encode(query, "UTF-8")
            val rssUrl = "https://news.google.com/rss/search?q=$encoded&hl=es-419&gl=AR&ceid=AR:es-419"

            val parsed = runCatching { downloadAndParseRss(rssUrl) }.getOrElse { emptyList() }
            val baseList = if (parsed.isNotEmpty()) {
                parsed.take(15)
            } else {
                buildOfficialFallbackLinks(municipality, muniData?.portalUrl)
            }
            val liveWeatherItem = weather?.let { w ->
                listOf(
                    MunicipalBulletinItem(
                        id = "live_weather_${municipality}",
                        title = "Clima en ${w.locationName}: ${w.conditionLabel}, ${w.temperatureC}°C (prob. lluvia ${w.rainChancePct}%, viento ${w.windKmh} km/h).",
                        source = "Open-Meteo / SMN",
                        publishedLabel = "En vivo ${w.updatedAtLabel}",
                        url = w.sourceUrl,
                        category = MunicipalBulletinCategory.WEATHER
                    )
                )
            } ?: listOf(
                MunicipalBulletinItem(
                    id = "smn_live_always_$municipality",
                    title = "Pronóstico y alertas meteorológicas oficiales para $municipality",
                    source = "SMN Argentina",
                    publishedLabel = "En vivo",
                    url = "https://www.smn.gob.ar/alertas",
                    category = MunicipalBulletinCategory.WEATHER
                )
            )
            (liveWeatherItem + baseList).distinctBy { it.id }
        }

    private fun downloadAndParseRss(feedUrl: String): List<MunicipalBulletinItem> {
        val connection = (URL(feedUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6_500
            readTimeout = 6_500
            setRequestProperty("User-Agent", "RedActivaAndroid/1.0")
        }
        return try {
            if (connection.responseCode !in 200..299) {
                emptyList()
            } else {
                connection.inputStream.use { stream ->
                    val parser = Xml.newPullParser().apply {
                        setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                        setInput(stream, "UTF-8")
                    }
                    val items = mutableListOf<MunicipalBulletinItem>()
                    var insideItem = false
                    var tag = ""
                    var title = ""
                    var link = ""
                    var pubDate = ""
                    var source = ""

                    var eventType = parser.eventType
                    while (eventType != XmlPullParser.END_DOCUMENT) {
                        when (eventType) {
                            XmlPullParser.START_TAG -> {
                                tag = parser.name.orEmpty().lowercase()
                                if (tag == "item") {
                                    insideItem = true
                                    title = ""
                                    link = ""
                                    pubDate = ""
                                    source = ""
                                }
                            }
                            XmlPullParser.TEXT -> {
                                if (insideItem) {
                                    val txt = parser.text.orEmpty()
                                    when (tag) {
                                        "title" -> title += txt
                                        "link" -> link += txt
                                        "pubdate" -> pubDate += txt
                                        "source" -> source += txt
                                    }
                                }
                            }
                            XmlPullParser.END_TAG -> {
                                val closed = parser.name.orEmpty().lowercase()
                                if (closed == "item" && insideItem) {
                                    insideItem = false
                                    val cleanTitle = cleanHeadline(title)
                                    val cleanSource = source.trim().ifBlank { "Boletín / Prensa" }
                                    if (cleanTitle.isNotBlank() && link.isNotBlank()) {
                                        items += MunicipalBulletinItem(
                                            id = "${link.hashCode()}_${items.size}",
                                            title = cleanTitle,
                                            source = cleanSource,
                                            publishedLabel = formatPubDate(pubDate),
                                            url = link.trim(),
                                            category = classifyBulletin(cleanTitle)
                                        )
                                    }
                                }
                                tag = ""
                            }
                        }
                        eventType = parser.next()
                    }
                    items
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun cleanHeadline(raw: String): String {
        val trimmed = raw.trim().replace("\\s+".toRegex(), " ")
        val idx = trimmed.lastIndexOf(" - ")
        return if (idx > 24) trimmed.substring(0, idx).trim() else trimmed
    }

    private fun classifyBulletin(title: String): MunicipalBulletinCategory {
        val low = title.lowercase()
        return when {
            low.contains("torment") || low.contains("lluvia") || low.contains("temporal") ||
                low.contains("viento") || low.contains("meteorol") || low.contains("alerta naranja") ||
                low.contains("alerta amarilla") -> MunicipalBulletinCategory.WEATHER

            low.contains("corte") || low.contains("tránsito") || low.contains("transito") ||
                low.contains("siniestro") || low.contains("accidente") || low.contains("choque") ||
                low.contains("obra") || low.contains("desvio") || low.contains("desvío") ||
                low.contains("ruta") -> MunicipalBulletinCategory.TRAFFIC

            else -> MunicipalBulletinCategory.MUNICIPAL
        }
    }

    private fun formatPubDate(raw: String): String {
        if (raw.isBlank()) return "Reciente"
        return runCatching {
            val inFmt = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH)
            val date = inFmt.parse(raw.trim())
            if (date != null) {
                SimpleDateFormat("dd/MM HH:mm", Locale("es", "AR")).format(date)
            } else raw.take(16)
        }.getOrElse { raw.take(16) }
    }

    private fun buildOfficialFallbackLinks(municipality: String, portalUrl: String?): List<MunicipalBulletinItem> {
        val muniPortal = portalUrl ?: "https://www.argentina.gob.ar/pais/provincias"
        return listOf(
            MunicipalBulletinItem(
                id = "portal_oficial_$municipality",
                title = "Portal oficial de $municipality — avisos vecinales, cortes de calles y defensa civil",
                source = "Municipio de $municipality",
                publishedLabel = "Acceso directo",
                url = muniPortal,
                category = MunicipalBulletinCategory.MUNICIPAL
            ),
            MunicipalBulletinItem(
                id = "smn_oficial_$municipality",
                title = "Alertas meteorológicas vigentes del Servicio Meteorológico Nacional (tormentas y vientos)",
                source = "SMN Argentina",
                publishedLabel = "Tiempo real",
                url = "https://www.smn.gob.ar/alertas",
                category = MunicipalBulletinCategory.WEATHER
            ),
            MunicipalBulletinItem(
                id = "vialidad_oficial_$municipality",
                title = "Estado de tránsito, obras y rutas nacionales y provinciales en Argentina",
                source = "Vialidad / Tránsito",
                publishedLabel = "Consulta rápida",
                url = "https://www.argentina.gob.ar/transporte/vialidad-nacional",
                category = MunicipalBulletinCategory.TRAFFIC
            )
        )
    }

    fun openBulletinLink(context: Context, url: String) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
