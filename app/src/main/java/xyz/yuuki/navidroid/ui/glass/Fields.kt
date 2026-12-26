package xyz.yuuki.navidroid.ui.glass

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import xyz.yuuki.navidroid.ui.OnAccent

/** A search box that takes the cursor wherever it's touched. [busy] turns its magnifier into a spinner. */
@Composable
internal fun SearchField(
    value: TextFieldValue, onChange: (TextFieldValue) -> Unit, hint: String, modifier: Modifier, focus: FocusRequester = remember { FocusRequester() }, busy: Boolean = false, onFocus: (Boolean) -> Unit = {},
) {
    val p = LocalPalette.current
    val q = rememberPress()
    val keyboard = LocalSoftwareKeyboardController.current
    val manager = LocalFocusManager.current
    // Taking the cursor selects what's there, so that typing replaces it. The tap that brought it then places the cursor,
    // so the first change of only the selection is turned back into all of it.
    var selecting by remember { mutableStateOf(false) }
    fun all(v: TextFieldValue) = v.copy(selection = TextRange(0, v.text.length))
    Row(
        modifier.heightIn(min = 44.dp).clip(Capsule).then(q.glow).then(q.gestures).pointerInput(Unit) { detectTapGestures { focus.requestFocus(); keyboard?.show() } }.padding(start = 14.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
    ) {
        if (busy) Spinner(size = 18.dp) else Glyph(GlassIcons.Search, 18.dp, p.text2, Modifier.graphicsLayer { scaleX = 1f + 0.18f * q.progress; scaleY = scaleX })
        BasicTextField(
            value, { onChange(if (selecting && it.text == value.text) all(it) else it); selecting = false },
            Modifier.weight(1f).focusRequester(focus).onFocusChanged { if (it.isFocused && value.text.isNotEmpty()) { onChange(all(value)); selecting = true }; onFocus(it.isFocused) },
            textStyle = glassText(17f, color = p.text), singleLine = true, cursorBrush = SolidColor(p.accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { manager.clearFocus() }),
        ) { text ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.text.isEmpty()) Text(hint, style = glassText(17f, color = p.text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
                text()
            }
        }
        if (value.text.isEmpty()) Spacer(Modifier.width(6.dp)) else Box(Modifier.size(44.dp).tap("Clear", mark = HeldDisc) { onChange(TextFieldValue()) }, Alignment.Center) { Glyph(GlassIcons.Clear, 18.dp, p.text2) }
    }
}

/** A flat capsule: a filter that is [on] or not, or with null just something to do. With [bare] only its icon is seen. */
@Composable
internal fun Chip(label: String, on: Boolean? = null, icon: ImageVector? = null, bare: Boolean = false, onClick: () -> Unit) {
    val p = LocalPalette.current
    val ink = if (on == true) OnAccent else p.text
    val q = rememberPress()
    Box(Modifier.heightIn(min = 44.dp).then(q.gestures).tap(onClick = onClick).semantics { if (on != null) selected = on; if (bare) contentDescription = label }, Alignment.Center) {
        Row(q.surface(if (on == true) p.accent else p.fill).heightIn(min = 34.dp).padding(horizontal = if (bare) 12.dp else 14.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) {
            if (icon != null) Glyph(icon, 17.dp, ink)
            if (!bare) Text(label, style = glassText(15f, 500, ink), maxLines = 1)
        }
    }
}
