package com.droidspaces.app.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidspaces.app.R

/**
 * The top bar of every page, on the screen's own colour also while content scrolls under it.
 * Without [onBack] it has no arrow, as on a tab; [close] shows a cross in its place, for the first
 * page of something that ends. [titleStyle] is titleMedium for a unit's name, which is long.
 * [low] takes 16dp off it, for the terminal and the console, where every line of text counts.
 * With a [scroll] the title stands large under the bar and moves up into it with the page.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DsTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    close: Boolean = false,
    subtitle: String? = null,
    low: Boolean = false,
    scroll: TopAppBarScrollBehavior? = null,
    titleStyle: TextStyle = MaterialTheme.typography.titleLarge,
    actions: @Composable RowScope.() -> Unit = {},
) {
    if (scroll != null && !isShortHeight()) {
        LargeBar(title, modifier, onBack, scroll, actions)
        return
    }
    TopAppBar(
        title = {
            Column {
                Text(title, style = titleStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        modifier = modifier,
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    if (close) Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close))
                    else Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.back))
                }
            }
        },
        actions = actions,
        expandedHeight = if (low || isShortHeight()) 48.dp else TopAppBarDefaults.TopAppBarExpandedHeight,
        windowInsets = WindowInsets.statusBars,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.background,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LargeBar(
    title: String, modifier: Modifier, onBack: (() -> Unit)?, scroll: TopAppBarScrollBehavior, actions: @Composable RowScope.() -> Unit
) {
    val type = MaterialTheme.typography
    val large = type.displaySmall.copy(fontSize = 34.sp, lineHeight = 42.sp, fontWeight = FontWeight.Normal)
    // The bar takes its two title styles from the theme, and has no parameter for them
    MaterialTheme(typography = type.copy(displaySmall = large, headlineMedium = large)) {
        LargeTopAppBar(
            title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = modifier,
            navigationIcon = {
                if (onBack != null) IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.back))
                }
            },
            actions = actions,
            collapsedHeight = 56.dp,
            expandedHeight = 124.dp,
            windowInsets = WindowInsets.statusBars,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                scrolledContainerColor = MaterialTheme.colorScheme.background,
                navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                actionIconContentColor = MaterialTheme.colorScheme.onSurface
            ),
            scrollBehavior = scroll
        )
    }
}
