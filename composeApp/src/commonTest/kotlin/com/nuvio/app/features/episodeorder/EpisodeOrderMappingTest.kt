package com.nuvio.app.features.episodeorder

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EpisodeOrderMappingTest {

    // Firefly's DVD order from TMDB (trimmed): the pilot "Serenity" (aired S1E11) comes first.
    private val fireflyDvd = """
        {"id":"6463b4890f3655011907aac2","name":"DVD Order","groups":[
          {"order":1,"name":"Season 1","episodes":[
            {"order":0,"season_number":1,"episode_number":11,"name":"Serenity"},
            {"order":1,"season_number":1,"episode_number":1,"name":"The Train Job"},
            {"order":2,"season_number":1,"episode_number":2,"name":"Bushwhacked"}]},
          {"order":0,"name":"Specials","episodes":[
            {"order":0,"season_number":0,"episode_number":4,"name":"Making of"}]}
        ]}
    """.trimIndent()

    @Test
    fun parsesATmdbEpisodeGroupIntoOriginalToOrderedNumbers() {
        val order = EpisodeOrderMapping.parseTmdbGroup(fireflyDvd)

        assertEquals("6463b4890f3655011907aac2", order.groupId)
        assertEquals("DVD Order", order.name)
        assertEquals(1 to 1, order.numbersFor(1, 11))
        assertEquals(1 to 2, order.numbersFor(1, 1))
        assertEquals(0 to 1, order.numbersFor(0, 4))
    }

    @Test
    fun remapsTheAddonVideoIdAndNumbersForAMappedEpisode() {
        val order = EpisodeOrderMapping.parseTmdbGroup(fireflyDvd)

        assertEquals(EpisodeRequest("tt0303461:1:1", 1, 1), EpisodeOrderMapping.remap("tt0303461:1:11", 1, 11, order))
    }

    @Test
    fun leavesAnEpisodeTheOrderDoesNotListUnchanged() {
        val order = EpisodeOrderMapping.parseTmdbGroup(fireflyDvd)

        assertEquals(EpisodeRequest("tt0303461:1:14", 1, 14), EpisodeOrderMapping.remap("tt0303461:1:14", 1, 14, order))
    }

    @Test
    fun takesSeasonAndEpisodeFromTheVideoIdWhenTheyAreMissing() {
        val order = EpisodeOrderMapping.parseTmdbGroup(fireflyDvd)

        assertEquals(EpisodeRequest("tt0303461:1:3", 1, 3), EpisodeOrderMapping.remap("tt0303461:1:2", null, null, order))
    }

    @Test
    fun seriesKeyIsTheIdBeforeTheSeasonForImdbAndTmdbIdsOnly() {
        assertEquals("tt0303461", EpisodeOrderMapping.seriesKey("tt0303461:1:11"))
        assertEquals("tmdb:1437", EpisodeOrderMapping.seriesKey("tmdb:1437:1:11"))
        assertNull(EpisodeOrderMapping.seriesKey("tt0303461"))
        assertNull(EpisodeOrderMapping.seriesKey("kitsu:1:5"))
    }

    @Test
    fun storedOrdersSurviveEncodeAndDecode() {
        val orders = mapOf("tt0303461" to EpisodeOrderMapping.parseTmdbGroup(fireflyDvd))

        assertEquals(orders, EpisodeOrderMapping.decode(EpisodeOrderMapping.encode(orders)))
    }

    @Test
    fun decodeReturnsNothingForDamagedData() {
        assertTrue(EpisodeOrderMapping.decode("not json").isEmpty())
        assertTrue(EpisodeOrderMapping.decode(null).isEmpty())
    }

    @Test
    fun groupListKeepsOnlyOrdersWithEpisodes() {
        val body = """{"results":[{"id":"a","name":"DVD Order","episode_count":23},{"id":"b","name":"Empty","episode_count":0}]}"""

        assertEquals(listOf(EpisodeOrderOption("a", "DVD Order", 23)), EpisodeOrderMapping.parseTmdbGroupList(body))
    }
}
