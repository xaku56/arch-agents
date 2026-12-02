package dev.omalauncher.ui.files

import android.text.format.Formatter
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import dev.omalauncher.ui.LauncherDirection
import dev.omalauncher.storage.PhoneStorage
import dev.omalauncher.R
import dev.omalauncher.linux.GuestEntry
import dev.omalauncher.ui.BracketAction
import dev.omalauncher.ui.Glyph
import dev.omalauncher.ui.Icons
import dev.omalauncher.ui.LauncherStyle
import dev.omalauncher.ui.MenuItems
import dev.omalauncher.ui.LeftToRight
import dev.omalauncher.ui.Mono
import dev.omalauncher.ui.Palette
import dev.omalauncher.ui.PanelPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import dev.omalauncher.ui.TonalAction
import dev.omalauncher.ui.TextSize
import dev.omalauncher.ui.bleed
import dev.omalauncher.ui.card
import dev.omalauncher.ui.frame
import dev.omalauncher.ui.holdsKeys
import dev.omalauncher.ui.menuLongPresses

@Composable
internal fun Breadcrumbs(
    path: String,
    onNavigate: (String) -> Unit,
) {
    val phone = path.startsWith(FilesFs.PHONE)
    val root = if (phone) FilesFs.PHONE + "/" else "/"
    val parts = path.removePrefix(FilesFs.PHONE).split('/').filter { it.isNotEmpty() }
    val crumbs = listOf((if (phone) stringResource(R.string.files_place_phone_folders) else "/") to root) + parts.indices.map { i -> parts[i] to root + parts.take(i + 1).joinToString("/") }
    val state = rememberLazyListState()
    LaunchedEffect(path) { state.scrollToItem(crumbs.lastIndex) }
    LeftToRight {
    LazyRow(
        Modifier.bleed(PanelPadding),
        state = state,
        contentPadding = PaddingValues(horizontal = PanelPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(crumbs.size) { i ->
            val (label, target) = crumbs[i]
            val last = i == crumbs.lastIndex
            if (i > 1 || (phone && i == 1)) {
                Icon(Icons.ChevronRight, contentDescription = null, modifier = Modifier.padding(horizontal = 2.dp).size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                label,
                Modifier.clip(RoundedCornerShape(10.dp)).clickable(enabled = !last) { onNavigate(target) }.padding(horizontal = 8.dp, vertical = 6.dp),
                color = if (last) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
    }
}

@Composable
internal fun Places(
    path: String,
    phoneFolders: List<String>,
    exists: (String) -> Boolean,
    onNavigate: (String) -> Unit,
) {
    val linux =
        remember(path) {
            listOf(
                R.string.files_home to "/root",
                R.string.files_place_config to "/root/.config",
                R.string.files_place_downloads to "/root/Downloads",
                R.string.files_place_sdcard to PhoneStorage.GUEST,
                R.string.files_place_system to "/",
            )
                .filter { exists(it.second) }
        }
    val places =
        linux.map { (label, target) -> stringResource(label) to target } +
            (stringResource(R.string.files_place_phone_folders) to FilesFs.PHONE + "/") +
            phoneFolders.map { it to FilesFs.PHONE + "/" + it }
    LazyRow(Modifier.bleed(PanelPadding), contentPadding = PaddingValues(horizontal = PanelPadding - 8.dp)) {
        items(places) { (label, target) ->
            BracketAction(label, if (path == target) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) { onNavigate(target) }
        }
    }
}

@Composable
internal fun FileRow(
    entry: GuestEntry,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val rowShape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow, rowShape)
            .then(if (selected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, rowShape) else Modifier)
            .menuLongPresses(onLongClick)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            if (selected) {
                Icon(Icons.Check, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            } else {
                val icon =
                    when {
                        entry.isDir -> Icons.Folder
                        isImage(entry.name) -> Icons.Image
                        extension(entry.name) in TEXT_EXTENSIONS -> Icons.TextFile
                        else -> Icons.File
                    }
                Image(icon, null, Modifier.size(20.dp), colorFilter = ColorFilter.tint(if (entry.isDir) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                entry.name + if (entry.isLink) " ↗" else "",
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.MiddleEllipsis,
            )
            val detail =
                if (entry.isDir) {
                    entry.children?.let { pluralStringResource(R.plurals.files_items, it, it) } ?: stringResource(R.string.files_folder)
                } else {
                    Formatter.formatShortFileSize(context, entry.size) + " · " + formatDate(context, entry.modified)
                }
            Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1)
        }
        if (entry.isDir) Icon(Icons.ChevronRight, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun SelectionBar(
    modifier: Modifier,
    onSelectAll: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onDelete: () -> Unit,
    onRename: (() -> Unit)?,
    onShare: (() -> Unit)?,
    onOpenWith: (() -> Unit)?,
    onEdit: (() -> Unit)?,
) {
    var menu by remember { mutableStateOf(false) }
    BottomBar(modifier) {
        BracketAction(stringResource(R.string.files_copy), MaterialTheme.colorScheme.primary, onClick = onCopy)
        BracketAction(stringResource(R.string.files_cut), MaterialTheme.colorScheme.primary, onClick = onCut)
        BracketAction(stringResource(R.string.files_delete), MaterialTheme.colorScheme.error, onClick = onDelete)
        Spacer(Modifier.weight(1f))
        Box {
            BracketAction(stringResource(R.string.files_more), MaterialTheme.colorScheme.onSurfaceVariant) { menu = true }
            if (menu) {
                MenuPopup(
                    listOfNotNull(
                        stringResource(R.string.files_select_all) to onSelectAll,
                        onRename?.let { stringResource(R.string.files_rename) to it },
                        onEdit?.let { stringResource(R.string.files_edit) to it },
                        onOpenWith?.let { stringResource(R.string.files_open_with) to it },
                        onShare?.let { stringResource(R.string.files_share) to it },
                    ),
                    onDismiss = { menu = false },
                    alignment = Alignment.BottomEnd,
                )
            }
        }
    }
}

@Composable
internal fun PasteBar(
    modifier: Modifier,
    paste: FocusRequester,
    count: Int,
    cut: Boolean,
    onCancel: () -> Unit,
    onPaste: () -> Unit,
) {
    BottomBar(modifier) {
        Text(
            pluralStringResource(R.plurals.files_items, count, count),
            Modifier.weight(1f).padding(start = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        BracketAction(stringResource(R.string.files_cancel), MaterialTheme.colorScheme.onSurfaceVariant, onClick = onCancel)
        TonalAction(stringResource(if (cut) R.string.files_move_here else R.string.files_paste_here), Modifier.focusRequester(paste), onClick = onPaste)
    }
}

@Composable
private fun BottomBar(
    modifier: Modifier,
    content: @Composable FlowRowScope.() -> Unit,
) {
    FlowRow(
        modifier.padding(top = 8.dp).card(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
internal fun MenuPopup(
    items: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit,
    alignment: Alignment = Alignment.TopEnd,
) {
    Popup(alignment = alignment, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        LauncherDirection { Box(Modifier.holdsKeys()) { MenuItems(items, onDismiss, minWidth = 200.dp, itemPadding = 13.dp) } }
    }
}
