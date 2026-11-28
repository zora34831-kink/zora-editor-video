package com.zora.editor

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import android.widget.FrameLayout

private val Night = Color(0xFF071321)
private val Panel = Color(0xFF102337)
private val PanelLight = Color(0xFF18334A)
private val Cyan = Color(0xFF42DDF5)
private val Muted = Color(0xFF91A5B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ZoraEditorApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.media3.common.util.UnstableApi::class)
@Composable
private fun ZoraEditorApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var media by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var status by remember { mutableStateOf("Pilih beberapa foto dan video. Semua proses dilakukan di perangkat.") }
    var exporting by remember { mutableStateOf(false) }
    var exported by remember { mutableStateOf(false) }
    var quality by remember { mutableStateOf("1080p") }
    var ratio by remember { mutableStateOf("9:16") }
    var filter by remember { mutableStateOf("Normal") }
    var photoDuration by remember { mutableIntStateOf(4) }
    var soundtrack by remember { mutableStateOf<Uri?>(null) }
    var introTitle by remember { mutableStateOf("") }
    var overlayText by remember { mutableStateOf("") }
    var smartHighlights by remember { mutableStateOf(false) }

    val musicPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }
            soundtrack = uri
            status = "Musik latar dipilih dan akan diulang sepanjang video."
        }
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        val found = buildList {
            data?.clipData?.let { clip ->
                for (i in 0 until clip.itemCount) add(clip.getItemAt(i).uri)
            }
            data?.data?.let { add(it) }
        }.distinct()
        if (found.isNotEmpty()) {
            found.forEach { uri ->
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) { }
            }
            media = found
            exported = false
            status = "${found.size} media siap diproses. Urutan mengikuti pilihan di galeri."
        }
    }

    val firstVideo = remember(media) {
        media.firstOrNull { context.contentResolver.getType(it)?.startsWith("video/") == true }
    }
    val previewPlayer = remember(firstVideo) {
        firstVideo?.let {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(it))
                prepare()
                playWhenReady = false
            }
        }
    }
    DisposableEffect(previewPlayer) {
        onDispose { previewPlayer?.release() }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Night,
            surface = Panel,
            primary = Cyan,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Scaffold(containerColor = Night) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                contentPadding = PaddingValues(top = 26.dp, bottom = 36.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("ZORA", color = Cyan, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("EDITOR VIDEO", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                            Text("Cerita terbaikmu, dirangkai otomatis.", color = Muted)
                        }
                        Icon(Icons.Rounded.Movie, null, tint = Cyan, modifier = Modifier.size(46.dp))
                    }
                }

                item {
                    Box(
                        Modifier.fillMaxWidth()
                            .background(Brush.linearGradient(listOf(Color(0xFF1A4058), Panel)), RoundedCornerShape(28.dp))
                            .border(1.dp, Color.White.copy(alpha = .12f), RoundedCornerShape(28.dp))
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = Cyan, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(9.dp))
                                Text("AUTO EDIT", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.weight(1f))
                                Surface(color = Cyan.copy(alpha = .14f), shape = RoundedCornerShape(50)) {
                                    Text("OTOMATIS", color = Cyan, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(
                                "Gabungkan foto dan video menjadi satu MP4. Foto tampil 3,5 detik, video mempertahankan suara aslinya.",
                                color = Muted
                            )
                            Button(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                                        addCategory(Intent.CATEGORY_OPENABLE)
                                        type = "*/*"
                                        putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*"))
                                        putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                                    }
                                    picker.launch(intent)
                                },
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Night),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Rounded.Add, null)
                                Spacer(Modifier.width(8.dp))
                                Text("PILIH FOTO / VIDEO", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                item {
                    Column(
                        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(20.dp))
                            .border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(20.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("PENGATURAN AUTO EDIT", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Kualitas ekspor", color = Muted, style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("720p", "1080p").forEach { option ->
                                FilterChip(selected = quality == option, onClick = { quality = option },
                                    label = { Text(option) }, enabled = !exporting)
                            }
                        }
                        Text("Rasio video", color = Muted, style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("9:16", "16:9", "1:1").forEach { option ->
                                FilterChip(selected = ratio == option, onClick = { ratio = option },
                                    label = { Text(option) }, enabled = !exporting)
                            }
                        }
                        Text("Filter warna", color = Muted, style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Normal", "Hitam putih").forEach { option ->
                                FilterChip(selected = filter == option, onClick = { filter = option },
                                    label = { Text(option) }, enabled = !exporting)
                            }
                        }
                        Text("Judul pembuka (opsional)", color = Muted, style = MaterialTheme.typography.labelMedium)
                        OutlinedTextField(
                            value = introTitle,
                            onValueChange = { introTitle = it.take(48) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !exporting,
                            placeholder = { Text("Contoh: Liburan akhir tahun") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        Text("Judul dibuat sebagai opening card sebelum klip pertama.", color = Muted, style = MaterialTheme.typography.bodySmall)
                        Text("Teks di video (opsional)", color = Muted, style = MaterialTheme.typography.labelMedium)
                        OutlinedTextField(value = overlayText, onValueChange = { overlayText = it.take(64) }, modifier = Modifier.fillMaxWidth(), enabled = !exporting, placeholder = { Text("Tulis caption singkat...") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                        Text("Caption tampil sepanjang video.", color = Muted, style = MaterialTheme.typography.bodySmall)
                        Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("PILIH MOMEN TERBAIK", color = Color.White, fontWeight = FontWeight.SemiBold); Text("Analisis perubahan frame untuk memilih cuplikan paling aktif (maks. 12 detik).", color = Muted, style = MaterialTheme.typography.bodySmall) }; Switch(checked = smartHighlights, onCheckedChange = { smartHighlights = it }, enabled = !exporting) }
                        Text("Durasi setiap foto", color = Muted, style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 3, 4, 5, 7).forEach { seconds ->
                                FilterChip(selected = photoDuration == seconds, onClick = { photoDuration = seconds },
                                    label = { Text("${seconds}s") }, enabled = !exporting)
                            }
                        }
                        OutlinedButton(
                            onClick = { musicPicker.launch(arrayOf("audio/*")) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !exporting,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.MusicNote, null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (soundtrack == null) "TAMBAH MUSIK LATAR" else "GANTI MUSIK LATAR")
                        }
                        if (soundtrack != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Musik latar aktif", color = Cyan, modifier = Modifier.weight(1f))
                                TextButton(onClick = { soundtrack = null }, enabled = !exporting) { Text("Hapus") }
                            }
                        }
                        Text("Musik akan diulang mengikuti durasi video. Suara asli klip tetap dipertahankan.", color = Muted, style = MaterialTheme.typography.bodySmall)
                        Text("Pengaturan diterapkan saat video dirender.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                }

                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PhotoLibrary, null, tint = Cyan)
                        Spacer(Modifier.width(8.dp))
                        Text("MEDIA PROYEK", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Text("${media.size} item", color = Muted)
                    }
                }

                if (media.isEmpty()) {
                    item {
                        Box(
                            Modifier.fillMaxWidth().height(145.dp)
                                .background(Panel, RoundedCornerShape(22.dp))
                                .border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(22.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.VideoLibrary, null, tint = Muted, modifier = Modifier.size(34.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("Belum ada media", color = Muted)
                                Text("Pilih foto atau video dari galeri", color = Muted, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                } else {
                    itemsIndexed(media) { index, uri ->
                        val mime = context.contentResolver.getType(uri).orEmpty()
                        Row(
                            Modifier.fillMaxWidth()
                                .background(Panel, RoundedCornerShape(16.dp))
                                .border(1.dp, Color.White.copy(alpha = .06f), RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (mime.startsWith("video/")) Icons.Rounded.Movie else Icons.Rounded.PhotoLibrary,
                                null, tint = Cyan
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(if (mime.startsWith("video/")) "VIDEO ${index + 1}" else "FOTO ${index + 1}", color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text(uri.lastPathSegment?.substringAfterLast('/') ?: "Media dipilih", color = Muted, maxLines = 1, style = MaterialTheme.typography.bodySmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { if (index > 0) media = media.toMutableList().also { val item = it.removeAt(index); it.add(index - 1, item) } }, enabled = !exporting && index > 0) {
                                    Icon(Icons.Rounded.ArrowUpward, "Naikkan", tint = Cyan)
                                }
                                IconButton(onClick = { if (index < media.lastIndex) media = media.toMutableList().also { val item = it.removeAt(index); it.add(index + 1, item) } }, enabled = !exporting && index < media.lastIndex) {
                                    Icon(Icons.Rounded.ArrowDownward, "Turunkan", tint = Cyan)
                                }
                                IconButton(onClick = { media = media.toMutableList().also { it.removeAt(index) }; exported = false }, enabled = !exporting) {
                                    Icon(Icons.Rounded.Delete, "Hapus", tint = Color(0xFFFF7B83))
                                }
                            }
                        }
                    }
                }

                if (previewPlayer != null) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PlayCircle, null, tint = Cyan)
                            Spacer(Modifier.width(8.dp))
                            Text("PREVIEW VIDEO", fontWeight = FontWeight.Bold)
                        }
                        AndroidView(
                            factory = { viewContext ->
                                PlayerView(viewContext).apply {
                                    player = previewPlayer
                                    useController = true
                                    layoutParams = FrameLayout.LayoutParams(
                                        FrameLayout.LayoutParams.MATCH_PARENT,
                                        FrameLayout.LayoutParams.WRAP_CONTENT
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(220.dp)
                                .background(Color.Black, RoundedCornerShape(18.dp))
                        )
                        Text("Preview ini memutar video pertama yang dipilih. Hasil gabungan tersedia setelah ekspor.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                }

                item {
                    Button(
                        onClick = {
                            if (!exporting && media.isNotEmpty()) {
                                AutoEditEngine(context).export(
                                    sources = media,
                                    quality = quality,
                                    ratio = ratio,
                                    filter = filter,
                                    photoDurationSeconds = photoDuration,
                                    soundtrack = soundtrack,
                                    introTitle = introTitle,
                                    overlayText = overlayText,
                                    smartHighlights = smartHighlights,
                                    onStarted = {
                                        exporting = true
                                        exported = false
                                        status = "Sedang menyusun media dan merender MP4. Jangan tutup aplikasi dulu."
                                    },
                                    onSuccess = { uri ->
                                        exporting = false
                                        exported = true
                                        status = "Selesai! Video tersimpan di Galeri > Movies > ZORA EDITOR. (${uri.lastPathSegment ?: "MP4"})"
                                    },
                                    onFailure = { message ->
                                        exporting = false
                                        status = "Ekspor gagal: $message"
                                    }
                                )
                            }
                        },
                        enabled = media.isNotEmpty() && !exporting,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Cyan,
                            contentColor = Night,
                            disabledContainerColor = PanelLight,
                            disabledContentColor = Muted
                        ),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        if (exporting) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Night)
                            Spacer(Modifier.width(10.dp))
                            Text("SEDANG MEMBUAT VIDEO...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, null)
                            Spacer(Modifier.width(9.dp))
                            Text("BUAT VIDEO OTOMATIS", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (exporting) {
                    item {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = Cyan,
                            trackColor = PanelLight
                        )
                    }
                }

                item {
                    Row(
                        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(if (exported) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome, null, tint = if (exported) Cyan else Muted)
                        Spacer(Modifier.width(10.dp))
                        Text(status, color = if (exported) Color.White else Muted, style = MaterialTheme.typography.bodySmall)
                    }
                }

                item {
                    Text(
                        "Pemrosesan dilakukan langsung di perangkat. Hasil ekspor berupa MP4; waktu render bergantung pada jumlah, resolusi, dan durasi media.",
                        color = Muted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}
