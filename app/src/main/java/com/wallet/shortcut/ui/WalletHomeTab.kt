package com.wallet.shortcut.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wallet.shortcut.DiscoveredWalletApp
import com.wallet.shortcut.R
import com.wallet.shortcut.SwitchTarget
import com.wallet.shortcut.data.TransactionRecord

@Composable
internal fun WalletHomeTab(
    selectedTarget: SwitchTarget,
    defaultWalletApp: DiscoveredWalletApp?,
    parsingProgress: ParsingProgress?,
    unseenParsedPayments: List<TransactionRecord>,
    visibleWalletApps: List<DiscoveredWalletApp>,
    cardBackground: Color,
    onOpenNow: () -> Unit,
    onOpenWalletApp: (String) -> Unit,
    onParsedPaymentsShown: (List<TransactionRecord>) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        WalletHeroCard(
            selectedTarget = selectedTarget,
            defaultWalletApp = defaultWalletApp,
            parsingProgress = parsingProgress,
            unseenParsedPayments = unseenParsedPayments,
            onParsedPaymentsShown = onParsedPaymentsShown
        )

        // Detected wallet apps (Google Wallet + installed NFC bank apps)
        if (visibleWalletApps.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                SectionHeader(stringResource(R.string.section_wallet_apps))

                visibleWalletApps.forEachIndexed { index, app ->
                    val subtitle = when {
                        app.isGoogleWallet -> stringResource(R.string.wallet_kind_google)
                        app.isPaymentCategory -> stringResource(R.string.wallet_kind_payment)
                        else -> stringResource(R.string.wallet_kind_nfc)
                    }
                    WalletAppRow(
                        app = app,
                        subtitle = subtitle,
                        shape = groupItemShape(index, visibleWalletApps.size),
                        cardBackground = cardBackground,
                        tag = "wallet_app_${app.packageName}",
                        onClick = { onOpenWalletApp(app.packageName) }
                    )
                }
            }
        }

        // Direct shortcut to default wallet system settings
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            SectionHeader(stringResource(R.string.section_default_wallet))

            val switchSubtitle = when (selectedTarget) {
                SwitchTarget.NFC_PAYMENTS -> stringResource(R.string.target_nfc_opens)
                SwitchTarget.DEFAULT_APPS -> stringResource(R.string.target_defaults_opens)
            }

            GroupedActionRow(
                title = stringResource(R.string.switch_default_wallet),
                subtitle = switchSubtitle,
                iconRes = R.drawable.ic_nfc_monochrome,
                badgeContainer = MaterialTheme.colorScheme.tertiaryFixed,
                badgeContent = MaterialTheme.colorScheme.onTertiaryFixed,
                trailingIconRes = R.drawable.ic_open_in_new,
                shape = singleGroupShape(),
                cardBackground = cardBackground,
                tag = "button_open_now",
                onClick = onOpenNow
            )
        }
    }
}

@Composable
private fun WalletAppRow(
    app: DiscoveredWalletApp,
    subtitle: String,
    shape: Shape,
    cardBackground: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag),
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
            AppIconOrFallback(packageName = app.packageName)

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            if (app.isDefault) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.testTag("badge_default_${app.packageName}")
                ) {
                    Text(
                        text = stringResource(R.string.badge_default),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))
            }

            Icon(
                painter = painterResource(R.drawable.ic_open_in_new),
                contentDescription = stringResource(R.string.cd_open_app, app.label),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
