package com.nuvio.app.features.streams

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StreamQuickPickTest {

    private fun stream(title: String, cached: Boolean = false, subtitles: List<StreamSubtitle> = emptyList()) = StreamItem(
        name = "Addon",
        title = title,
        url = "https://example.com/${title.hashCode()}",
        addonName = "Addon",
        addonId = "addon",
        externalSubtitles = subtitles,
        debridCacheStatus = if (cached) StreamDebridCacheStatus("rd", "RD", StreamDebridCacheState.CACHED) else null,
    )

    private val uhdDv = stream("Movie.2024.2160p.WEB-DL.DV.HDR.Atmos.HEVC-GRP")
    private val fhdDutch = stream("Movie.2024.1080p.BluRay.NL.DDP5.1.x264-GRP")
    private val hd = stream("Movie.2024.720p.WEBRip.x264-GRP")
    private val nlSubbed = stream("Movie 2024 1080p WEB-DL NLsubs")

    @Test
    fun factsReadResolutionPictureAndAudioFromTheReleaseName() {
        val facts = StreamQuickFacts.of(uhdDv)

        assertEquals(listOf("4K", "DV", "Atmos"), facts.labels)
        assertTrue(facts.isUhd)
        assertTrue(facts.isHdr)
        assertFalse(facts.hasDutchAudio)
    }

    @Test
    fun dutchAudioAndDutchSubtitlesAreToldApart() {
        assertTrue(StreamQuickFacts.of(fhdDutch).hasDutchAudio)
        assertFalse(StreamQuickFacts.of(fhdDutch).hasDutchSubs)
        assertTrue(StreamQuickFacts.of(nlSubbed).hasDutchSubs)
        assertFalse(StreamQuickFacts.of(nlSubbed).hasDutchAudio)
    }

    @Test
    fun aDutchSubtitleTrackTheSourceProvidesCountsAsDutchSubs() {
        val withSubs = stream("Movie.1080p", subtitles = listOf(StreamSubtitle(url = "https://example.com/s.srt", language = "nld")))

        assertTrue(StreamQuickFacts.of(withSubs).hasDutchSubs)
    }

    @Test
    fun cachedSourcesGetTheLightningLabel() {
        assertTrue("⚡" in StreamQuickFacts.of(stream("Movie.1080p", cached = true)).labels)
    }

    @Test
    fun filtersKeepOnlySourcesThatMatchEveryChosenFilter() {
        val all = listOf(uhdDv, fhdDutch, hd, nlSubbed)

        assertEquals(listOf(fhdDutch, nlSubbed), StreamQuickPick.filter(all, setOf(StreamQuickFilter.FULL_HD)))
        assertEquals(listOf(fhdDutch), StreamQuickPick.filter(all, setOf(StreamQuickFilter.FULL_HD, StreamQuickFilter.DUTCH_AUDIO)))
        assertEquals(all, StreamQuickPick.filter(all, emptySet()))
    }

    @Test
    fun onlyFiltersThatNarrowTheListAreOffered() {
        assertEquals(listOf(StreamQuickFilter.FULL_HD, StreamQuickFilter.DUTCH_AUDIO), StreamQuickPick.availableFilters(listOf(fhdDutch, hd)))
        assertFalse(StreamQuickFilter.FULL_HD in StreamQuickPick.availableFilters(listOf(fhdDutch, nlSubbed)))
    }

    @Test
    fun bestIsTheFirstCachedSourceWhenThereIsOne() {
        val cachedHd = stream("Movie.720p", cached = true)

        assertEquals(cachedHd, StreamQuickPick.best(listOf(uhdDv, cachedHd, fhdDutch)))
        assertNull(StreamQuickPick.best(emptyList()))
    }

    @Test
    fun onlyEnglishAndDutchSourcesAreWanted() {
        assertTrue(StreamQuickPick.isWantedLanguage(stream("Movie.2024.1080p.WEB-DL.ENG.x264")))
        assertTrue(StreamQuickPick.isWantedLanguage(fhdDutch))
        assertTrue(StreamQuickPick.isWantedLanguage(uhdDv)) // names no language: nearly always English
        assertTrue(StreamQuickPick.isWantedLanguage(stream("Movie.2024.1080p.MULTI.x264")))
        assertFalse(StreamQuickPick.isWantedLanguage(stream("Movie.2024.1080p.WEB-DL.Portuguese.x264")))
        assertFalse(StreamQuickPick.isWantedLanguage(stream("Movie.2024.1080p.Hindi.x264")))
    }

    @Test
    fun arrangeDropsOtherLanguagesAndPutsTheBestFirstInOneList() {
        val portuguese = stream("Movie.2024.2160p.WEB-DL.Portuguese.x264")
        val groups = listOf(
            AddonStreamGroup("A", "a", listOf(hd, portuguese)),
            AddonStreamGroup("B", "b", listOf(fhdDutch), isLoading = true),
        )

        val arranged = StreamQuickPick.arrange(groups, combined = true, label = "Best")

        assertEquals(1, arranged.size)
        assertEquals(StreamQuickPick.BEST_FIRST_ID, arranged.single().addonId)
        assertEquals(listOf(fhdDutch, hd), arranged.single().streams)
        assertTrue(arranged.single().isLoading)
    }

    @Test
    fun arrangeKeepsEveryLanguageWhenNoneIsEnglishOrDutch() {
        val portuguese = stream("Movie.2024.1080p.Portuguese.x264")
        val spanish = stream("Movie.2024.720p.Spanish.x264")

        val arranged = StreamQuickPick.arrange(listOf(AddonStreamGroup("A", "a", listOf(spanish, portuguese))), combined = false, label = "Best")

        assertEquals(listOf(portuguese, spanish), arranged.single().streams)
    }

    @Test
    fun anAddonWithOnlyOtherLanguagesShowsNothingWhenAnotherAddonHasEnglish() {
        val portuguese = stream("Movie.2024.1080p.Portuguese.x264")

        val arranged = StreamQuickPick.arrange(
            listOf(AddonStreamGroup("A", "a", listOf(portuguese))),
            combined = false,
            label = "Best",
            everySource = listOf(portuguese, hd),
        )

        assertTrue(arranged.single().streams.isEmpty())
    }

    @Test
    fun aStreamTooHeavyForTheConnectionGoesBelowOneThatFitsEvenWhenCached() {
        val heavyCached = stream("Movie.2024.2160p.REMUX", cached = true).copy(behaviorHints = StreamBehaviorHints(videoSize = 20_000_000_000L))
        val light = stream("Movie.2024.1080p.WEB-DL").copy(behaviorHints = StreamBehaviorHints(videoSize = 2_000_000_000L))
        // 60 minutes on a 10 Mbps line: about 3 GB is the most that plays without buffering.
        val fit = StreamConnectionFit(runtimeMinutes = 60, connectionMbps = 10.0)

        assertEquals(listOf(light, heavyCached), StreamQuickPick.bestFirst(listOf(heavyCached, light), fit))
        assertEquals(listOf(heavyCached, light), StreamQuickPick.bestFirst(listOf(heavyCached, light)))
    }

    @Test
    fun pinnedSourcesComeFirstInTheirOwnBestOrder() {
        val pinnedHd = stream("Movie.720p").copy(addonName = "Favourite")
        val pinnedFhd = stream("Movie.1080p").copy(addonName = "Favourite")

        assertEquals(listOf(pinnedFhd, pinnedHd, uhdDv), StreamQuickPick.bestFirst(listOf(uhdDv, pinnedHd, pinnedFhd), pinned = setOf("Favourite")))
    }

    @Test
    fun searchNeedsEveryTermAnywhereInTheStream() {
        assertTrue(StreamSearch.matches(uhdDv, "2160 hevc"))
        assertTrue(StreamSearch.matches(uhdDv, "4k atmos"))
        assertTrue(StreamSearch.matches(fhdDutch, ""))
        assertFalse(StreamSearch.matches(uhdDv, "1080 hevc"))
    }

    @Test
    fun storedPinsSurviveAndDamagedOnesAreEmpty() {
        assertEquals(setOf("A", "B"), StreamPins.decode("[\"A\",\"B\"]"))
        assertTrue(StreamPins.decode("nonsense").isEmpty())
        assertTrue(StreamPins.decode(null).isEmpty())
    }

    @Test
    fun cachedSourcesStartFirstEvenWhenAnotherIsSharper() {
        val cachedHd = stream("Movie.720p", cached = true)

        assertEquals(listOf(cachedHd, uhdDv, fhdDutch), StreamQuickPick.bestFirst(listOf(uhdDv, fhdDutch, cachedHd)))
    }

    @Test
    fun withoutACachedSourceBestIsTheSharpestAndTheEarliestOnATie() {
        val unknown = stream("AniZone Multi")
        val secondFhd = stream("Movie.2024.1080p.WEB-DL.x264-OTHER")

        assertEquals(fhdDutch, StreamQuickPick.best(listOf(unknown, hd, fhdDutch, secondFhd)))
        assertEquals(uhdDv, StreamQuickPick.best(listOf(fhdDutch, uhdDv)))
    }
}
