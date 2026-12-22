package com.example.ui.screens

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.WallpaperItem
import com.example.data.local.ImportedWallpaperEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalLqsColors
import com.example.wallpaper.LqsLiveWallpaperService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WallpaperScreen(
    builtInWallpapers: List<WallpaperItem>,
    importedWallpapers: List<ImportedWallpaperEntity>,
    favoriteIds: List<String>,
    onToggleFavorite: (String) -> Unit,
    onAddImported: (String, String) -> Unit,
    onRemoveImported: (String) -> Unit,
    onLogAction: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val extra = LocalLqsColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedCategory by remember { mutableStateOf("all") }
    var previewItem by remember { mutableStateOf<WallpaperItem?>(null) }

    // Play-policy compliant zero-permission Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Non-persistable URI still works for immediate preview/apply
            }
            val label = "Import ${importedWallpapers.size + 1}"
            onAddImported(label, uri.toString())
        }
    }

    val allItems = remember(builtInWallpapers, importedWallpapers) {
        builtInWallpapers + importedWallpapers.map { imp ->
            WallpaperItem(
                id = imp.id,
                titleEn = imp.title,
                titleDe = imp.title,
                category = "imported",
                uriString = imp.uriString
            )
        }
    }

    val visibleItems = remember(allItems, selectedCategory, favoriteIds) {
        when (selectedCategory) {
            "live" -> allItems.filter { it.isLive }
            "static" -> allItems.filter { it.category == "static" }
            "favorites" -> allItems.filter { favoriteIds.contains(it.id) }
            "imported" -> allItems.filter { it.category == "imported" }
            else -> allItems
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 152.dp),
        modifier = modifier.fillMaxSize().testTag("wallpaper_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.wallTitle, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = s.wallSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("import_wallpaper_button")
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.wallImportPhoto)
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val cats = listOf(
                    "all" to s.wallCatAll,
                    "live" to s.wallCatLive,
                    "static" to s.wallCatStatic,
                    "favorites" to s.wallCatFavorites,
                    "imported" to s.wallCatImported
                )
                items(cats) { (id, label) ->
                    FilterChip(
                        selected = selectedCategory == id,
                        onClick = { selectedCategory = id },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("wall_cat_$id")
                    )
                }
            }
        }

        if (visibleItems.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                GlassCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wallpaper,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = if (selectedCategory == "favorites") s.wallEmptyFavorites else s.wallEmptyImported,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(visibleItems, key = { it.id }) { item ->
                val isFav = favoriteIds.contains(item.id)
                val title = if (s.languageCode == "de") item.titleDe else item.titleEn
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = extra.glassSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(item.accentHex).copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.64f)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { previewItem = item }
                        .testTag("wallpaper_card_${item.id}")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (item.drawableResId != null) {
                            Image(
                                painter = painterResource(id = item.drawableResId),
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (item.uriString != null) {
                            AsyncImage(
                                model = item.uriString,
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Subtle dark gradient scrim at bottom for readable text
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.82f))
                                    )
                                )
                        )

                        // Top badges & heart toggle (48dp touch target)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (item.isLive) {
                                StatusPill(text = "LIVE", color = MaterialTheme.colorScheme.primary)
                            } else {
                                Spacer(modifier = Modifier.width(1.dp))
                            }
                            IconButton(
                                onClick = {
                                    onToggleFavorite(item.id)
                                    Toast.makeText(
                                        context,
                                        if (isFav) s.wallFavoriteRemoved else s.wallFavoriteAdded,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            ) {
                                Box(
                                    modifier = Modifier.size(34.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = s.wallCatFavorites,
                                        tint = if (isFav) extra.danger else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Bottom title
                        Column(
                            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (item.isLive) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                                    Text("Canvas Engine", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    previewItem?.let { item ->
        val isFav = favoriteIds.contains(item.id)
        WallpaperPreviewDialog(
            item = item,
            isFavorite = isFav,
            onDismiss = { previewItem = null },
            onToggleFavorite = { onToggleFavorite(item.id) },
            onDeleteImported = if (item.category == "imported") {
                {
                    onRemoveImported(item.id)
                    previewItem = null
                }
            } else null,
            onApplyLive = {
                openLiveWallpaperChooser(context)
                onLogAction("WALLPAPER", "Opened Live Wallpaper chooser")
            },
            onApplyStatic = { flag ->
                scope.launch {
                    val ok = applyStaticWallpaper(context, item, flag)
                    Toast.makeText(
                        context,
                        if (ok) s.wallAppliedSuccess else s.wallAppliedError,
                        Toast.LENGTH_SHORT
                    ).show()
                    if (ok) {
                        val title = if (s.languageCode == "de") item.titleDe else item.titleEn
                        onLogAction("WALLPAPER", "Applied $title")
                    }
                }
            }
        )
    }
}

@Composable
private fun WallpaperPreviewDialog(
    item: WallpaperItem,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDeleteImported: (() -> Unit)?,
    onApplyLive: () -> Unit,
    onApplyStatic: (Int) -> Unit
) {
    val s = LocalAppStrings.current
    val extra = LocalLqsColors.current
    val title = if (s.languageCode == "de") item.titleDe else item.titleEn

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            if (item.drawableResId != null) {
                Image(
                    painter = painterResource(id = item.drawableResId),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (item.uriString != null) {
                AsyncImage(
                    model = item.uriString,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Top controls
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 40.dp, start = 12.dp, end = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Box(modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Close, contentDescription = s.close, tint = Color.White)
                    }
                }
                Row {
                    IconButton(onClick = onToggleFavorite) {
                        Box(modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = s.wallCatFavorites,
                                tint = if (isFavorite) extra.danger else Color.White
                            )
                        }
                    }
                    if (onDeleteImported != null) {
                        IconButton(onClick = onDeleteImported) {
                            Box(modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Delete, contentDescription = s.delete, tint = extra.danger)
                            }
                        }
                    }
                }
            }

            // Bottom apply panel
            GlassCard(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (item.isLive) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(s.wallLiveCardDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onApplyLive,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.wallSetLive)
                    }
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onApplyStatic(WallpaperManager.FLAG_SYSTEM) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text(s.wallSetHome, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        OutlinedButton(
                            onClick = { onApplyStatic(WallpaperManager.FLAG_LOCK) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text(s.wallSetLock, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            onApplyStatic(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(s.wallSetBoth) }
                }
            }
        }
    }
}

private fun openLiveWallpaperChooser(context: Context) {
    val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
        putExtra(
            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
            ComponentName(context, LqsLiveWallpaperService::class.java)
        )
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        try {
            context.startActivity(
                Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Exception) {
            Toast.makeText(context, "Live Wallpaper chooser unavailable", Toast.LENGTH_SHORT).show()
        }
    }
}

private suspend fun applyStaticWallpaper(context: Context, item: WallpaperItem, flags: Int): Boolean {
    return withContext(Dispatchers.IO) {
        try {
            val wm = WallpaperManager.getInstance(context)
            val bitmap = when {
                item.drawableResId != null -> BitmapFactory.decodeResource(context.resources, item.drawableResId)
                item.uriString != null -> context.contentResolver.openInputStream(Uri.parse(item.uriString))?.use {
                    BitmapFactory.decodeStream(it)
                }
                else -> null
            } ?: return@withContext false

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                wm.setBitmap(bitmap, null, true, flags)
            } else {
                wm.setBitmap(bitmap)
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
