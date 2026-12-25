package xyz.yuuki.navidroid.ui.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.floor
import androidx.compose.material3.AlertDialog as M3AlertDialog
import androidx.compose.material3.Button as M3Button
import androidx.compose.material3.CircularProgressIndicator as M3CircularProgressIndicator
import androidx.compose.material3.DropdownMenu as M3DropdownMenu
import androidx.compose.material3.DropdownMenuItem as M3DropdownMenuItem
import androidx.compose.material3.HorizontalDivider as M3HorizontalDivider
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.material3.IconButton as M3IconButton
import androidx.compose.material3.LinearProgressIndicator as M3LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet as M3ModalBottomSheet
import androidx.compose.material3.OutlinedButton as M3OutlinedButton
import androidx.compose.material3.OutlinedTextField as M3OutlinedTextField
import androidx.compose.material3.RadioButton as M3RadioButton
import androidx.compose.material3.Slider as M3Slider
import androidx.compose.material3.Switch as M3Switch
import androidx.compose.material3.TextButton as M3TextButton
import androidx.compose.material3.TextField as M3TextField

// Material's names and parameters for what both styles share: Classic gets the original, Liquid Glass its own. A screen
// chooses by importing from here. Colours passed in only count in Liquid Glass where they say something, like a fill.

@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit, confirmButton: @Composable () -> Unit, modifier: Modifier = Modifier, dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null, text: (@Composable () -> Unit)? = null, containerColor: Color = AlertDialogDefaults.containerColor,
) = if (isGlass) GlassDialog(onDismissRequest, title, text, confirmButton, dismissButton)
else M3AlertDialog(onDismissRequest, confirmButton, modifier, dismissButton, title = title, text = text, containerColor = containerColor)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModalBottomSheet(
    onDismissRequest: () -> Unit, modifier: Modifier = Modifier, sheetState: SheetState = rememberModalBottomSheetState(),
    containerColor: Color = BottomSheetDefaults.ContainerColor, content: @Composable ColumnScope.() -> Unit,
) = if (isGlass) GlassSheet(onDismissRequest, content) else M3ModalBottomSheet(onDismissRequest, modifier, sheetState, containerColor = containerColor, content = content)

/** In Liquid Glass it grows out of what it's placed in, as Material's hangs from it. */
@Composable
fun DropdownMenu(expanded: Boolean, onDismissRequest: () -> Unit, modifier: Modifier = Modifier, containerColor: Color = MenuDefaults.containerColor, content: @Composable ColumnScope.() -> Unit) {
    if (!isGlass) return M3DropdownMenu(expanded, onDismissRequest, modifier, containerColor = containerColor, content = content)
    val a = rememberAnchor()
    Spacer(Modifier.onGloballyPositioned { a.at = it.parentLayoutCoordinates })
    GlassMenu(expanded, onDismissRequest, a, content = content)
}

@Composable
fun DropdownMenuItem(
    text: @Composable () -> Unit, onClick: () -> Unit, modifier: Modifier = Modifier, leadingIcon: (@Composable () -> Unit)? = null, trailingIcon: (@Composable () -> Unit)? = null, enabled: Boolean = true,
) = if (isGlass) GlassMenuItem(text, onClick, enabled, leading = leadingIcon, trailing = trailingIcon) else M3DropdownMenuItem(text, onClick, modifier, leadingIcon, trailingIcon, enabled)

@Composable
fun HorizontalDivider(modifier: Modifier = Modifier, color: Color = DividerDefaults.color) = when {
    !isGlass -> M3HorizontalDivider(modifier, color = color)
    LocalMenu.current != null -> MenuRule()
    else -> Box(modifier.fillMaxWidth().height(0.7.dp).background(LocalPalette.current.line))
}

@Composable
fun Icon(imageVector: ImageVector, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) =
    M3Icon(if (isGlass) glassIcon(imageVector) else imageVector, contentDescription, modifier, tint)

@Composable
fun Switch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true, colors: SwitchColors = SwitchDefaults.colors()) =
    if (isGlass) GlassSwitch(checked, onCheckedChange, modifier, enabled) else M3Switch(checked, onCheckedChange, modifier, enabled = enabled, colors = colors)

@Composable
fun Slider(
    value: Float, onValueChange: (Float) -> Unit, modifier: Modifier = Modifier, valueRange: ClosedFloatingPointRange<Float> = 0f..1f, steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null, colors: SliderColors = SliderDefaults.colors(),
) = if (isGlass) GlassSlider(value, onValueChange, modifier, valueRange, steps, onValueChangeFinished, colors.activeTrackColor)
else M3Slider(value, onValueChange, modifier, valueRange = valueRange, steps = steps, onValueChangeFinished = onValueChangeFinished, colors = colors)

/** A capsule with an action. */
@Composable
fun CapsuleButton(onClick: () -> Unit, modifier: Modifier, enabled: Boolean, fill: Color, ink: Color, contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 8.dp), content: @Composable RowScope.() -> Unit) = Row(
    modifier.clip(Capsule).background(fill).clickable(enabled, role = Role.Button, onClick = onClick).defaultMinSize(64.dp, 44.dp).padding(contentPadding),
    Arrangement.Center, Alignment.CenterVertically,
) { CompositionLocalProvider(LocalContentColor provides ink, LocalTextStyle provides glassText(16f, 600, leading = 1.2f)) { content() } }

@Composable
fun Button(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, colors: ButtonColors = ButtonDefaults.buttonColors(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding, content: @Composable RowScope.() -> Unit,
) = if (isGlass) CapsuleButton(onClick, modifier, enabled, if (enabled) colors.containerColor else colors.disabledContainerColor, if (enabled) colors.contentColor else colors.disabledContentColor, contentPadding, content)
else M3Button(onClick, modifier, enabled, colors = colors, contentPadding = contentPadding, content = content)

@Composable
fun OutlinedButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) =
    if (isGlass) LocalPalette.current.run { CapsuleButton(onClick, modifier.alpha(if (enabled) 1f else .4f), enabled, fill, text, content = content) } else M3OutlinedButton(onClick, modifier, enabled, content = content)

@Composable
fun TextButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) = when {
    !isGlass -> M3TextButton(onClick, modifier, enabled, content = content)
    // The buttons of a dialog fill its width in equal parts.
    LocalInDialog.current -> LocalPalette.current.run { CapsuleButton(onClick, modifier.fillMaxWidth().alpha(if (enabled) 1f else .4f), enabled, fill, accent, content = content) }
    else -> Row(
        modifier.alpha(if (enabled) 1f else .4f).clip(Capsule).clickable(enabled, role = Role.Button, onClick = onClick).defaultMinSize(44.dp, 40.dp).padding(horizontal = 12.dp, vertical = 6.dp),
        Arrangement.Center, Alignment.CenterVertically,
    ) { CompositionLocalProvider(LocalContentColor provides LocalPalette.current.accent, LocalTextStyle provides glassText(15.5f, 500)) { content() } }
}

@Composable
fun IconButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
    if (!isGlass) return M3IconButton(onClick, modifier, enabled, content = content)
    Box(modifier.clip(Capsule).clickable(enabled, role = Role.Button, onClick = onClick).defaultMinSize(44.dp, 44.dp), Alignment.Center) {
        // As Material does: an icon with a colour of its own, like a saved heart, keeps it.
        CompositionLocalProvider(LocalContentColor provides LocalContentColor.current.let { if (enabled) it else it.copy(alpha = .3f) }) { content() }
    }
}

/** In Liquid Glass, iOS' check on the chosen row and nothing on the others. */
@Composable
fun RadioButton(selected: Boolean, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    if (!isGlass) return M3RadioButton(selected, onClick, modifier)
    val on = selected
    Box(modifier.size(44.dp).then(if (onClick != null) Modifier.tap(role = Role.RadioButton, onClick = onClick) else Modifier).semantics { role = Role.RadioButton; this.selected = on }, Alignment.Center) {
        if (selected) Glyph(GlassIcons.Check, 18.dp, LocalPalette.current.accent)
    }
}

@Composable
fun OutlinedTextField(
    value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, label: (@Composable () -> Unit)? = null, placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null, trailingIcon: (@Composable () -> Unit)? = null, supportingText: (@Composable () -> Unit)? = null, isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None, keyboardOptions: KeyboardOptions = KeyboardOptions.Default, keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false, maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE, minLines: Int = 1, shape: Shape = OutlinedTextFieldDefaults.shape, colors: TextFieldColors = OutlinedTextFieldDefaults.colors(),
) = if (isGlass) GlassField(value, onValueChange, modifier, enabled, label, placeholder, leadingIcon, trailingIcon, supportingText, isError, visualTransformation, keyboardOptions, keyboardActions, singleLine, maxLines, minLines)
else M3OutlinedTextField(
    value, onValueChange, modifier, enabled, label = label, placeholder = placeholder, leadingIcon = leadingIcon, trailingIcon = trailingIcon, supportingText = supportingText, isError = isError,
    visualTransformation = visualTransformation, keyboardOptions = keyboardOptions, keyboardActions = keyboardActions, singleLine = singleLine, maxLines = maxLines, minLines = minLines, shape = shape, colors = colors,
)

@Composable
fun TextField(
    value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, label: (@Composable () -> Unit)? = null, placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null, trailingIcon: (@Composable () -> Unit)? = null, supportingText: (@Composable () -> Unit)? = null, isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None, keyboardOptions: KeyboardOptions = KeyboardOptions.Default, keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false, shape: Shape = TextFieldDefaults.shape, colors: TextFieldColors = TextFieldDefaults.colors(),
) = if (isGlass) GlassField(value, onValueChange, modifier, enabled, label, placeholder, leadingIcon, trailingIcon, supportingText, isError, visualTransformation, keyboardOptions, keyboardActions, singleLine)
else M3TextField(
    value, onValueChange, modifier, enabled, label = label, placeholder = placeholder, leadingIcon = leadingIcon, trailingIcon = trailingIcon, supportingText = supportingText, isError = isError,
    visualTransformation = visualTransformation, keyboardOptions = keyboardOptions, keyboardActions = keyboardActions, singleLine = singleLine, shape = shape, colors = colors,
)

/** A filled field without lines. Material's underneath, for its labels, errors and what it tells a screen reader. */
@Composable
private fun GlassField(
    value: String, onValueChange: (String) -> Unit, modifier: Modifier, enabled: Boolean, label: (@Composable () -> Unit)?, placeholder: (@Composable () -> Unit)?,
    leadingIcon: (@Composable () -> Unit)?, trailingIcon: (@Composable () -> Unit)?, supportingText: (@Composable () -> Unit)?, isError: Boolean,
    visualTransformation: VisualTransformation, keyboardOptions: KeyboardOptions, keyboardActions: KeyboardActions, singleLine: Boolean, maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE, minLines: Int = 1,
) {
    val p = LocalPalette.current
    val none = Color.Transparent
    M3TextField(
        value, onValueChange, modifier, enabled, textStyle = glassText(17f), label = label, placeholder = placeholder, leadingIcon = leadingIcon, trailingIcon = trailingIcon, supportingText = supportingText,
        isError = isError, visualTransformation = visualTransformation, keyboardOptions = keyboardOptions, keyboardActions = keyboardActions, singleLine = singleLine, maxLines = maxLines, minLines = minLines,
        shape = RoundedCornerShape(18.dp),
        colors = TextFieldDefaults.colors(
            focusedTextColor = p.text, unfocusedTextColor = p.text, disabledTextColor = p.text3, errorTextColor = p.text, cursorColor = p.accent, errorCursorColor = p.danger,
            focusedContainerColor = p.fill, unfocusedContainerColor = p.fill, disabledContainerColor = p.fill, errorContainerColor = p.danger.copy(alpha = .14f),
            focusedIndicatorColor = none, unfocusedIndicatorColor = none, disabledIndicatorColor = none, errorIndicatorColor = none,
            focusedLabelColor = p.text2, unfocusedLabelColor = p.text2, focusedPlaceholderColor = p.text2, unfocusedPlaceholderColor = p.text2,
            focusedLeadingIconColor = p.text2, unfocusedLeadingIconColor = p.text2, focusedTrailingIconColor = p.text2, unfocusedTrailingIconColor = p.text2,
        ),
    )
}

/** iOS' activity indicator: eight strokes fading in turn. */
@Composable
fun Spinner(modifier: Modifier = Modifier, color: Color = LocalPalette.current.text2, size: Dp = 24.dp) {
    val turn = rememberInfiniteTransition(label = "spinner").animateFloat(0f, 8f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "turn")
    // Drawn again only when a stroke changes.
    val now by remember(turn) { derivedStateOf { floor(turn.value).toInt() } }
    Box(modifier.progressSemantics().defaultMinSize(size, size).drawBehind {
        val r = this.size.minDimension / 2
        repeat(8) { i ->
            rotate(i * 45f) { drawLine(color, Offset(center.x, center.y - r * .5f), Offset(center.x, center.y - r * .9f), r * .2f, StrokeCap.Round, alpha = 1f - .8f * ((now - i + 8) % 8) / 7f) }
        }
    })
}

@Composable
fun CircularProgressIndicator(modifier: Modifier = Modifier, color: Color = ProgressIndicatorDefaults.circularColor, strokeWidth: Dp = ProgressIndicatorDefaults.CircularStrokeWidth) =
    if (isGlass) Spinner(modifier, LocalPalette.current.text2) else M3CircularProgressIndicator(modifier, color, strokeWidth)

@Composable
fun LinearProgressIndicator(progress: () -> Float, modifier: Modifier = Modifier, color: Color = ProgressIndicatorDefaults.linearColor, trackColor: Color = ProgressIndicatorDefaults.linearTrackColor, drawStopIndicator: (DrawScope.() -> Unit)? = null) {
    if (!isGlass) return if (drawStopIndicator == null) M3LinearProgressIndicator(progress, modifier, color, trackColor) else M3LinearProgressIndicator(progress, modifier, color, trackColor, drawStopIndicator = drawStopIndicator)
    val fill = LocalPalette.current.fill
    Box(modifier.progressSemantics(progress().coerceIn(0f, 1f)).defaultMinSize(120.dp, 5.dp).clip(Capsule).drawBehind {
        drawRect(fill)
        drawRect(color, size = size.copy(width = size.width * progress().coerceIn(0f, 1f)))
    })
}
