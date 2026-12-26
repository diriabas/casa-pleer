package com.casa.pleer.ui.library

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.casa.pleer.domain.Track
import com.casa.pleer.ui.components.Artwork
import com.casa.pleer.ui.theme.glass

private val AUDIO_PERMISSION =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

@Composable
fun LibraryScreen(
    onTrackClick: (tracks: List<Track>, index: Int) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = viewModel(),
) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, AUDIO_PERMISSION) == PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    val state by viewModel.state.collectAsState()
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }

    LaunchedEffect(granted) { if (granted) viewModel.refresh() }

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Casa Pleer v$versionName", style = MaterialTheme.typography.labelSmall)
            TextButton(onClick = onOpenSettings) { Text("Settings") }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            when {
                !granted -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp),
                ) {
                    Text("Casa Pleer needs access to your audio files to build the library.")
                    Button(onClick = { launcher.launch(AUDIO_PERMISSION) }) { Text("Grant access") }
                }
                else -> when (val s = state) {
                    LibraryState.Loading -> CircularProgressIndicator()
                    LibraryState.Empty -> Text("No music found on this device.")
                    is LibraryState.Error -> Text("Error: ${s.message}")
                    is LibraryState.Loaded -> TrackList(s.tracks, onTrackClick)
                }
            }
        }
    }
}

@Composable
private fun TrackList(tracks: List<Track>, onTrackClick: (List<Track>, Int) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(tracks, query) {
        val q = query.trim()
        if (q.isEmpty()) tracks
        else tracks.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true) ||
                it.album.contains(q, ignoreCase = true)
        }
    }
    val onS = MaterialTheme.colorScheme.onSurface
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            placeholder = { Text("Search title, artist, album") },
            trailingIcon = {
                if (query.isNotEmpty()) TextButton(onClick = { query = "" }) { Text("Clear") }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = onS.copy(alpha = 0.10f),
                unfocusedContainerColor = onS.copy(alpha = 0.07f),
                focusedBorderColor = onS.copy(alpha = 0.7f),
                unfocusedBorderColor = onS.copy(alpha = 0.3f),
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        )
        if (filtered.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Nothing found.")
            }
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                itemsIndexed(filtered, key = { _, t -> t.id }) { index, track ->
                    ListItem(
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .glass(RoundedCornerShape(16.dp))
                            .clickable { onTrackClick(filtered, index) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        leadingContent = { Artwork(track.artworkUri, Modifier.size(48.dp)) },
                        headlineContent = { Text(track.title, maxLines = 1) },
                        supportingContent = {
                            Text(
                                listOf(track.artist, track.album).filter { it.isNotBlank() }.joinToString(" • "),
                                maxLines = 1,
                            )
                        },
                        trailingContent = { Text(formatDuration(track.durationMs)) },
                    )
                }
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val total = ms / 1000
    return "%d:%02d".format(total / 60, total % 60)
}
