package app.mkontech.dearly.core.ui.form

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.mkontech.dearly.ui.theme.*

/*
 * One look for every input form in Dearly:
 *  - FormScaffoldContent: scrolling column + a Save bar pinned above the keyboard
 *  - FormSection: titled card grouping related fields
 *  - DearlyTextField / PickerField / SelectField: fields with inline errors
 *  - ChoiceToggle: two-or-three option switch (e.g. Personal | Client work)
 */

private val FieldShape = RoundedCornerShape(12.dp)

@Composable
fun dearlyFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = SurfaceDark,
    unfocusedContainerColor = SurfaceDark,
    disabledContainerColor = SurfaceDark,
    errorContainerColor = SurfaceDark,
    focusedTextColor = PureWhite,
    unfocusedTextColor = PureWhite,
    disabledTextColor = PureWhite,
    focusedBorderColor = ElectricCyan,
    unfocusedBorderColor = SurfaceVariantDark,
    disabledBorderColor = SurfaceVariantDark,
    errorBorderColor = MkonDanger,
    focusedLabelColor = ElectricCyan,
    unfocusedLabelColor = TechGray,
    disabledLabelColor = TechGray,
    errorLabelColor = MkonDanger,
    focusedLeadingIconColor = ElectricCyan,
    unfocusedLeadingIconColor = TechGray,
    disabledLeadingIconColor = TechGray,
    errorLeadingIconColor = MkonDanger,
    focusedSupportingTextColor = TechGray,
    unfocusedSupportingTextColor = TechGray,
    disabledSupportingTextColor = TechGray,
    errorSupportingTextColor = MkonDanger,
    cursorColor = ElectricCyan
)

/**
 * The standard form layout: fields scroll, the Save button stays visible and
 * rides above the keyboard.
 */
@Composable
fun FormScaffoldContent(
    padding: PaddingValues,
    saveLabel: String,
    onSave: () -> Unit,
    isSaving: Boolean = false,
    errorSummary: String? = null,
    header: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .consumeWindowInsets(padding)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            header?.invoke()
            content()
        }
        Surface(color = ObsidianBlack, tonalElevation = 0.dp) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                if (errorSummary != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MkonDanger, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(errorSummary, color = MkonDanger, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Button(
                    onClick = onSave,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = androidx.compose.foundation.shape.CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBlack)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = ObsidianBlack, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(saveLabel, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun FormSection(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)) {
            Text(
                title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = ElectricCyan,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            trailing?.invoke()
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = SurfaceDark,
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, SurfaceVariantDark)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
        }
    }
}

/** Text input with label, optional icon, inline error and sensible keyboard. */
@Composable
fun DearlyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    helper: String? = null,
    leadingIcon: ImageVector? = null,
    prefix: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Sentences,
    imeAction: ImeAction = ImeAction.Next,
    singleLine: Boolean = true,
    minLines: Int = 1,
    required: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(if (required) "$label *" else label) },
        modifier = modifier.fillMaxWidth(),
        isError = error != null,
        supportingText = (error ?: helper)?.let { msg -> { Text(msg) } },
        leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null) } },
        trailingIcon = trailing ?: if (value.isNotEmpty() && singleLine) {
            { IconButton(onClick = { onValueChange("") }) { Icon(Icons.Default.Close, contentDescription = "Clear", tint = TechGray) } }
        } else null,
        prefix = prefix?.let { { Text("$it ", color = TechGray) } },
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = KeyboardOptions(capitalization = capitalization, keyboardType = keyboardType, imeAction = imeAction),
        shape = FieldShape,
        colors = dearlyFieldColors()
    )
}

/** Read-only field that opens a picker (date, time…) when tapped; optional clear button. */
@Composable
fun PickerField(
    label: String,
    value: String?,
    placeholder: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    onClear: (() -> Unit)? = null
) {
    Box(modifier) {
        OutlinedTextField(
            value = value ?: placeholder,
            onValueChange = {},
            readOnly = true,
            enabled = false,
            label = { Text(label) },
            leadingIcon = { Icon(icon, contentDescription = null, tint = if (value != null) ElectricCyan else TechGray) },
            isError = error != null,
            supportingText = error?.let { { Text(it, color = MkonDanger) } },
            modifier = Modifier.fillMaxWidth(),
            shape = FieldShape,
            colors = dearlyFieldColors().copy(
                disabledTextColor = if (value != null) PureWhite else TechGray,
                disabledIndicatorColor = if (error != null) MkonDanger else SurfaceVariantDark
            )
        )
        // Transparent overlay: disabled fields don't take clicks themselves.
        Box(
            Modifier
                .matchParentSize()
                .padding(end = if (value != null && onClear != null) 48.dp else 0.dp)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
        )
        if (value != null && onClear != null) {
            IconButton(onClick = onClear, modifier = Modifier.align(Alignment.CenterEnd).padding(top = 4.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Clear $label", tint = TechGray)
            }
        }
    }
}

/** Single-choice dropdown. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SelectField(
    label: String,
    selected: T,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    helper: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }, modifier = modifier) {
        OutlinedTextField(
            value = optionLabel(selected),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            leadingIcon = icon?.let { { Icon(it, contentDescription = null) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            supportingText = helper?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
            shape = FieldShape,
            colors = dearlyFieldColors()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, containerColor = SurfaceDark) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option), color = if (option == selected) ElectricCyan else PureWhite) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

/** Segmented switch, e.g. Personal | Client work. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ChoiceToggle(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    icon: ((T) -> ImageVector)? = null
) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        options.forEachIndexed { i, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(i, options.size),
                icon = { icon?.let { Icon(it(option), contentDescription = null, modifier = Modifier.size(18.dp)) } },
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = ElectricCyan,
                    activeContentColor = ObsidianBlack,
                    activeBorderColor = ElectricCyan,
                    inactiveContainerColor = SurfaceDark,
                    inactiveContentColor = TechGray,
                    inactiveBorderColor = SurfaceVariantDark
                )
            ) { Text(label(option), fontWeight = FontWeight.SemiBold) }
        }
    }
}

/** Multi-select chips (e.g. clients). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChipSelector(
    options: List<T>,
    isSelected: (T) -> Boolean,
    label: (T) -> String,
    onToggle: (T) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    emptyText: String = "Nothing to choose yet"
) {
    Column(modifier) {
        if (options.isEmpty()) {
            Text(emptyText, color = TechGray, style = MaterialTheme.typography.bodySmall)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEach { option ->
                val selected = isSelected(option)
                FilterChip(
                    selected = selected,
                    onClick = { onToggle(option) },
                    label = { Text(label(option)) },
                    leadingIcon = if (selected) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyan.copy(alpha = 0.15f),
                        selectedLabelColor = ElectricCyan,
                        selectedLeadingIconColor = ElectricCyan,
                        containerColor = SurfaceDark,
                        labelColor = PureWhite
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = if (error != null) MkonDanger else SurfaceVariantDark,
                        selectedBorderColor = ElectricCyan
                    )
                )
            }
        }
        if (error != null) {
            Text(error, color = MkonDanger, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
        }
    }
}

/** Labelled switch row inside a FormSection. */
@Composable
fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onCheckedChange: (Boolean) -> Unit, icon: ImageVector? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (checked) ElectricCyan else TechGray)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = PureWhite, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) Text(subtitle, color = TechGray, style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = ElectricCyan,
                uncheckedThumbColor = TechGray,
                uncheckedTrackColor = SurfaceVariantDark
            )
        )
    }
}

/** Material date picker that returns the picked day (UTC midnight, as the picker gives it). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DearlyDatePickerDialog(
    initialMillis: Long?,
    onPicked: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis ?: System.currentTimeMillis())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let(onPicked)
                onDismiss()
            }) { Text("OK", color = ElectricCyan) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TechGray) } }
    ) { DatePicker(state = state) }
}


/**
 * Gradient banner at the top of every add/edit form: a round icon, the
 * form's title and a one-line hint, in the same style as detail headers.
 */
@Composable
fun FormHeader(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: androidx.compose.ui.graphics.Color = ElectricCyan,
    trailing: (@Composable () -> Unit)? = null
) {
    app.mkontech.dearly.core.ui.components.HeroHeader(
        title = title,
        subtitle = subtitle,
        stats = emptyList(),
        accent = accent,
        leading = { app.mkontech.dearly.core.ui.components.Avatar(title, 52.dp, icon = icon, color = accent) },
        badges = trailing?.let { t -> { t() } }
    )
}
