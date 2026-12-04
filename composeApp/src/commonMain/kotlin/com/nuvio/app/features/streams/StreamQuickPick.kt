package com.nuvio.app.features.streams

import com.nuvio.app.features.debrid.DebridStreamAudioTag
import com.nuvio.app.features.debrid.DebridStreamMetadata
import com.nuvio.app.features.debrid.DebridStreamPreferences
import com.nuvio.app.features.debrid.DebridStreamVisualTag

/**
 * What a source list shows at a glance: short labels read from the release name
 * ("4K · DV · Atmos · NL · ⚡"), and the flags the quick filters use.
 */
internal data class StreamQuickFacts(
    val labels: List<String>,
    val isUhd: Boolean,
    val isFullHd: Boolean,
    val isHdr: Boolean,
    val hasDutchAudio: Boolean,
    val hasDutchSubs: Boolean,
    val isCached: Boolean,
) {
    companion object {
        private const val UHD = 2160
        private const val FULL_HD = 1080
        private const val HD = 720
        private val NO_PREFERENCES = DebridStreamPreferences()
        private val DUTCH_SUBTITLE_CODES = setOf("nl", "nld", "dut", "dutch")
        private val DUTCH_SUBS_IN_NAME = Regex("(?i)(?:^|[^a-z])(?:nl|dutch)[ ._-]?subs?(?:$|[^a-z])")
        private val DUTCH_AUDIO_IN_NAME = Regex("(?i)(?:^|[^a-z0-9])(?:nl|dutch|nld|nederlands|flemish|vlaams)(?:$|[^a-z0-9])")
        private val HDR_TAGS = setOf(
            DebridStreamVisualTag.HDR_DV, DebridStreamVisualTag.DV_ONLY, DebridStreamVisualTag.HDR_ONLY,
            DebridStreamVisualTag.HDR10_PLUS, DebridStreamVisualTag.HDR10, DebridStreamVisualTag.DV,
            DebridStreamVisualTag.HDR, DebridStreamVisualTag.HLG,
        )

        fun of(stream: StreamItem): StreamQuickFacts {
            val facts = DebridStreamMetadata.facts(stream, NO_PREFERENCES)
            val text = listOfNotNull(stream.name, stream.title, stream.description, stream.behaviorHints.filename)
                .joinToString(" ")
            // "NLsubs" is a subtitle, not Dutch audio: drop subtitle mentions before looking for audio.
            val dutchSubs = DUTCH_SUBS_IN_NAME.containsMatchIn(text) ||
                stream.externalSubtitles.any { it.language.lowercase() in DUTCH_SUBTITLE_CODES }
            val dutchAudio = DUTCH_AUDIO_IN_NAME.containsMatchIn(DUTCH_SUBS_IN_NAME.replace(text, " "))
            val pixels = facts.resolution.value
            val cached = stream.debridCacheStatus?.state == StreamDebridCacheState.CACHED
            val labels = buildList {
                resolutionLabel(pixels)?.let(::add)
                visualLabel(facts.visualTags)?.let(::add)
                audioLabel(facts.audioTags)?.let(::add)
                if (dutchAudio) add("NL")
                if (dutchSubs) add("NL subs")
                if (cached) add("⚡")
            }
            return StreamQuickFacts(
                labels = labels,
                isUhd = pixels >= UHD,
                isFullHd = pixels == FULL_HD,
                isHdr = facts.visualTags.any { it in HDR_TAGS },
                hasDutchAudio = dutchAudio,
                hasDutchSubs = dutchSubs,
                isCached = cached,
            )
        }

        private fun resolutionLabel(pixels: Int): String? = when {
            pixels >= UHD -> "4K"
            pixels >= FULL_HD -> "1080p"
            pixels >= HD -> "720p"
            pixels > 0 -> "SD"
            else -> null
        }

        private fun visualLabel(tags: List<DebridStreamVisualTag>): String? = when {
            tags.any { it == DebridStreamVisualTag.DV || it == DebridStreamVisualTag.HDR_DV || it == DebridStreamVisualTag.DV_ONLY } -> "DV"
            DebridStreamVisualTag.HDR10_PLUS in tags -> "HDR10+"
            tags.any { it in HDR_TAGS } -> "HDR"
            else -> null
        }

        private fun audioLabel(tags: List<DebridStreamAudioTag>): String? = when {
            DebridStreamAudioTag.ATMOS in tags -> "Atmos"
            DebridStreamAudioTag.TRUEHD in tags -> "TrueHD"
            DebridStreamAudioTag.DTS_X in tags -> "DTS:X"
            DebridStreamAudioTag.DTS_HD_MA in tags || DebridStreamAudioTag.DTS_HD in tags -> "DTS-HD"
            DebridStreamAudioTag.DD_PLUS in tags -> "DD+"
            else -> null
        }
    }
}

/** The quick filters above the source list, in the order they are shown. */
internal enum class StreamQuickFilter(val matches: (StreamQuickFacts) -> Boolean) {
    UHD({ it.isUhd }),
    FULL_HD({ it.isFullHd }),
    HDR({ it.isHdr }),
    DUTCH_AUDIO({ it.hasDutchAudio }),
    DUTCH_SUBS({ it.hasDutchSubs }),
    CACHED({ it.isCached }),
}

internal object StreamQuickPick {

    /** The one list, best first, shown under "All". */
    const val BEST_FIRST_ID = "quick:best-first"

    private val NO_PREFERENCES = DebridStreamPreferences()
    private val WANTED_LANGUAGES = setOf(
        com.nuvio.app.features.debrid.DebridStreamLanguage.EN,
        com.nuvio.app.features.debrid.DebridStreamLanguage.MULTI,
    )
    private val DUAL_AUDIO = Regex("(?i)(?:^|[^a-z])dual[ ._-]?audio(?:$|[^a-z])")

    /**
     * English or Dutch. A release that names no language is kept (it is nearly always English), so
     * is multi or dual audio (English is nearly always one of them); one that names only other
     * languages is not.
     */
    fun isWantedLanguage(stream: StreamItem): Boolean {
        if (StreamQuickFacts.of(stream).hasDutchAudio) return true
        val languages = DebridStreamMetadata.facts(stream, NO_PREFERENCES).languages
            .filter { it != com.nuvio.app.features.debrid.DebridStreamLanguage.UNKNOWN }
        if (languages.isEmpty() || languages.any { it in WANTED_LANGUAGES }) return true
        val text = listOfNotNull(stream.name, stream.title, stream.description).joinToString(" ")
        return DUAL_AUDIO.containsMatchIn(text)
    }

    /**
     * How quickly a source starts without buffering: 0 already in the debrid cache, 1 a direct
     * link, 2 a debrid or server link still to resolve, 3 a torrent streamed peer to peer.
     */
    fun startupTier(stream: StreamItem): Int = when {
        stream.debridCacheStatus?.state == StreamDebridCacheState.CACHED -> 0
        stream.playableDirectUrl != null && !stream.isTorrentStream -> 1
        !stream.needsLocalDebridResolve -> 2
        else -> 3
    }

    /**
     * Streams that fit the connection first (a cached file still buffers when it is heavier than
     * the line), then fastest to start, then the sharpest; ties keep the add-on's own order.
     */
    fun bestFirst(
        streams: List<StreamItem>,
        fit: StreamConnectionFit? = null,
        pinned: Set<String> = emptySet(),
    ): List<StreamItem> =
        streams.withIndex()
            // Pinned sources always come first (each still in the best order).
            .sortedWith(compareBy<IndexedValue<StreamItem>> { it.value.addonName !in pinned }
                .thenBy { fit?.isHeavy(it.value) == true }
                // Plays smoothly on this device: no AV1 without a hardware decoder, no DV-only without a DV screen.
                .thenBy { !com.nuvio.app.features.streams.quality.StreamQualityRank.isPlayableHere(it.value) }
                .thenBy { startupTier(it.value) }
                .thenByDescending { resolutionOf(it.value) }
                .thenBy { it.index })
            .map { it.value }

    /**
     * What a press on Play shows: only English and Dutch sources, best first. Under "All"
     * ([combined]) every add-on's sources make one list. The language filter only steps aside
     * when no source at all ([everySource], not just the add-on picked) is English or Dutch.
     */
    fun arrange(
        groups: List<AddonStreamGroup>,
        combined: Boolean,
        label: String,
        everySource: List<StreamItem> = groups.flatMap { it.streams },
        fit: StreamConnectionFit? = null,
        pinned: Set<String> = emptySet(),
    ): List<AddonStreamGroup> {
        val all = groups.flatMap { it.streams }
        val keepLanguage = everySource.any(::isWantedLanguage)
        fun tidy(streams: List<StreamItem>) = bestFirst(if (keepLanguage) streams.filter(::isWantedLanguage) else streams, fit, pinned)
        if (!combined) return groups.map { it.copy(streams = tidy(it.streams)) }
        if (all.isEmpty()) return groups
        return listOf(
            AddonStreamGroup(addonName = label, addonId = BEST_FIRST_ID, streams = tidy(all), isLoading = groups.any { it.isLoading }),
        )
    }

    fun filter(streams: List<StreamItem>, active: Set<StreamQuickFilter>): List<StreamItem> {
        if (active.isEmpty()) return streams
        return streams.filter { stream ->
            val facts = StreamQuickFacts.of(stream)
            active.all { it.matches(facts) }
        }
    }

    /** Filters that narrow the list: they keep some sources but not all. */
    fun availableFilters(streams: List<StreamItem>): List<StreamQuickFilter> {
        val facts = streams.map(StreamQuickFacts::of)
        return StreamQuickFilter.entries.filter { filter -> facts.any(filter.matches) && !facts.all(filter.matches) }
    }

    /** Auto-play's order: English and Dutch only (all, if none is), then [bestFirst] with the measured connection. */
    fun smartOrder(streams: List<StreamItem>): List<StreamItem> {
        val wanted = streams.filter(::isWantedLanguage).ifEmpty { streams }
        return bestFirst(wanted, StreamConnectionFit.current, StreamPins.pinned.value)
    }

    /** The source to play: the top of [bestFirst]. */
    fun best(streams: List<StreamItem>): StreamItem? = bestFirst(streams).firstOrNull()

    private fun resolutionOf(stream: StreamItem): Int =
        com.nuvio.app.features.debrid.DebridStreamMetadata
            .facts(stream, com.nuvio.app.features.debrid.DebridStreamPreferences()).resolution.value
}
