package com.droidspaces.app.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import com.droidspaces.app.ui.theme.isDark

/** What a container is doing, as [DistroIcon] draws it. The word for it always stands beside the icon. */
enum class DistroIconState { Running, Stopped, Changing, Failed }

/**
 * A container's distro icon, which is also its status: in the distro's own colour ([brand], or the
 * theme's) while it runs, grey while it does not, with a ring around it while it changes. There are no
 * status dots in this app.
 * [ring] is off where something else on the page already says that work goes on.
 */
@Composable
fun DistroIcon(icon: Painter, state: DistroIconState, modifier: Modifier = Modifier, brand: Color? = null, ring: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (state) {
        // A tint of it under a glyph pulled towards the text colour, so every brand can be read in both modes
        DistroIconState.Running -> (brand ?: colors.primary).let {
            lerp(colors.surfaceContainer, it, if (colors.isDark) 0.24f else 0.14f) to lerp(it, colors.onSurface, if (colors.isDark) 0.45f else 0.25f)
        }
        DistroIconState.Stopped -> colors.surfaceContainerHighest to colors.onSurfaceVariant
        DistroIconState.Changing -> colors.secondaryContainer to colors.onSecondaryContainer
        DistroIconState.Failed -> colors.errorContainer to colors.onErrorContainer
    }
    val motion = MaterialTheme.motionScheme
    // Read while drawing only, so a change never recomposes the card around it
    val fill = animateColorAsState(container, motion.defaultEffectsSpec(), label = "distro_fill")
    val glyph = animateColorAsState(content, motion.defaultEffectsSpec(), label = "distro_glyph")
    Box(
        modifier = modifier
            .size(40.dp)
            .drawBehind { drawRoundRect(fill.value, cornerRadius = CornerRadius(12.dp.toPx())) },
        contentAlignment = Alignment.Center
    ) {
        // With a ColorProducer, Icon draws again only when the color changes. So a new icon needs an
        // Icon of its own, or it stays unseen until the container changes state
        key(icon) {
            Icon(icon, tint = ColorProducer { glyph.value }, contentDescription = null, modifier = Modifier.size(24.dp))
        }
        AnimatedVisibility(
            visible = ring && state == DistroIconState.Changing,
            enter = fadeIn(motion.defaultEffectsSpec()),
            exit = fadeOut(motion.defaultEffectsSpec()),
            // Drawn 4dp outside the icon and taking no space, so nothing moves when it appears
            modifier = Modifier.requiredSize(54.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.requiredSize(54.dp),
                strokeWidth = 3.dp,
                trackColor = Color.Transparent
            )
        }
    }
}
