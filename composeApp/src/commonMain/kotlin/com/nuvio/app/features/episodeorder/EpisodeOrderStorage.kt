package com.nuvio.app.features.episodeorder

/** Keeps the chosen episode orders, as one JSON text per profile. */
internal expect object EpisodeOrderStorage {
    fun load(): String?
    fun save(value: String)
}
