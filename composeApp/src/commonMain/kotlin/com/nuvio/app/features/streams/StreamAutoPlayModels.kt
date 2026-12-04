package com.nuvio.app.features.streams

enum class StreamAutoPlayMode {
    MANUAL,
    FIRST_STREAM,
    REGEX_MATCH,
    /** The best source by the Quality rules (Settings › Playback › Stream Auto-play › Quality rules). */
    QUALITY_RANK,
    /** English or Dutch, fits the connection, cached first, sharpest: the top of the best-first list. */
    SMART,
}

enum class StreamAutoPlaySource {
    ALL_SOURCES,
    INSTALLED_ADDONS_ONLY,
    ENABLED_PLUGINS_ONLY,
}
