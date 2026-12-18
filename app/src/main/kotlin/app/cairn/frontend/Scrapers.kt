package app.cairn.frontend

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException
import java.net.URLEncoder

data class CoverCandidate(val url: String, val thumb: String, val source: String)

/** Text details of a game. Any field can be missing. */
data class GameInfo(val released: String?, val genre: String?, val developer: String?, val publisher: String?, val summary: String?)

interface Scraper {
    val name: String
    fun needsKey(): Boolean
    /** Returns covers, most popular first. Throws [IOException] when offline or when the key is rejected. */
    fun search(title: String, ratio: String, key: String): List<CoverCandidate>
}

object Scrapers {
    val all: List<Scraper> = listOf(SteamGridDb, ScreenScraperStub, TheGamesDb)

    private val json = Json { ignoreUnknownKeys = true }
    fun parse(text: String) = json.parseToJsonElement(text)
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    object SteamGridDb : Scraper {
        override val name = "SteamGridDB"
        override fun needsKey() = true
        override fun search(title: String, ratio: String, key: String): List<CoverCandidate> {
            if (key.isBlank()) throw IOException("No API key")
            val h = mapOf("Authorization" to "Bearer $key")
            val found = parse(Net.get("https://www.steamgriddb.com/api/v2/search/autocomplete/" + enc(title), h)).jsonObject
            val id = found["data"]?.jsonArray?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.contentOrNull ?: return emptyList()
            val dims = when (ratio) {
                "1:1" -> "512x512,1024x1024"
                "16:9" -> "460x215,920x430"
                else -> "600x900,342x482,660x930"
            }
            val grids = parse(Net.get("https://www.steamgriddb.com/api/v2/grids/game/$id?dimensions=$dims&types=static", h)).jsonObject
            val arr: JsonArray = grids["data"]?.jsonArray ?: return emptyList()
            return arr.mapNotNull { e ->
                val o: JsonObject = e.jsonObject
                val url = o["url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val thumb = o["thumb"]?.jsonPrimitive?.contentOrNull ?: url
                val score = o["score"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                Triple(score, url, thumb)
            }.sortedByDescending { it.first }.map { CoverCandidate(it.second, it.third, name) }
        }
    }

    /** ScreenScraper needs a developer account that is not set up in this build. */
    object ScreenScraperStub : Scraper {
        override val name = "ScreenScraper"
        override fun needsKey() = false
        override fun search(title: String, ratio: String, key: String): List<CoverCandidate> =
            throw IOException("ScreenScraper is not set up in this build yet")
    }

    object TheGamesDb : Scraper {
        override val name = "TheGamesDB"
        override fun needsKey() = true

        private var names: Map<String, Map<String, String>> = emptyMap()

        /** Id to name lists (genres, developers, publishers). They rarely change, so each is fetched once per run of the app. */
        private fun lookup(kind: String, key: String): Map<String, String> {
            names[kind]?.let { return it }
            val root = parse(Net.get("https://api.thegamesdb.net/v1/" + kind + "?apikey=" + enc(key))).jsonObject
            val obj = root["data"]?.jsonObject?.get(kind.lowercase())?.jsonObject ?: return emptyMap()
            val map = obj.mapValues { (_, v) -> v.jsonObject["name"]?.jsonPrimitive?.contentOrNull ?: "" }.filterValues { it.isNotBlank() }
            names = names + (kind to map)
            return map
        }

        private fun niceDate(s: String?): String? {
            if (s.isNullOrBlank()) return null
            return runCatching {
                java.time.LocalDate.parse(s.take(10)).format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.ENGLISH))
            }.getOrDefault(s)
        }

        private fun ids(e: kotlinx.serialization.json.JsonElement?): List<String> =
            (e as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList()

        /** Release date, genre, developer, publisher and summary of the best match. The field names follow TheGamesDB's v1 documentation and are not verified on a device. */
        fun details(title: String, key: String): GameInfo? {
            if (key.isBlank()) throw IOException("No API key")
            val root = parse(Net.get("https://api.thegamesdb.net/v1/Games/ByGameName?apikey=" + enc(key) + "&name=" + enc(title) + "&fields=overview,genres,publishers")).jsonObject
            val g = root["data"]?.jsonObject?.get("games")?.jsonArray?.firstOrNull()?.jsonObject ?: return null
            fun names(kind: String, e: kotlinx.serialization.json.JsonElement?): String? {
                val list = ids(e)
                if (list.isEmpty()) return null
                val map = runCatching { lookup(kind, key) }.getOrDefault(emptyMap())
                return list.mapNotNull { map[it] }.takeIf { it.isNotEmpty() }?.joinToString(", ")
            }
            return GameInfo(
                released = niceDate(g["release_date"]?.jsonPrimitive?.contentOrNull),
                genre = names("Genres", g["genres"]),
                developer = names("Developers", g["developers"]),
                publisher = names("Publishers", g["publishers"]),
                summary = g["overview"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
            )
        }
        override fun search(title: String, ratio: String, key: String): List<CoverCandidate> {
            if (key.isBlank()) throw IOException("No API key")
            val root = parse(Net.get("https://api.thegamesdb.net/v1/Games/ByGameName?apikey=" + enc(key) + "&name=" + enc(title) + "&include=boxart")).jsonObject
            val games = root["data"]?.jsonObject?.get("games")?.jsonArray ?: return emptyList()
            val include = root["include"]?.jsonObject?.get("boxart")?.jsonObject ?: return emptyList()
            val base = include["base_url"]?.jsonObject?.get("original")?.jsonPrimitive?.contentOrNull ?: return emptyList()
            val thumbBase = include["base_url"]?.jsonObject?.get("thumb")?.jsonPrimitive?.contentOrNull ?: base
            val byGame = include["data"]?.jsonObject ?: return emptyList()
            val out = ArrayList<CoverCandidate>()
            for (g in games) {
                val gid = g.jsonObject["id"]?.jsonPrimitive?.intOrNull?.toString() ?: continue
                val imgs = byGame[gid]?.jsonArray ?: continue
                for (im in imgs) {
                    val o = im.jsonObject
                    if (o["type"]?.jsonPrimitive?.contentOrNull != "boxart") continue
                    if (o["side"]?.jsonPrimitive?.contentOrNull != "front") continue
                    val fn = o["filename"]?.jsonPrimitive?.contentOrNull ?: continue
                    out.add(CoverCandidate(base + fn, thumbBase + fn, name))
                }
            }
            return out
        }
    }
}
