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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val Night = Color(0xFF071321)
private val Panel = Color(0xFF102337)
private val Cyan = Color(0xFF42DDF5)
private val Muted = Color(0xFF91A5B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ZoraEditorApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ZoraEditorApp() {
    var media by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var status by remember { mutableStateOf("Pilih foto dan video untuk memulai proyek.") }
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
            media = found
            status = "${found.size} media berhasil ditambahkan. Siap disusun."
        }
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
                contentPadding = PaddingValues(top = 28.dp, bottom = 32.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("ZORA", color = Cyan, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("EDITOR", color = Color.White, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
                            Text("Bikin video dari momen terbaikmu.", color = Muted)
                        }
                        Icon(Icons.Rounded.Movie, null, tint = Cyan, modifier = Modifier.size(48.dp))
                    }
                }
                item {
                    Box(
                        Modifier.fillMaxWidth()
                            .background(Brush.linearGradient(listOf(Color(0xFF173B53), Panel)), RoundedCornerShape(28.dp))
                            .border(1.dp, Color.White.copy(alpha = .10f), RoundedCornerShape(28.dp))
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = Cyan, modifier = Modifier.size(30.dp))
                            Text("AUTO EDIT", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Pilih foto dan video. ZORA akan menyiapkan proyek untuk proses penyusunan otomatis.", color = Muted)
                            Button(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                                        addCategory(Intent.CATEGORY_OPENABLE)
                                        type = "*/*"
                                        putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*"))
                                        putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                                    }
                                    picker.launch(intent)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Night)
                            ) {
                                Icon(Icons.Rounded.Add, null)
                                Spacer(Modifier.width(8.dp))
                                Text("PILIH FOTO / VIDEO", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PhotoLibrary, null, tint = Cyan)
                        Spacer(Modifier.width(8.dp))
                        Text("MEDIA DIPILIH", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Text("${media.size} item", color = Muted)
                    }
                }
                if (media.isEmpty()) {
                    item {
                        Box(
                            Modifier.fillMaxWidth().height(130.dp)
                                .background(Panel, RoundedCornerShape(22.dp))
                                .border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(22.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.VideoLibrary, null, tint = Muted, modifier = Modifier.size(32.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("Belum ada media", color = Muted)
                            }
                        }
                    }
                } else {
                    items(media) { uri ->
                        Text(uri.lastPathSegment ?: uri.toString(), color = Color.White, maxLines = 1)
                    }
                }
                item {
                    Text(status, color = Muted, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Fondasi import media sudah tersedia. Mesin Auto Edit dan export MP4 akan dibangun pada tahap berikutnya.",
                        color = Muted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}
