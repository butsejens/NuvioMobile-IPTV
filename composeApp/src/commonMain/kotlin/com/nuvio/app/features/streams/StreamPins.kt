package com.nuvio.app.features.streams

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json

/** Keeps the pinned sources, as one JSON list per profile. */
internal expect object StreamPinStorage {
    fun load(): String?
    fun save(value: String)
}

/**
 * Sources (add-ons) pinned to the top of the stream list, per profile. Idea from Nuvio Mobile
 * Enhanced (github.com/luqmanfadlli/NuvioMobile-Enhanced), GPL-3.0.
 */
internal object StreamPins {
    private val json = Json { ignoreUnknownKeys = true }
    private val _pinned = MutableStateFlow<Set<String>>(emptySet())
    val pinned: StateFlow<Set<String>> = _pinned.asStateFlow()

    /** Reads the active profile's pins again (when a stream list opens). */
    fun refresh() {
        _pinned.value = decode(StreamPinStorage.load())
    }

    fun isPinned(stream: StreamItem): Boolean = stream.addonName in _pinned.value

    fun toggle(addonName: String) {
        val current = decode(StreamPinStorage.load())
        val updated = if (addonName in current) current - addonName else current + addonName
        StreamPinStorage.save(json.encodeToString(updated.sorted()))
        _pinned.value = updated
    }

    internal fun decode(stored: String?): Set<String> =
        stored?.let { runCatching { json.decodeFromString<List<String>>(it).toSet() }.getOrNull() }.orEmpty()
}

/** The stream list's search: every term must appear in the stream's name, details, source or labels. */
internal object StreamSearch {
    fun matches(stream: StreamItem, query: String): Boolean {
        val terms = query.lowercase().split(' ').filter { it.isNotBlank() }
        if (terms.isEmpty()) return true
        val text = listOfNotNull(
            stream.name, stream.title, stream.description, stream.addonName, stream.sourceName,
            stream.behaviorHints.filename,
        ).joinToString(" ").lowercase() + " " + StreamQuickFacts.of(stream).labels.joinToString(" ").lowercase()
        return terms.all { it in text }
    }
}
