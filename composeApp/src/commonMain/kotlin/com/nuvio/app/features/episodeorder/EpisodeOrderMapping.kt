package com.nuvio.app.features.episodeorder

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One alternative order a series offers (DVD, production, intended…), as TMDB lists it. */
data class EpisodeOrderOption(val groupId: String, val name: String, val episodeCount: Int)

/**
 * A chosen order: the series' own season/episode numbers mapped to the numbers the episode has in
 * this order. Only the numbers a source search sends to add-ons change; watched status, progress,
 * Continue Watching and Trakt keep the original episode.
 */
@Serializable
data class EpisodeOrder(
    @SerialName("g") val groupId: String,
    @SerialName("n") val name: String,
    /** Rows of [originalSeason, originalEpisode, orderedSeason, orderedEpisode]. */
    @SerialName("m") val rows: List<List<Int>>,
) {
    private val lookup: Map<Pair<Int, Int>, Pair<Int, Int>> by lazy {
        rows.filter { it.size == 4 }.associate { (it[0] to it[1]) to (it[2] to it[3]) }
    }

    fun numbersFor(season: Int, episode: Int): Pair<Int, Int>? = lookup[season to episode]

    val isEmpty: Boolean get() = rows.isEmpty()
}

/** What a source search asks the add-ons for. */
data class EpisodeRequest(val videoId: String, val season: Int?, val episode: Int?)

object EpisodeOrderMapping {
    private val json = Json { ignoreUnknownKeys = true }

    /** "tt0303461:1:11" → "tt0303461", "tmdb:1437:1:11" → "tmdb:1437"; other ids → null. */
    fun seriesKey(videoId: String): String? {
        val parts = videoId.split(':')
        return when {
            parts.size == 3 && parts[0].startsWith("tt") -> parts[0]
            parts.size == 4 && parts[0] == "tmdb" -> "tmdb:${parts[1]}"
            else -> null
        }
    }

    fun remap(videoId: String, season: Int?, episode: Int?, order: EpisodeOrder): EpisodeRequest {
        val unchanged = EpisodeRequest(videoId, season, episode)
        val series = seriesKey(videoId) ?: return unchanged
        val idNumbers = videoId.removePrefix("$series:").split(':')
        val s = season ?: idNumbers.getOrNull(0)?.toIntOrNull() ?: return unchanged
        val e = episode ?: idNumbers.getOrNull(1)?.toIntOrNull() ?: return unchanged
        val (newSeason, newEpisode) = order.numbersFor(s, e) ?: return unchanged
        return EpisodeRequest("$series:$newSeason:$newEpisode", newSeason, newEpisode)
    }

    /** TMDB `GET /tv/episode_group/{id}`: a group's `order` is the season, an episode's `order` its place. */
    fun parseTmdbGroup(body: String): EpisodeOrder {
        val group = json.decodeFromString<TmdbEpisodeGroup>(body)
        val seen = HashSet<Pair<Int, Int>>()
        val rows = buildList {
            group.groups.forEachIndexed { index, part ->
                val season = part.order ?: index
                part.episodes.forEachIndexed { position, ep ->
                    val s = ep.seasonNumber ?: return@forEachIndexed
                    val e = ep.episodeNumber ?: return@forEachIndexed
                    if (s < 0 || e < 0 || !seen.add(s to e)) return@forEachIndexed
                    add(listOf(s, e, season, (ep.order ?: position) + 1))
                }
            }
        }
        return EpisodeOrder(group.id, group.name, rows)
    }

    /** TMDB `GET /tv/{id}/episode_groups`. */
    fun parseTmdbGroupList(body: String): List<EpisodeOrderOption> =
        json.decodeFromString<TmdbEpisodeGroupList>(body).results
            .filter { it.episodeCount > 0 }
            .map { EpisodeOrderOption(it.id, it.name, it.episodeCount) }

    fun encode(orders: Map<String, EpisodeOrder>): String = json.encodeToString(orders)

    fun decode(stored: String?): Map<String, EpisodeOrder> =
        stored?.let { runCatching { json.decodeFromString<Map<String, EpisodeOrder>>(it) }.getOrNull() }.orEmpty()
}

@Serializable
private data class TmdbEpisodeGroupList(val results: List<TmdbEpisodeGroupSummary> = emptyList())

@Serializable
private data class TmdbEpisodeGroupSummary(
    val id: String,
    val name: String = "",
    @SerialName("episode_count") val episodeCount: Int = 0,
)

@Serializable
private data class TmdbEpisodeGroup(
    val id: String = "",
    val name: String = "",
    val groups: List<TmdbEpisodeGroupPart> = emptyList(),
)

@Serializable
private data class TmdbEpisodeGroupPart(
    val order: Int? = null,
    val episodes: List<TmdbEpisodeGroupEpisode> = emptyList(),
)

@Serializable
private data class TmdbEpisodeGroupEpisode(
    val order: Int? = null,
    @SerialName("season_number") val seasonNumber: Int? = null,
    @SerialName("episode_number") val episodeNumber: Int? = null,
)
