package com.wallet.shortcut.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wallet.shortcut.R

/** How to reach Tap to Pay from outside the app: instructions only, nothing here is tappable. */
@Composable
internal fun ShortcutsSubScreen(pageBackground: Color, cardBackground: Color, onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            SubScreenTopBar(
                title = stringResource(R.string.set_up_shortcuts),
                subtitle = stringResource(R.string.set_up_shortcuts_subtitle),
                cardBackground = cardBackground,
                backTag = "button_shortcuts_back",
                onBack = onBack
            )

            Column(
                modifier = Modifier.testTag("shortcuts_instructions"),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                StaticInfoRow(
                    title = stringResource(R.string.qs_tile),
                    subtitle = stringResource(R.string.qs_tile_subtitle),
                    iconRes = R.drawable.ic_wallet_monochrome,
                    badgeContainer = MaterialTheme.colorScheme.tertiaryFixed,
                    badgeContent = MaterialTheme.colorScheme.onTertiaryFixed,
                    shape = topGroupShape(),
                    cardBackground = cardBackground
                )

                StaticInfoRow(
                    title = stringResource(R.string.lock_screen_shortcuts),
                    subtitle = stringResource(R.string.lock_screen_shortcuts_subtitle),
                    iconRes = R.drawable.ic_lock_monochrome,
                    badgeContainer = MaterialTheme.colorScheme.secondaryFixed,
                    badgeContent = MaterialTheme.colorScheme.onSecondaryFixed,
                    shape = middleGroupShape(),
                    cardBackground = cardBackground
                )

                StaticInfoRow(
                    title = stringResource(R.string.quick_tap),
                    subtitle = stringResource(R.string.quick_tap_subtitle),
                    iconRes = R.drawable.ic_touch_monochrome,
                    badgeContainer = MaterialTheme.colorScheme.primaryFixed,
                    badgeContent = MaterialTheme.colorScheme.onPrimaryFixed,
                    shape = bottomGroupShape(),
                    cardBackground = cardBackground
                )
            }
        }

        TopEdgeFadeScrim(
            pageBackground = pageBackground,
            modifier = Modifier.align(Alignment.TopCenter)
        )
        BottomEdgeFadeScrim(
            pageBackground = pageBackground,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun StaticInfoRow(
    title: String,
    subtitle: String,
    @DrawableRes iconRes: Int,
    badgeContainer: Color,
    badgeContent: Color,
    shape: Shape,
    cardBackground: Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = cardBackground,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(
                iconRes = iconRes,
                containerColor = badgeContainer,
                contentColor = badgeContent
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
