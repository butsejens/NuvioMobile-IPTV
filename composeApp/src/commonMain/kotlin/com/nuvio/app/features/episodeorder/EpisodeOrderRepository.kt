package com.nuvio.app.features.episodeorder

import co.touchlab.kermit.Logger
import com.nuvio.app.features.addons.httpGetText
import com.nuvio.app.features.tmdb.TmdbService
import com.nuvio.app.features.tmdb.TmdbSettingsRepository
import com.nuvio.app.features.tmdb.buildTmdbUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Per-series episode order (DVD, production, intended…) from TMDB episode groups.
 *
 * The chosen order only changes the season/episode numbers a source search sends to add-ons, so a
 * release numbered in that order is found. Everything that tracks the episode (watched, progress,
 * Continue Watching, Trakt, Simkl) keeps the original numbers.
 */
object EpisodeOrderRepository {
    private val log = Logger.withTag("EpisodeOrders")
    private val _orders = MutableStateFlow<Map<String, EpisodeOrder>>(emptyMap())

    /** Orders chosen by the active profile, per series key ("tt…" or "tmdb:…"). */
    val orders: StateFlow<Map<String, EpisodeOrder>> = _orders.asStateFlow()

    val isAvailable: Boolean get() = TmdbSettingsRepository.effectiveApiKey().isNotBlank()

    /** Reads the active profile's orders again (on opening a series page, after a profile switch). */
    fun refresh() {
        _orders.value = EpisodeOrderMapping.decode(EpisodeOrderStorage.load())
    }

    /** The request to send to add-ons: the chosen order's numbers, or the original ones. */
    fun apply(videoId: String, season: Int?, episode: Int?): EpisodeRequest {
        val unchanged = EpisodeRequest(videoId, season, episode)
        val key = EpisodeOrderMapping.seriesKey(videoId) ?: return unchanged
        // Read from storage every time: it follows the active profile without a refresh.
        val order = EpisodeOrderMapping.decode(EpisodeOrderStorage.load())[key] ?: return unchanged
        return EpisodeOrderMapping.remap(videoId, season, episode, order)
    }

    /** The TMDB group id of the order chosen for this series, or null for the default order. */
    fun chosenGroupId(seriesKey: String): String? =
        EpisodeOrderMapping.decode(EpisodeOrderStorage.load())[seriesKey]?.groupId

    /** The orders TMDB has for this series; empty when there are none or TMDB can't be reached. */
    suspend fun options(seriesKey: String): List<EpisodeOrderOption> {
        val apiKey = TmdbSettingsRepository.effectiveApiKey()
        if (apiKey.isBlank()) return emptyList()
        val tmdbId = TmdbService.ensureTmdbId(seriesKey, "tv") ?: return emptyList()
        val body = get(buildTmdbUrl("tv/$tmdbId/episode_groups", apiKey)) ?: return emptyList()
        return runCatching { EpisodeOrderMapping.parseTmdbGroupList(body) }.getOrDefault(emptyList())
    }

    /** Fetches and saves an order. Returns false when TMDB can't be reached. */
    suspend fun choose(seriesKey: String, option: EpisodeOrderOption): Boolean {
        val apiKey = TmdbSettingsRepository.effectiveApiKey()
        if (apiKey.isBlank()) return false
        val body = get(buildTmdbUrl("tv/episode_group/${option.groupId}", apiKey)) ?: return false
        val order = runCatching { EpisodeOrderMapping.parseTmdbGroup(body) }.getOrNull()
            ?.takeUnless { it.isEmpty } ?: return false
        save(EpisodeOrderMapping.decode(EpisodeOrderStorage.load()) + (seriesKey to order))
        return true
    }

    fun clear(seriesKey: String) {
        save(EpisodeOrderMapping.decode(EpisodeOrderStorage.load()) - seriesKey)
    }

    private fun save(orders: Map<String, EpisodeOrder>) {
        EpisodeOrderStorage.save(EpisodeOrderMapping.encode(orders))
        _orders.value = orders
    }

    private suspend fun get(url: String): String? = try {
        httpGetText(url)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.w { "TMDB episode order request failed: ${e.message}" }
        null
    }
}
