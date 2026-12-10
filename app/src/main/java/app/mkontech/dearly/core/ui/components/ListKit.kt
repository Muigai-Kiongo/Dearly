package app.mkontech.dearly.core.ui.components

import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.mkontech.dearly.ui.theme.*
import kotlin.math.absoluteValue

/*
 * Shared building blocks for list and detail screens: avatars, flat list rows
 * with swipe-to-edit/delete, overflow menus, tables, hero headers and
 * illustrated empty states. Rows are flat with inset dividers (no boxy cards).
 */

// ---------------------------------------------------------------- Avatars

private val AvatarPalette = listOf(
    Color(0xFF00BCD4), Color(0xFF7C4DFF), Color(0xFFFF6E40), Color(0xFF00E676),
    Color(0xFFFFC400), Color(0xFFFF4081), Color(0xFF448AFF), Color(0xFF1DE9B6)
)

/** Stable colour for a name, so a client always gets the same avatar colour. */
fun avatarColor(seed: String): Color = AvatarPalette[(seed.lowercase().hashCode()).absoluteValue % AvatarPalette.size]

fun initials(name: String): String = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    .take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }

/** Circle with gradient fill and initials, or an icon when given. */
@Composable
fun Avatar(name: String, size: Dp = 44.dp, icon: ImageVector? = null, color: Color = avatarColor(name)) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.55f)))),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = ObsidianBlack, modifier = Modifier.size(size * 0.5f))
        } else {
            Text(
                initials(name),
                color = ObsidianBlack,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.38f).sp
            )
        }
    }
}

/** Overlapping avatars, e.g. a project's clients. */
@Composable
fun AvatarStack(names: List<String>, size: Dp = 24.dp, max: Int = 3) {
    val shown = names.take(max)
    val step = size * 2 / 3
    val count = shown.size + if (names.size > max) 1 else 0
    Box(Modifier.width(if (count == 0) 0.dp else step * (count - 1) + size + 3.dp).height(size + 3.dp)) {
        shown.forEachIndexed { i, n ->
            Box(Modifier.offset(x = step * i).clip(CircleShape).background(ObsidianBlack).padding(1.5.dp)) { Avatar(n, size) }
        }
        if (names.size > max) {
            Box(Modifier.offset(x = step * shown.size).padding(1.5.dp).size(size).clip(CircleShape).background(SurfaceVariantDark), contentAlignment = Alignment.Center) {
                Text("+${names.size - max}", color = PureWhite, fontSize = (size.value * 0.36f).sp)
            }
        }
    }
}

// ---------------------------------------------------------------- Rows

/**
 * A flat list row: leading graphic, title/subtitle/meta, trailing content,
 * inset divider. Tap opens, long-press opens the menu (when actions are given).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ItemRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    meta: (@Composable RowScope.() -> Unit)? = null,
    leading: @Composable () -> Unit,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    menu: List<MenuAction> = emptyList(),
    onClick: () -> Unit,
    titleStyle: TextStyle = MaterialTheme.typography.titleMedium,
    titleColor: Color = PureWhite,
    showDivider: Boolean = true
) {
    var menuOpen by remember { mutableStateOf(false) }
    Column(modifier.background(ObsidianBlack)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = if (menu.isNotEmpty()) ({ menuOpen = true }) else null)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leading()
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = titleStyle, color = titleColor, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TechGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (meta != null) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, content = meta)
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
            }
            if (menu.isNotEmpty()) {
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = TechGray)
                    }
                    ActionMenu(expanded = menuOpen, onDismiss = { menuOpen = false }, actions = menu)
                }
            }
        }
        if (showDivider) HorizontalDivider(Modifier.padding(start = 74.dp), color = SurfaceVariantDark, thickness = 0.5.dp)
    }
}

data class MenuAction(
    val label: String,
    val icon: ImageVector,
    val destructive: Boolean = false,
    val onClick: () -> Unit
)

fun editAction(onClick: () -> Unit) = MenuAction("Edit", Icons.Outlined.Edit, onClick = onClick)
fun deleteAction(onClick: () -> Unit) = MenuAction("Delete", Icons.Outlined.DeleteOutline, destructive = true, onClick = onClick)

@Composable
fun ActionMenu(expanded: Boolean, onDismiss: () -> Unit, actions: List<MenuAction>) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, containerColor = SurfaceDark, shape = RoundedCornerShape(16.dp)) {
        actions.forEach { a ->
            val tint = if (a.destructive) MkonDanger else PureWhite
            DropdownMenuItem(
                text = { Text(a.label, color = tint) },
                leadingIcon = { Icon(a.icon, contentDescription = null, tint = if (a.destructive) MkonDanger else ElectricCyan) },
                onClick = { onDismiss(); a.onClick() }
            )
        }
    }
}

/** Top-bar overflow button with an action menu (detail screens). */
@Composable
fun OverflowMenuButton(actions: List<MenuAction>) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Default.MoreVert, contentDescription = "More options") }
        ActionMenu(expanded = open, onDismiss = { open = false }, actions = actions)
    }
}

/**
 * Swipe right to edit, swipe left to delete. Neither action dismisses the row
 * by itself: delete asks for confirmation first, via [onDelete].
 */
/**
 * Off inside the swipeable tab pager, where a sideways swipe switches pages;
 * rows there keep their ⋮ menu and long-press instead.
 */
val LocalSwipeRowsEnabled = staticCompositionLocalOf { true }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeActions(
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    content: @Composable () -> Unit
) {
    if (!LocalSwipeRowsEnabled.current) {
        content()
        return
    }
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> onEdit?.invoke()
                SwipeToDismissBoxValue.EndToStart -> onDelete?.invoke()
                SwipeToDismissBoxValue.Settled -> Unit
            }
            false // always snap back
        },
        positionalThreshold = { it * 0.35f }
    )
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = onEdit != null,
        enableDismissFromEndToStart = onDelete != null,
        backgroundContent = {
            val dir = state.dismissDirection
            val (color, icon, align, label) = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> Quad(ElectricCyan, Icons.Default.Edit, Alignment.CenterStart, "Edit")
                SwipeToDismissBoxValue.EndToStart -> Quad(MkonDanger, Icons.Default.Delete, Alignment.CenterEnd, "Delete")
                else -> Quad(Color.Transparent, Icons.Default.Edit, Alignment.Center, "")
            }
            val scale by animateFloatAsState(if (state.targetValue != SwipeToDismissBoxValue.Settled) 1.15f else 0.9f, label = "swipe")
            Box(
                Modifier.fillMaxSize().background(color.copy(alpha = 0.18f)).padding(horizontal = 24.dp),
                contentAlignment = align
            ) {
                if (dir != SwipeToDismissBoxValue.Settled) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size((22 * scale).dp))
                        Spacer(Modifier.width(8.dp))
                        Text(label, color = color, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { content() }
}

private data class Quad(val a: Color, val b: ImageVector, val c: Alignment, val d: String)

/** "Delete X?" confirmation. */
@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = "Delete"
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        icon = {
            Box(Modifier.size(56.dp).clip(CircleShape).background(MkonDanger.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.DeleteForever, contentDescription = null, tint = MkonDanger)
            }
        },
        title = { Text(title, color = PureWhite, textAlign = TextAlign.Center) },
        text = { Text(message, color = TechGray, textAlign = TextAlign.Center) },
        confirmButton = {
            Button(onClick = { onConfirm(); onDismiss() }, colors = ButtonDefaults.buttonColors(containerColor = MkonDanger)) {
                Text(confirmLabel, color = PureWhite, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TechGray) } }
    )
}

// ---------------------------------------------------------------- Small pieces

@Composable
fun StatusPill(text: String, color: Color, icon: ImageVector? = null) {
    Row(
        Modifier.clip(CircleShape).background(color.copy(alpha = 0.14f)).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Small icon + text, e.g. a date or duration under a title. */
@Composable
fun MetaText(icon: ImageVector, text: String, color: Color = TechGray) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(3.dp))
        Text(text, color = color, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

/** Round tonal icon button used for one-tap actions on rows and headers. */
@Composable
fun QuickIconButton(icon: ImageVector, description: String, tint: Color = ElectricCyan, size: Dp = 36.dp, enabled: Boolean = true, onClick: () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(size),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = tint.copy(alpha = 0.12f),
            contentColor = tint,
            disabledContainerColor = SurfaceVariantDark.copy(alpha = 0.4f),
            disabledContentColor = TechGray.copy(alpha = 0.4f)
        )
    ) { Icon(icon, contentDescription = description, modifier = Modifier.size(size * 0.52f)) }
}

/** Labelled round action, e.g. the Call / WhatsApp row on a profile. */
@Composable
fun QuickAction(icon: ImageVector, label: String, tint: Color = ElectricCyan, enabled: Boolean = true, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(64.dp)) {
        QuickIconButton(icon, label, tint, 48.dp, enabled, onClick)
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (enabled) PureWhite else TechGray, maxLines = 1)
    }
}

/** Circular progress with the percentage in the middle. */
@Composable
fun ProgressRing(progress: Float, size: Dp = 44.dp, color: Color = ElectricCyan, stroke: Dp = 4.dp, label: String? = null) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), label = "ring")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = stroke.toPx()
            drawArc(SurfaceVariantDark, 0f, 360f, false, style = Stroke(s))
            drawArc(color, -90f, 360f * animated, false, style = Stroke(s, cap = StrokeCap.Round))
        }
        Text(label ?: "${(progress * 100).toInt()}%", color = PureWhite, fontSize = (size.value * 0.24f).sp, fontWeight = FontWeight.Bold)
    }
}

/** Pill search field. */
@Composable
fun SearchBarField(query: String, onQueryChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .background(SurfaceDark)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = TechGray)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text(placeholder, color = TechGray)
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = PureWhite),
                cursorBrush = SolidColor(ElectricCyan),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            Icon(Icons.Default.Close, contentDescription = "Clear search", tint = TechGray,
                modifier = Modifier.clip(CircleShape).combinedClickableCompat { onQueryChange("") })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableCompat(onClick: () -> Unit) = this.combinedClickable(onClick = onClick)

/** Horizontal filter chips. */
@Composable
fun <T> FilterChipRow(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o ->
            val sel = o == selected
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(if (sel) ElectricCyan else SurfaceDark)
                    .combinedClickableCompat { onSelect(o) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(label(o), color = if (sel) ObsidianBlack else PureWhite, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ---------------------------------------------------------------- Hero header

data class HeroStat(val label: String, val value: String, val icon: ImageVector, val color: Color = ElectricCyan)

/**
 * Gradient summary banner with decorative circles, shown at the top of lists.
 */
@Composable
fun HeroHeader(
    title: String,
    subtitle: String?,
    stats: List<HeroStat>,
    modifier: Modifier = Modifier,
    accent: Color = ElectricCyan,
    leading: (@Composable () -> Unit)? = null,
    badges: (@Composable RowScope.() -> Unit)? = null
) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.28f), Color(0xFF7C4DFF).copy(alpha = 0.18f), SurfaceDark)))
    ) {
        // Decorative rings for a bit of graphic depth.
        Canvas(Modifier.matchParentSize()) {
            drawCircle(accent.copy(alpha = 0.10f), radius = size.height * 0.9f, center = Offset(size.width * 0.95f, -size.height * 0.1f))
            drawCircle(accent.copy(alpha = 0.07f), radius = size.height * 0.55f, center = Offset(size.width * 0.8f, size.height * 1.05f), style = Stroke(6f))
        }
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (leading != null) {
                    leading()
                    Spacer(Modifier.width(14.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(title, color = PureWhite, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (subtitle != null) Text(subtitle, color = PureWhite.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                }
            }
            if (badges != null) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, content = badges)
            }
            if (stats.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    stats.forEach { s ->
                        Column(Modifier.weight(1f)) {
                            Box(Modifier.size(30.dp).clip(CircleShape).background(s.color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                                Icon(s.icon, contentDescription = null, tint = s.color, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(s.value, color = PureWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                            Text(s.label, color = PureWhite.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** Section label between groups of rows. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text.uppercase(), color = ElectricCyan, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

// ---------------------------------------------------------------- Empty state

/** Illustrated empty state: icon in layered rings, message and an action. */
@Composable
fun EmptyState(icon: ImageVector, title: String, message: String, actionLabel: String? = null, modifier: Modifier = Modifier, onAction: (() -> Unit)? = null) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(140.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(ElectricCyan.copy(alpha = 0.05f))
                drawCircle(ElectricCyan.copy(alpha = 0.08f), radius = size.minDimension * 0.36f)
                drawCircle(ElectricCyan.copy(alpha = 0.25f), radius = size.minDimension * 0.47f, style = Stroke(2f))
            }
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(Brush.linearGradient(listOf(ElectricCyan, Color(0xFF7C4DFF)))),
                contentAlignment = Alignment.Center
            ) { Icon(icon, contentDescription = null, tint = ObsidianBlack, modifier = Modifier.size(32.dp)) }
        }
        Spacer(Modifier.height(16.dp))
        Text(title, color = PureWhite, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(message, color = TechGray, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            Button(onClick = onAction, shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBlack)) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ---------------------------------------------------------------- Tables

data class TableColumn(val title: String, val weight: Float, val alignEnd: Boolean = false)

@Composable
fun TableHeader(columns: List<TableColumn>, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().background(SurfaceDark).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        columns.forEach { c ->
            Text(
                c.title.uppercase(),
                modifier = Modifier.weight(c.weight),
                color = TechGray,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                textAlign = if (c.alignEnd) TextAlign.End else TextAlign.Start,
                maxLines = 1
            )
        }
    }
}

/** One table row; [cell] draws the content of column i inside a weighted box. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TableRow(
    columns: List<TableColumn>,
    index: Int,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    cell: @Composable (Int) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (index % 2 == 1) SurfaceDark.copy(alpha = 0.5f) else ObsidianBlack)
            .then(if (onClick != null || onLongClick != null) Modifier.combinedClickable(onClick = { onClick?.invoke() }, onLongClick = onLongClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        columns.forEachIndexed { i, c ->
            Box(Modifier.weight(c.weight), contentAlignment = if (c.alignEnd) Alignment.CenterEnd else Alignment.CenterStart) { cell(i) }
        }
    }
}

/** Table cell text. */
@Composable
fun CellText(text: String, color: Color = PureWhite, bold: Boolean = false, mono: Boolean = false) {
    Text(
        text,
        color = color,
        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = if (mono) androidx.compose.ui.text.font.FontFamily.Monospace else null),
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/** Rounded frame around a table so it reads as one unit. */
@Composable
fun TableFrame(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ObsidianBlack), content = content)
}


// ---------------------------------------------------------------------------
// Detail pages
// ---------------------------------------------------------------------------

/** Rounded outlined group used on detail pages (same shape as form sections). */
@Composable
fun DetailSection(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title.uppercase(), color = ElectricCyan, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            trailing?.invoke()
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(SurfaceDark)
                .border(1.dp, SurfaceVariantDark, RoundedCornerShape(20.dp)),
            content = content
        )
    }
}

/** Icon badge + label/value line inside a DetailSection. */
@Composable
fun InfoLine(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color = ElectricCyan,
    valueColor: Color = PureWhite,
    showDivider: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(tint.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(label, color = TechGray, style = MaterialTheme.typography.labelSmall)
                Text(value, color = valueColor, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            }
            trailing?.invoke()
        }
        if (showDivider) HorizontalDivider(color = SurfaceVariantDark, thickness = 0.5.dp, modifier = Modifier.padding(start = 64.dp))
    }
}

/** Centred row of round quick actions under a detail header. */
@Composable
fun QuickActionBar(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        content = content
    )
}

/** One-line muted note inside a DetailSection when it has nothing to show. */
@Composable
fun SectionEmpty(text: String) {
    Text(text, color = TechGray, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
}
