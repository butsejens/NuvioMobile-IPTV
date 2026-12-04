package com.nuvio.app.features.episodeorder

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.episode_order_close
import nuvio.composeapp.generated.resources.episode_order_count
import nuvio.composeapp.generated.resources.episode_order_default
import nuvio.composeapp.generated.resources.episode_order_failed
import nuvio.composeapp.generated.resources.episode_order_loading
import nuvio.composeapp.generated.resources.episode_order_none
import nuvio.composeapp.generated.resources.episode_order_subtitle
import nuvio.composeapp.generated.resources.episode_order_title
import org.jetbrains.compose.resources.stringResource

/** The series page that is open, so its action row can offer the episode order. */
internal object EpisodeOrderHost {
    val seriesKey = MutableStateFlow<String?>(null)

    /** "tt…" or "tmdb:…" for a series TMDB can look up; null for movies, other catalogs, or no TMDB key. */
    fun keyFor(id: String, type: String, imdbId: String?): String? {
        if (!EpisodeOrderRepository.isAvailable) return null
        val kind = type.lowercase()
        if (kind != "series" && kind != "tv") return null
        return imdbId?.takeIf { it.startsWith("tt") }
            ?: id.takeIf { it.startsWith("tt") }
            ?: id.takeIf { it.startsWith("tmdb:") }
    }
}

@Composable
internal fun EpisodeOrderDialog(seriesKey: String, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val chosen by EpisodeOrderRepository.orders.collectAsState()
    val current = chosen[seriesKey]
    val options by produceState<List<EpisodeOrderOption>?>(null, seriesKey) {
        value = EpisodeOrderRepository.options(seriesKey)
    }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    fun pick(option: EpisodeOrderOption?) {
        if (busy) return
        if (option == null) {
            EpisodeOrderRepository.clear(seriesKey)
            onDismiss()
            return
        }
        busy = true
        failed = false
        scope.launch {
            val saved = EpisodeOrderRepository.choose(seriesKey, option)
            busy = false
            if (saved) onDismiss() else failed = true
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.episode_order_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(Res.string.episode_order_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                val loaded = options
                if (loaded == null) {
                    Text(stringResource(Res.string.episode_order_loading))
                    return@Column
                }
                OrderRow(stringResource(Res.string.episode_order_default), current == null, !busy) { pick(null) }
                loaded.forEach { option ->
                    OrderRow(
                        label = option.name + " · " + stringResource(Res.string.episode_order_count, option.episodeCount),
                        selected = current?.groupId == option.groupId,
                        enabled = !busy,
                    ) { pick(option) }
                }
                if (loaded.isEmpty()) Text(stringResource(Res.string.episode_order_none))
                if (failed) Text(stringResource(Res.string.episode_order_failed), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.episode_order_close)) }
        },
    )
}

@Composable
private fun OrderRow(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Text(label, modifier = Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodyLarge)
    }
}
