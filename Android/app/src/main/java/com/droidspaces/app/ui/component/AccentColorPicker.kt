package com.droidspaces.app.ui.component

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.droidspaces.app.R
import com.droidspaces.app.ui.theme.ThemePalette
import com.droidspaces.app.ui.theme.isDark

/**
 * One row of a settings group: the picked theme's name over the swatches, which scroll sideways.
 * The first, where the phone [hasSystemColors], is the wallpaper's own, and null to [selected] and
 * [onSelect].
 */
@Composable
fun AccentColorPicker(hasSystemColors: Boolean, selected: ThemePalette?, onSelect: (ThemePalette?) -> Unit) {
    val systemColors = stringResource(R.string.system_colors)
    Column(Modifier.groupRow().fillMaxWidth().padding(top = 16.dp, bottom = 12.dp)) {
        Row(Modifier.padding(horizontal = rowInset()), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.color_theme), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(
                selected?.displayName ?: systemColors,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        LazyRow(
            modifier = Modifier.padding(top = 8.dp).selectableGroup(),
            // A swatch keeps 6 around itself for its ring, so the circles start on the row's own line
            contentPadding = PaddingValues(horizontal = rowInset() - 6.dp)
        ) {
            if (hasSystemColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) item(key = "system") {
                val (fill, glyph) = wallpaperColors()
                Swatch(systemColors, fill, selected == null, onClick = { onSelect(null) }) {
                    Icon(Icons.Outlined.Wallpaper, contentDescription = null, tint = glyph, modifier = Modifier.size(18.dp))
                }
            }
            items(ThemePalette.choices, key = { it.name }) { palette ->
                Swatch(palette.displayName, palette.swatch.first(), palette == selected, onClick = { onSelect(palette) })
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.S)
@Composable
private fun wallpaperColors(): Pair<Color, Color> {
    val context = LocalContext.current
    val scheme = if (MaterialTheme.colorScheme.isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    return scheme.primary to scheme.onPrimary
}

/** A circle of the theme's colour. The picked one gets a ring, which fades in. */
@Composable
private fun Swatch(name: String, color: Color, selected: Boolean, onClick: () -> Unit, content: @Composable () -> Unit = {}) {
    val picked = animateFloatAsState(if (selected) 1f else 0f, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "swatch_picked")
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name }
            .drawBehind {
                val ring = 2.dp.toPx()
                drawCircle(color, radius = (size.width - ring) / 2, alpha = picked.value, style = Stroke(ring))
            }
            .padding(6.dp)
            .background(color, CircleShape),
        contentAlignment = Alignment.Center
    ) { content() }
}
