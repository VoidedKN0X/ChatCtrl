package com.vknxworks.chatctrl.ui.components
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import com.vknxworks.chatctrl.ui.islandToggle
import com.vknxworks.chatctrl.ui.islandTrack
import com.vknxworks.chatctrl.ui.islandBar
import com.vknxworks.chatctrl.ui.islandInset
import com.vknxworks.chatctrl.ui.glass

import com.vknxworks.chatctrl.ui.pulseBackground
import androidx.compose.ui.draw.shadow
import com.vknxworks.chatctrl.ui.PulseColors
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MenuItemColors
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.vknxworks.chatctrl.R
import com.vknxworks.chatctrl.ui.CtrlColors
import com.vknxworks.chatctrl.ui.CtrlShapes
import com.vknxworks.chatctrl.ui.CtrlType
import com.vknxworks.chatctrl.ui.Gutter
import com.vknxworks.chatctrl.ui.TabItem

// The "Ctrl / Signal" building blocks shared by every Ctrl app: the wordmark top bar, square back button,
// cards, the accent hero card, the floating bottom bar, the rounded-rect switch, buttons, fields, dialogs and sheets.

// ---------- Top bars ----------

/** The "ChatCtrl" wordmark of the main screens. */
@Composable
fun CtrlWordmark(name: String, modifier: Modifier = Modifier) {
    androidx.compose.material3.Text(name.lowercase().replaceFirstChar { it.uppercase() } + "Ctrl", modifier = modifier, style = androidx.compose.material3.MaterialTheme.typography.titleSmall, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** Main-screen top bar: wordmark on the left, [trailing] actions and then the profile button on the right. */
@Composable
fun CtrlTopBar(
    name: String,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
    profile: @Composable () -> Unit,
) {
    Row(
        modifier.fillMaxWidth().pulseBackground().statusBarsPadding()
            .padding(start = Gutter, end = Gutter, top = 12.dp, bottom = 8.dp)
            .heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CtrlWordmark(name, Modifier.weight(1f))
        trailing()
        Spacer(Modifier.width(4.dp))
        profile()
    }
}

/** A 44 dp square control (surface fill, 1 dp border, 14 dp corners): the back button and the profile button. */
@Composable
fun CtrlSquareButton(
    onClick: () -> Unit,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .size(size)
            .clip(CtrlShapes.Square)
            .background(CtrlColors.Surface)
            .border(1.dp, CtrlColors.ControlBorder, CtrlShapes.Square)
            .clickable(role = Role.Button, onClick = onClick)
            .then(contentDescription?.let { label -> Modifier.semantics { this.contentDescription = label } } ?: Modifier),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** The square back button of detail screens. */
@Composable
fun CtrlBackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.back)
    CtrlSquareButton(onBack, label, modifier) {
        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, Modifier.size(20.dp), tint = CtrlColors.Text)
    }
}

/** Detail-screen top bar: square back button, a title slot and actions. No Material colour fill. */
@Composable
fun CtrlSubBar(
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    title: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier.fillMaxWidth().pulseBackground().statusBarsPadding()
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            CtrlBackButton(onBack)
            Spacer(Modifier.width(12.dp))
        } else {
            Spacer(Modifier.width(4.dp))
        }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, content = title)
        actions()
    }
}

// ---------- Labels, cards ----------

/** Section label: JetBrains Mono 11 sp, upper case, wide tracking, muted. */
@Composable
fun CtrlLabel(text: String, modifier: Modifier = Modifier, color: Color = CtrlColors.Muted) {
    Text(text, style = CtrlType.Label, color = color, modifier = modifier, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

/** An 8 dp status square (2 dp corners). */
@Composable
fun CtrlStatusDot(color: Color, modifier: Modifier = Modifier, size: Dp = 8.dp) {
    Box(modifier.size(size).clip(CtrlShapes.Dot).background(color))
}

/** Secondary card: surface fill, 1 dp border, 22 dp corners. */
@Composable
fun CtrlCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
    shape: Shape = CtrlShapes.Card,
    color: Color = CtrlColors.Surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .glass()
            .background(color)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding).islandInset(padding),
        content = content,
    )
}

/**
 * The hero card: the one most important thing on a main screen. Accent fill, #08080A content, a mono label row on
 * top and a giant number below it.
 */
@Composable
fun CtrlHeroCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    trailingLabel: String? = null,
    unit: String? = null,
    footer: String? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = CtrlType.Label.copy(fontWeight = FontWeight.SemiBold), color = CtrlColors.Text, modifier = Modifier.weight(1f))
            if (trailingLabel != null) {
                Text(trailingLabel, style = CtrlType.Label.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp), color = CtrlColors.Text)
            }
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = CtrlType.Number, color = CtrlColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis, autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = CtrlType.Number.fontSize * 0.6f, maxFontSize = CtrlType.Number.fontSize, stepSize = 1.sp))
            if (unit != null) {
                Spacer(Modifier.width(6.dp))
                Text(unit, style = CtrlType.Meta.copy(fontSize = 14.sp), color = CtrlColors.Text, modifier = Modifier.padding(bottom = 6.dp))
            }
        }
        if (footer != null) Text(footer, style = CtrlType.Meta, color = CtrlColors.Text)
    }
}

// ---------- Bottom bar ----------

/**
 * Floating bottom bar: 64 dp tall, 22 dp corners, surface at 92 % with a 1 dp border. The selected section is an
 * accent rounded rect with its icon and label; the others are muted icons with 48 dp touch targets.
 */
@Composable
fun CtrlBottomBar(
    items: List<TabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    // Pulse: a floating pill only as wide as its tabs, centred, translucent, with a soft shadow.
    // The 20 dp gutters come from where the bar is placed (GlassTabBar), not again here: at large text they're room
    // for the selected tab's label.
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .shadow(24.dp, RoundedCornerShape(percent = 50), ambientColor = Color.Black.copy(alpha = 0.4f), spotColor = Color.Black.copy(alpha = 0.4f))
                .height(60.dp)
                .clip(RoundedCornerShape(percent = 50))
                .islandBar()
                .padding(horizontal = 6.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items.forEachIndexed { i, item ->
                val selected = i == selectedIndex
                val label = stringResource(item.label)
                val bg by animateColorAsState(if (selected) PulseColors.TabFill else Color.Transparent, label = "tab-bg")
                val fg by animateColorAsState(if (selected) PulseColors.TabInk else CtrlColors.Muted, label = "tab-fg")
                Row(
                    // The selected tab's label gives way first (big fonts, display size, long translations): the
                    // other tabs keep their 48 dp and are never squeezed out of the bar.
                    (if (selected) Modifier.weight(1f, fill = false) else Modifier)
                        .animateContentSize()
                        .height(48.dp)
                        .widthIn(min = 48.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(bg)
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            onClick = {
                                if (!selected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(i)
                            },
                        )
                        .padding(horizontal = if (selected) 18.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(item.icon, contentDescription = if (selected) null else label, tint = fg, modifier = Modifier.size(if (selected) 18.dp else 20.dp))
                    if (selected) TabLabel(label, TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = com.vknxworks.chatctrl.ui.SystemSans), fg)
                }
            }
        }
    }
}

// ---------- Controls ----------

/**
 * The Ctrl switch: a 52×32 dp rounded rect (10 dp corners, 4 dp padding) with a 24 dp knob (7 dp corners).
 * On: accent track, dark knob. Off: the palette's off track and grey knob. Announced as a switch.
 */
@Composable
fun CtrlSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val track by animateColorAsState(if (checked) CtrlColors.Accent else CtrlColors.SwitchTrackOff, label = "switch-track")
    val knob by animateColorAsState(if (checked) Color.White else CtrlColors.SwitchKnobOff, label = "switch-knob")
    val knobX by animateDpAsState(if (checked) 20.dp else 0.dp, animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = androidx.compose.animation.core.Spring.StiffnessMedium), label = "switch-x")
    val toggle = if (onCheckedChange != null) {
        Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = islandToggle(onCheckedChange))
    } else Modifier
    Box(
        modifier
            .then(toggle)
            .minimumInteractiveComponentSize()
            .size(width = 52.dp, height = 32.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(RoundedCornerShape(percent = 50))
            .islandTrack(checked, track)
            .padding(4.dp),
    ) {
        Box(Modifier.offset(x = knobX).size(24.dp).clip(RoundedCornerShape(percent = 50)).background(knob))
    }
}

private val ButtonPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)

@Composable
fun ctrlButtonColors(): ButtonColors = ButtonDefaults.buttonColors(
    containerColor = CtrlColors.Accent,
    contentColor = CtrlColors.OnAccent,
    disabledContainerColor = CtrlColors.Raised,
    disabledContentColor = CtrlColors.Disabled,
)

/** Primary button: accent fill, dark text, 16 dp corners. Give main calls to action a 56 dp height. */
@Composable
fun CtrlButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ctrlButtonColors(),
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled,
        shape = RoundedCornerShape(percent = 50),
        colors = colors,
        contentPadding = ButtonPadding,
        content = content,
    )
}

/** Secondary button: surface fill with a 1 dp border. */
@Composable
fun CtrlSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(containerColor = CtrlColors.Surface, contentColor = CtrlColors.Text),
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled,
        shape = CtrlShapes.Button,
        colors = colors,
        border = BorderStroke(1.dp, CtrlColors.ControlBorder),
        contentPadding = ButtonPadding,
        content = content,
    )
}

@Composable
fun ctrlFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = CtrlColors.Surface,
    unfocusedContainerColor = CtrlColors.Surface,
    disabledContainerColor = CtrlColors.Surface,
    errorContainerColor = CtrlColors.Surface,
    focusedBorderColor = CtrlColors.AccentText,
    unfocusedBorderColor = CtrlColors.ControlBorder,
    disabledBorderColor = CtrlColors.Border,
    cursorColor = CtrlColors.AccentText,
    focusedLabelColor = CtrlColors.AccentText,
    unfocusedLabelColor = CtrlColors.Muted,
    focusedLeadingIconColor = CtrlColors.AccentText,
    unfocusedLeadingIconColor = CtrlColors.Muted,
    focusedTextColor = CtrlColors.Text,
    unfocusedTextColor = CtrlColors.Text,
    unfocusedPlaceholderColor = CtrlColors.Muted,
    focusedPlaceholderColor = CtrlColors.Muted,
)

/** Text field: surface fill, 1 dp control border, 16 dp corners; accent border and cursor when focused. */
@Composable
fun CtrlTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    prefix: @Composable (() -> Unit)? = null,
    suffix: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: Shape = CtrlShapes.Field,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        prefix = prefix,
        suffix = suffix,
        supportingText = supportingText,
        isError = isError,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        shape = shape,
        colors = ctrlFieldColors(),
    )
}

/** Progress bar: 6 dp tall, 3 dp corners, #26262C track. */
@Composable
fun CtrlProgress(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = CtrlColors.ProgressFill,
    trackColor: Color = CtrlColors.ProgressTrack,
) {
    LinearProgressIndicator(
        progress = progress,
        modifier = modifier.height(6.dp).clip(RoundedCornerShape(percent = 50)),
        color = color,
        trackColor = trackColor,
        strokeCap = StrokeCap.Butt,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

// ---------- Dialogs and sheets ----------

/** Alert dialog on the surface colour with 26 dp corners and a 1 dp border. */
@Composable
fun CtrlDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
    shielded: Boolean = false,
    /** The app lock's own dialogs ("Forgot PIN?"): also hidden from apps misusing accessibility. */
    lockDialog: Boolean = false,
) {
    // Destructive confirmations, "Forgot PIN?" and dialogs that show a secret (SecureDialog): no other app's
    // floating window over them while they show.
    val shield = shielded || lockDialog || properties.securePolicy == androidx.compose.ui.window.SecureFlagPolicy.SecureOn
    // In a low window (a phone on its side) or with large text, icon, title and text scroll together: the title alone left no room for the text, or the text's end was out of reach.
    val low = text != null && with(LocalDensity.current) { fontScale >= 1.3f || LocalWindowInfo.current.containerSize.height.toDp() < 480.dp }
    // Wider on a low screen: more of the text is in sight, and a button's words stay together.
    val room = if (!low) properties else DialogProperties(
        dismissOnBackPress = properties.dismissOnBackPress,
        dismissOnClickOutside = properties.dismissOnClickOutside,
        securePolicy = properties.securePolicy,
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = properties.decorFitsSystemWindows,
    )
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            if (shield) com.vknxworks.chatctrl.ui.ShieldDialogWindow(sensitiveData = lockDialog)
            // Under each other when they don't fit beside each other. Material's own row lets a button of two lines touch the next.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), itemVerticalAlignment = Alignment.CenterVertically) {
                dismissButton?.invoke()
                confirmButton()
            }
        },
        modifier = (if (low) modifier.padding(horizontal = 16.dp) else modifier).border(1.dp, CtrlColors.Border, CtrlShapes.Dialog),
        icon = icon.takeUnless { low },
        title = title.takeUnless { low },
        text = if (low) ({ AllScrolls(icon, title, text) }) else text,
        shape = CtrlShapes.Dialog,
        containerColor = CtrlColors.Surface,
        iconContentColor = CtrlColors.AccentText,
        titleContentColor = CtrlColors.Text,
        textContentColor = CtrlColors.Muted,
        tonalElevation = 0.dp,
        properties = room,
    )
}

@Composable
private fun AllScrolls(icon: (@Composable () -> Unit)?, title: (@Composable () -> Unit)?, text: (@Composable () -> Unit)?) {
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = if (icon != null) Alignment.CenterHorizontally else Alignment.Start) {
        icon?.let { CompositionLocalProvider(LocalContentColor provides CtrlColors.AccentText, it) }
        title?.let { CompositionLocalProvider(LocalContentColor provides CtrlColors.Text) { ProvideTextStyle(MaterialTheme.typography.headlineSmall, it) } }
        // The text can hold a part that scrolls by itself. That needs a limit, and this one is never reached.
        Box(Modifier.heightIn(max = 4000.dp)) { text?.invoke() }
    }
}

private val SheetShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)

/**
 * Bottom sheet on the surface colour with 26 dp top corners and no outline (the scrim separates it). A border
 * modifier can't be used here: ModalBottomSheet applies it before its own offset, so it was drawn in the wrong place.
 */
@Composable
fun CtrlSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = SheetShape,
        containerColor = CtrlColors.Surface,
        contentColor = CtrlColors.Text,
        tonalElevation = 0.dp,
        content = content,
    )
}

// ---------- Popup menus ----------

private val MenuShape = RoundedCornerShape(16.dp)

/**
 * Popup menu: the palette's surface with 16 dp corners and a 1 dp border, and no shadow or tonal elevation (the
 * shadow is drawn inside the popup window and showed up as a grey box around the menu).
 */
@Composable
fun CtrlDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: androidx.compose.ui.unit.DpOffset = androidx.compose.ui.unit.DpOffset(0.dp, 0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
        shape = MenuShape,
        containerColor = CtrlColors.Surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, CtrlColors.Border),
        content = content,
    )
}

/** Colours for items in a [CtrlDropdownMenu]: palette text, muted icons, palette disabled. */
@Composable
fun ctrlMenuItemColors(): MenuItemColors = MenuDefaults.itemColors(
    textColor = CtrlColors.Text,
    leadingIconColor = CtrlColors.Muted,
    trailingIconColor = CtrlColors.Muted,
    disabledTextColor = CtrlColors.Disabled,
    disabledLeadingIconColor = CtrlColors.Disabled,
    disabledTrailingIconColor = CtrlColors.Disabled,
)

/** A [CtrlDropdownMenu] item with the Ctrl item colours. */
@Composable
fun CtrlMenuItem(
    text: String,
    onClick: () -> Unit,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
) {
    DropdownMenuItem(
        text = { Text(text) },
        onClick = onClick,
        leadingIcon = leadingIcon?.let { icon -> { Icon(icon, null, Modifier.size(20.dp)) } },
        enabled = enabled,
        colors = ctrlMenuItemColors(),
    )
}

// ---------- Lists ----------

/** A plain list row (min 52 dp) with a 1 dp top divider, as in the Ctrl lists. */
@Composable
fun CtrlListRow(
    modifier: Modifier = Modifier,
    divider: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        if (divider) Box(Modifier.fillMaxWidth().padding(horizontal = Gutter).height(1.dp).background(CtrlColors.Divider))
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = Gutter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

/** Big icon tile used by empty states and the lock screen: 72 dp, 24 dp corners. */
@Composable
fun CtrlIconTile(icon: ImageVector, modifier: Modifier = Modifier, filled: Boolean = false) {
    Box(
        modifier
            .size(72.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (filled) CtrlColors.Accent else CtrlColors.Surface)
            .then(if (filled) Modifier else Modifier.border(1.dp, CtrlColors.Border, RoundedCornerShape(24.dp))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(30.dp), tint = if (filled) CtrlColors.OnAccent else CtrlColors.AccentText)
    }
}

/**
 * The selected tab's name next to its icon, only when it fits whole in the room the bar has left (large text,
 * display size, long translations): a cut-off "Cal…" helps nobody, and the other tabs keep their 48 dp. Decided on
 * every layout, so it comes back as soon as there's room again. TalkBack hears the name either way.
 */
@Composable
private fun TabLabel(label: String, style: androidx.compose.ui.text.TextStyle, color: Color) {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    androidx.compose.foundation.layout.BoxWithConstraints {
        val gap = with(androidx.compose.ui.platform.LocalDensity.current) { 8.dp.roundToPx() }
        val width = measurer.measure(label, style, maxLines = 1, softWrap = false).size.width
        if (gap + width <= constraints.maxWidth) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(8.dp))
                Text(label, style = style, color = color, maxLines = 1, softWrap = false)
            }
        } else {
            Box(Modifier.semantics { contentDescription = label })
        }
    }
}
