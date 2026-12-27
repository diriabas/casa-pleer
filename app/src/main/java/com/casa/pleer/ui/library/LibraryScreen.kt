package com.casa.pleer.ui.library

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.casa.pleer.data.Playlist
import com.casa.pleer.data.PlaylistRepository
import com.casa.pleer.domain.Track
import com.casa.pleer.ui.components.Artwork
import com.casa.pleer.ui.components.CompactField
import com.casa.pleer.ui.theme.glass

private val AUDIO_PERMISSION =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

private data class TrackAction(val track: Track, val fromPlaylistId: String?)
private data class FolderInfo(val path: String, val name: String, val tracks: List<Track>)

@Composable
fun LibraryScreen(
    onTrackClick: (tracks: List<Track>, index: Int) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = viewModel(),
) {
    val context = LocalContext.current
    remember(context) { PlaylistRepository.init(context) }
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
            TextButton(onClick = onOpenSettings) { Text("Настройки") }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            when {
                !granted -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp),
                ) {
                    Text("Casa Pleer нужен доступ к аудиофайлам, чтобы собрать библиотеку.")
                    Button(onClick = { launcher.launch(AUDIO_PERMISSION) }) { Text("Разрешить доступ") }
                }
                else -> when (val s = state) {
                    LibraryState.Loading -> CircularProgressIndicator()
                    LibraryState.Empty -> Text("Музыка на устройстве не найдена.")
                    is LibraryState.Error -> Text("Ошибка: ${s.message}")
                    is LibraryState.Loaded -> LibraryContent(s.tracks, onTrackClick)
                }
            }
        }
    }
}

@Composable
private fun LibraryContent(tracks: List<Track>, onTrackClick: (List<Track>, Int) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("casa_settings", Context.MODE_PRIVATE) }
    var cols by remember {
        mutableIntStateOf(prefs.getInt("view_cols", if (prefs.getBoolean("tiles", false)) 2 else 0))
    }
    val playlists by PlaylistRepository.playlists.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var openFolder by rememberSaveable { mutableStateOf<String?>(null) }
    var openPlaylist by rememberSaveable { mutableStateOf<String?>(null) }
    var action by remember { mutableStateOf<TrackAction?>(null) }
    var pickTracks by remember { mutableStateOf<List<Track>?>(null) }
    var newFor by remember { mutableStateOf<List<Track>?>(null) }
    var showNew by remember { mutableStateOf(false) }
    var renameId by remember { mutableStateOf<String?>(null) }
    var deleteId by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = openFolder != null || openPlaylist != null) {
        openFolder = null
        openPlaylist = null
    }

    val folders = remember(tracks) {
        tracks.groupBy { it.folder }
            .map { (path, list) -> FolderInfo(path, path.substringAfterLast('/').ifBlank { "Корень" }, list) }
            .sortedBy { it.name.lowercase() }
    }
    val trackById = remember(tracks) { tracks.associateBy { it.id } }
    val folder = openFolder?.let { path -> folders.firstOrNull { it.path == path } }
    val playlist = openPlaylist?.let { id -> playlists.firstOrNull { it.id == id } }

    LaunchedEffect(playlist, openPlaylist) {
        if (openPlaylist != null && playlist == null) openPlaylist = null
    }

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    Column(Modifier.fillMaxSize()) {
        when {
            folder != null -> {
                DetailHeader(
                    title = folder.name,
                    subtitle = "${folder.path}\n${folder.tracks.size} ${trackWord(folder.tracks.size)}",
                    onBack = { openFolder = null },
                    onPlay = { if (folder.tracks.isNotEmpty()) onTrackClick(folder.tracks, 0) },
                    secondLabel = "＋ В плейлист",
                    onSecond = { pickTracks = folder.tracks },
                )
                TrackColumn(
                    folder.tracks,
                    Modifier.weight(1f),
                    cols,
                    onClick = { i -> onTrackClick(folder.tracks, i) },
                    onMenu = { action = TrackAction(it, null) },
                )
            }
            playlist != null -> {
                val list = playlist.trackIds.mapNotNull { trackById[it] }
                DetailHeader(
                    title = playlist.name,
                    subtitle = "${list.size} ${trackWord(list.size)}",
                    onBack = { openPlaylist = null },
                    onPlay = { if (list.isNotEmpty()) onTrackClick(list, 0) },
                    secondLabel = "Переименовать",
                    onSecond = { renameId = playlist.id },
                )
                if (list.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("Плейлист пуст. Добавляйте треки через ⋮ во вкладках «Все» и «Папки».")
                    }
                } else {
                    TrackColumn(
                        list,
                        Modifier.weight(1f),
                        cols,
                        onClick = { i -> onTrackClick(list, i) },
                        onMenu = { action = TrackAction(it, playlist.id) },
                    )
                }
            }
            else -> {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf("Все", "Папки", "Плейлисты").forEachIndexed { i, title ->
                        FilterChip(selected = tab == i, onClick = { tab = i }, label = { Text(title) })
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        when (cols) {
                            0 -> "☰"
                            2 -> "▦ 2"
                            else -> "▦ 3"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier
                            .clickable {
                                cols = when (cols) {
                                    0 -> 2
                                    2 -> 3
                                    else -> 0
                                }
                                prefs.edit().putInt("view_cols", cols).apply()
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                when (tab) {
                    0 -> AllTracks(tracks, cols, onTrackClick) { action = TrackAction(it, null) }
                    1 -> FolderList(folders, cols) { openFolder = it }
                    else -> PlaylistList(
                        playlists = playlists,
                        cols = cols,
                        onOpen = { openPlaylist = it },
                        onNew = { showNew = true },
                        onRename = { renameId = it },
                        onDelete = { deleteId = it },
                    )
                }
            }
        }
    }

    action?.let { a ->
        AlertDialog(
            onDismissRequest = { action = null },
            title = { Text(a.track.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Column {
                    TextButton(onClick = {
                        pickTracks = listOf(a.track)
                        action = null
                    }) { Text("Добавить в плейлист") }
                    if (a.fromPlaylistId != null) {
                        TextButton(onClick = {
                            PlaylistRepository.removeTrack(a.fromPlaylistId, a.track.id)
                            action = null
                        }) { Text("Убрать из плейлиста") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { action = null }) { Text("Закрыть") } },
        )
    }

    pickTracks?.let { list ->
        AlertDialog(
            onDismissRequest = { pickTracks = null },
            title = { Text("Добавить в плейлист") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TextButton(onClick = {
                        newFor = list
                        pickTracks = null
                    }) { Text("＋ Новый плейлист") }
                    playlists.forEach { p ->
                        TextButton(onClick = {
                            PlaylistRepository.addTracks(p.id, list.map { it.id })
                            toast("Добавлено в «${p.name}»")
                            pickTracks = null
                        }) { Text("${p.name} (${p.trackIds.size})") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickTracks = null }) { Text("Отмена") } },
        )
    }

    if (showNew) {
        NameDialog(
            title = "Новый плейлист",
            initial = "",
            confirmLabel = "Создать",
            onConfirm = {
                PlaylistRepository.create(it)
                showNew = false
            },
            onDismiss = { showNew = false },
        )
    }

    newFor?.let { list ->
        NameDialog(
            title = "Новый плейлист",
            initial = "",
            confirmLabel = "Создать",
            onConfirm = { name ->
                val id = PlaylistRepository.create(name)
                PlaylistRepository.addTracks(id, list.map { it.id })
                toast("Добавлено в «$name»")
                newFor = null
            },
            onDismiss = { newFor = null },
        )
    }

    renameId?.let { id ->
        NameDialog(
            title = "Переименовать плейлист",
            initial = playlists.firstOrNull { it.id == id }?.name.orEmpty(),
            confirmLabel = "Сохранить",
            onConfirm = {
                PlaylistRepository.rename(id, it)
                renameId = null
            },
            onDismiss = { renameId = null },
        )
    }

    deleteId?.let { id ->
        val name = playlists.firstOrNull { it.id == id }?.name.orEmpty()
        AlertDialog(
            onDismissRequest = { deleteId = null },
            title = { Text("Удалить плейлист?") },
            text = { Text("«$name» будет удалён. Сами песни останутся на устройстве.") },
            confirmButton = {
                TextButton(onClick = {
                    PlaylistRepository.delete(id)
                    deleteId = null
                }) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { deleteId = null }) { Text("Отмена") } },
        )
    }
}

@Composable
private fun AllTracks(
    tracks: List<Track>,
    cols: Int,
    onTrackClick: (List<Track>, Int) -> Unit,
    onMenu: (Track) -> Unit,
) {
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
    Column(Modifier.fillMaxSize()) {
        CompactField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Поиск",
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            trailing = {
                if (query.isNotEmpty()) {
                    Text(
                        "✕",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.clickable { query = "" }.padding(start = 8.dp),
                    )
                }
            },
        )
        if (filtered.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Ничего не найдено.")
            }
        } else {
            TrackColumn(
                filtered,
                Modifier.weight(1f),
                cols,
                onClick = { i -> onTrackClick(filtered, i) },
                onMenu = onMenu,
            )
        }
    }
}

@Composable
private fun TrackColumn(
    tracks: List<Track>,
    modifier: Modifier,
    cols: Int,
    onClick: (Int) -> Unit,
    onMenu: (Track) -> Unit,
) {
    if (cols > 0) {
        val small = cols >= 3
        LazyVerticalGrid(
            columns = GridCells.Fixed(cols),
            modifier = modifier.fillMaxWidth(),
            contentPadding = PaddingValues(if (small) 6.dp else 8.dp),
        ) {
            gridItemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                Column(
                    Modifier
                        .padding(if (small) 3.dp else 4.dp)
                        .fillMaxWidth()
                        .glass(RoundedCornerShape(if (small) 12.dp else 16.dp))
                        .clickable { onClick(index) }
                        .padding(if (small) 6.dp else 8.dp),
                ) {
                    Artwork(
                        track.artworkUri,
                        Modifier.fillMaxWidth().aspectRatio(1f),
                        shape = RoundedCornerShape(if (small) 8.dp else 12.dp),
                    )
                    Spacer(Modifier.size(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                track.title,
                                style = if (small) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                track.artist.ifBlank { " " },
                                style = if (small) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            "⋮",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.clickable { onMenu(track) }.padding(horizontal = if (small) 4.dp else 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    } else {
        LazyColumn(modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                ListItem(
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .glass(RoundedCornerShape(16.dp))
                        .clickable { onClick(index) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    leadingContent = { Artwork(track.artworkUri, Modifier.size(48.dp)) },
                    headlineContent = { Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = {
                        Text(
                            listOf(track.artist, track.album).filter { it.isNotBlank() }.joinToString(" • "),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(formatDuration(track.durationMs))
                            Text(
                                "⋮",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.clickable { onMenu(track) }.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    },
                )
            }
        }
    }
}

private fun tileHeight(cols: Int): Dp = if (cols >= 3) 124.dp else 150.dp

@Composable
private fun TileBody(emoji: String, name: String, subtitle: String, cols: Int) {
    val small = cols >= 3
    Column(
        Modifier.fillMaxSize().padding(if (small) 8.dp else 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(emoji, style = if (small) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displaySmall)
        Spacer(Modifier.size(4.dp))
        Text(
            name,
            style = if (small) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
            maxLines = 2,
            minLines = 2,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
        )
        Text(subtitle, style = if (small) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun FolderList(folders: List<FolderInfo>, cols: Int, onOpen: (String) -> Unit) {
    if (cols > 0) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(cols),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(8.dp),
        ) {
            gridItems(folders, key = { it.path }) { f ->
                Box(
                    Modifier
                        .padding(4.dp)
                        .fillMaxWidth()
                        .height(tileHeight(cols))
                        .glass(RoundedCornerShape(16.dp))
                        .clickable { onOpen(f.path) },
                ) {
                    TileBody("📁", f.name, "${f.tracks.size} ${trackWord(f.tracks.size)}", cols)
                }
            }
        }
    } else {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 4.dp)) {
            items(folders, key = { it.path }) { f ->
                GlassCard(onClick = { onOpen(f.path) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📁", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(f.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(f.path, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(f.tracks.size.toString())
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistList(
    playlists: List<Playlist>,
    cols: Int,
    onOpen: (String) -> Unit,
    onNew: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Button(onClick = onNew, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text("＋ Новый плейлист")
        }
        if (playlists.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("Плейлистов пока нет. Создайте первый или добавьте трек через ⋮.")
            }
        } else if (cols > 0) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(8.dp),
            ) {
                gridItems(playlists, key = { it.id }) { p ->
                    Box(
                        Modifier
                            .padding(4.dp)
                            .fillMaxWidth()
                            .height(tileHeight(cols))
                            .glass(RoundedCornerShape(16.dp))
                            .clickable { onOpen(p.id) },
                    ) {
                        TileBody("🎵", p.name, "${p.trackIds.size} ${trackWord(p.trackIds.size)}", cols)
                        Box(Modifier.align(Alignment.TopEnd)) {
                            PlaylistMenu(onRename = { onRename(p.id) }, onDelete = { onDelete(p.id) })
                        }
                    }
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
                items(playlists, key = { it.id }) { p ->
                    GlassCard(onClick = { onOpen(p.id) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🎵", style = MaterialTheme.typography.headlineSmall)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${p.trackIds.size} ${trackWord(p.trackIds.size)}", style = MaterialTheme.typography.bodySmall)
                            }
                            PlaylistMenu(onRename = { onRename(p.id) }, onDelete = { onDelete(p.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistMenu(onRename: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Text(
            "⋮",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.clickable { menu = true }.padding(horizontal = 10.dp, vertical = 6.dp),
        )
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text("Переименовать") },
                onClick = {
                    menu = false
                    onRename()
                },
            )
            DropdownMenuItem(
                text = { Text("Удалить") },
                onClick = {
                    menu = false
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun DetailHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    secondLabel: String,
    onSecond: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        TextButton(onClick = onBack) { Text("← Назад") }
        Text(title, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
        Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onPlay) { Text("▶ Играть") }
            TextButton(onClick = onSecond) { Text(secondLabel) }
        }
    }
}

@Composable
private fun GlassCard(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .glass(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) { content() }
}

@Composable
private fun NameDialog(
    title: String,
    initial: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            CompactField(
                value = name,
                onValueChange = { name = it },
                placeholder = "Название",
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = {
                val n = name.trim()
                if (n.isNotEmpty()) onConfirm(n)
            }) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

private fun trackWord(n: Int): String {
    val m100 = n % 100
    val m10 = n % 10
    return when {
        m100 in 11..14 -> "треков"
        m10 == 1 -> "трек"
        m10 in 2..4 -> "трека"
        else -> "треков"
    }
}

private fun formatDuration(ms: Long): String {
    val total = ms / 1000
    return "%d:%02d".format(total / 60, total % 60)
}
