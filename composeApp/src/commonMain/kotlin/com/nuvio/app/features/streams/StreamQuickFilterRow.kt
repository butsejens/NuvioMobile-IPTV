package com.nuvio.app.features.streams

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.stream_quick_filter_cached
import nuvio.composeapp.generated.resources.stream_quick_filter_dutch_audio
import nuvio.composeapp.generated.resources.stream_quick_filter_dutch_subs
import nuvio.composeapp.generated.resources.stream_quick_filter_full_hd
import nuvio.composeapp.generated.resources.stream_quick_filter_hdr
import nuvio.composeapp.generated.resources.stream_quick_filter_uhd
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val StreamQuickFilter.label: StringResource
    get() = when (this) {
        StreamQuickFilter.UHD -> Res.string.stream_quick_filter_uhd
        StreamQuickFilter.FULL_HD -> Res.string.stream_quick_filter_full_hd
        StreamQuickFilter.HDR -> Res.string.stream_quick_filter_hdr
        StreamQuickFilter.DUTCH_AUDIO -> Res.string.stream_quick_filter_dutch_audio
        StreamQuickFilter.DUTCH_SUBS -> Res.string.stream_quick_filter_dutch_subs
        StreamQuickFilter.CACHED -> Res.string.stream_quick_filter_cached
    }

/** One row of on/off chips (4K, NL-audio, In cache…); several can be on at once. */
@Composable
internal fun StreamQuickFilterRow(
    filters: List<StreamQuickFilter>,
    active: Set<StreamQuickFilter>,
    onToggle: (StreamQuickFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        items(filters, key = { it.name }) { filter ->
            FilterChip(
                selected = filter in active,
                onClick = { onToggle(filter) },
                label = { Text(stringResource(filter.label)) },
            )
        }
    }
}
