package com.wallet.shortcut.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.graphics.shapes.Morph
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.wallet.shortcut.DiscoveredWalletApp
import com.wallet.shortcut.R
import com.wallet.shortcut.SwitchTarget
import com.wallet.shortcut.data.TransactionRecord
import com.wallet.shortcut.data.formatMinorAmount
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/** Long enough to see the card react, even when the local parser finishes within a frame. */
private const val MIN_READING_MS = 1_100L

/** Once the reveal has played this long it counts as seen; leaving earlier replays it on return. */
private const val REVEAL_MS = 1_500L
private const val REVEAL_HOLD_MS = 4_000L

private const val AMOUNT_COUNT_UP_MS = 900
private const val RING_CYCLE_MS = 2_400
private const val RING_COUNT = 3
private const val BADGE_TURN_MS = 5_000
private const val BADGE_MORPH_MS = 800
private const val FULL_TURN = 360f

private const val WAVE_MS = 750
private const val TEXT_FADE_MS = 180
private const val TEXT_AFTER_WAVE_MS = 330

/** Fractions of the wave's growth during which it passes the badge and the text. */
private val WavePassesBadge = 0.25f..0.5f
private val WaveReachesText = 0.4f..0.7f

private fun Float.progressWithin(range: ClosedFloatingPointRange<Float>): Float =
    ((this - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)

private val HeroPadding = 24.dp
private val BadgeSize = 92.dp

/** What the hero is showing. Driven by [rememberHeroPhase], not directly by the sync state. */
@Immutable
private sealed interface HeroPhase {
    data object Idle : HeroPhase
    data object Reading : HeroPhase
    data class Logged(val payments: List<TransactionRecord>) : HeroPhase
}

/**
 * Home hero. At rest it shows the default wallet; while queued notifications are parsed its badge
 * spins and sends out contactless rings, and each parsed payment floods the card with color and
 * counts up the amount.
 */
@Composable
internal fun WalletHeroCard(
    selectedTarget: SwitchTarget,
    defaultWalletApp: DiscoveredWalletApp?,
    parsingProgress: ParsingProgress?,
    unseenParsedPayments: List<TransactionRecord>,
    onParsedPaymentsShown: (List<TransactionRecord>) -> Unit,
    modifier: Modifier = Modifier
) {
    val phase by rememberHeroPhase(parsingProgress != null, unseenParsedPayments, onParsedPaymentsShown)
    val colors = MaterialTheme.colorScheme
    val wave = animateFloatAsState(
        targetValue = if (phase is HeroPhase.Logged) 1f else 0f,
        animationSpec = tween(durationMillis = WAVE_MS, easing = FastOutSlowInEasing),
        label = "hero_wave"
    )
    val contentColor = lerp(colors.onPrimaryContainer, colors.onPrimary, wave.value.progressWithin(WaveReachesText))

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hero_wallet_card"),
        shape = RoundedCornerShape(32.dp),
        color = colors.primaryContainer,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier
                .heroBackdrop(phase = phase, wave = wave, waveColor = colors.primary, ringColor = contentColor)
                .heightIn(min = 208.dp)
                .padding(HeroPadding),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AnimatedContent(
                targetState = phase,
                modifier = Modifier
                    .weight(1f)
                    .align(Alignment.Bottom)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                    .testTag(phase.textTag(hasDefaultWallet = defaultWalletApp != null)),
                contentAlignment = Alignment.BottomStart,
                transitionSpec = {
                    // When the card changes color, the new text waits until the wave has passed beneath it.
                    val crossesWave = initialState is HeroPhase.Logged || targetState is HeroPhase.Logged
                    val delay = if (crossesWave) TEXT_AFTER_WAVE_MS else TEXT_FADE_MS / 2
                    val enter = fadeIn(tween(TEXT_FADE_MS, delay)) + slideInVertically(tween(TEXT_FADE_MS * 2, delay)) { it / 6 }
                    enter togetherWith fadeOut(tween(TEXT_FADE_MS / 2)) using SizeTransform(clip = false)
                },
                label = "hero_text"
            ) { shown ->
                when (shown) {
                    HeroPhase.Idle -> IdleText(selectedTarget, defaultWalletApp)
                    HeroPhase.Reading -> ReadingText(parsingProgress)
                    is HeroPhase.Logged -> LoggedText(shown.payments)
                }
            }
            HeroBadge(phase, wave)
        }
    }
}

/**
 * Turns sync state into a watchable sequence: reading (for at least [MIN_READING_MS]), then the
 * payments, then back to idle. It only advances while the screen is resumed, so a payment parsed
 * behind the notification shade or another app is still revealed once the user can see it.
 */
@Composable
private fun rememberHeroPhase(
    isParsing: Boolean,
    unseenPayments: List<TransactionRecord>,
    onShown: (List<TransactionRecord>) -> Unit
): State<HeroPhase> {
    val phase = remember { mutableStateOf<HeroPhase>(HeroPhase.Idle) }
    val currentIsParsing by rememberUpdatedState(isParsing)
    val currentUnseen by rememberUpdatedState(unseenPayments)
    val currentOnShown by rememberUpdatedState(onShown)
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                if (!currentIsParsing && currentUnseen.isEmpty()) phase.value = HeroPhase.Idle
                snapshotFlow { currentIsParsing || currentUnseen.isNotEmpty() }.first { it }
                phase.value = HeroPhase.Reading
                delay(MIN_READING_MS)
                snapshotFlow { currentIsParsing }.first { !it }

                val payments = currentUnseen
                // Nothing to reveal when every queued alert turned out not to be a payment.
                if (payments.isEmpty()) continue
                phase.value = HeroPhase.Logged(payments)
                delay(REVEAL_MS)
                currentOnShown(payments)
                delay(REVEAL_HOLD_MS)
            }
        }
    }
    return phase
}

/** Draws the contactless rings and the color wave, both centered on the badge. */
@Composable
private fun Modifier.heroBackdrop(phase: HeroPhase, wave: State<Float>, waveColor: Color, ringColor: Color): Modifier {
    val isReading = phase == HeroPhase.Reading
    val ringAlpha by animateFloatAsState(
        targetValue = if (isReading) 0.42f else 0.16f,
        animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
        label = "hero_ring_alpha"
    )
    // Rings at 0 and 1 look identical, so stopping at 1 leaves them at rest without a jump.
    val ringProgress = remember { Animatable(0f) }
    LaunchedEffect(isReading) {
        if (isReading) {
            ringProgress.snapTo(ringProgress.value % 1f)
            ringProgress.animateTo(1f, infiniteRepeatable(tween(RING_CYCLE_MS, easing = LinearEasing)))
        } else if (ringProgress.value > 0f) {
            ringProgress.animateTo(1f, tween(BADGE_MORPH_MS))
        }
    }

    return drawBehind {
        val badgeRadius = BadgeSize.toPx() / 2f
        val inset = HeroPadding.toPx() + badgeRadius
        val center = Offset(if (layoutDirection == LayoutDirection.Rtl) inset else size.width - inset, inset)
        val reach = hypot(size.width - inset, max(inset, size.height - inset))

        if (wave.value > 0f) drawCircle(color = waveColor, radius = reach * wave.value, center = center)

        val stroke = Stroke(width = 2.dp.toPx())
        for (index in 0 until RING_COUNT) {
            val progress = (ringProgress.value + index.toFloat() / RING_COUNT) % 1f
            drawCircle(
                color = ringColor.copy(alpha = ringAlpha * (1f - progress)),
                // Starts inside the badge, so the newest ring emerges from behind its edge.
                radius = lerp(badgeRadius * 0.7f, reach * 0.8f, progress),
                center = center,
                style = stroke
            )
        }
    }
}

/** One badge for every phase: a cookie at rest, turning and flexing while reading, a burst when done. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HeroBadge(phase: HeroPhase, wave: State<Float>) {
    val isLogged = phase is HeroPhase.Logged
    val colors = MaterialTheme.colorScheme
    val spatial = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    // The badge has the wave's color until the wave has grown past it, and so never blends into the card.
    val inversion = wave.value.progressWithin(WavePassesBadge)
    val container = lerp(colors.primary, colors.primaryContainer, inversion)
    val content = lerp(colors.onPrimary, colors.onPrimaryContainer, inversion)

    val readingMorph = remember { Morph(MaterialShapes.Cookie9Sided, MaterialShapes.Clover8Leaf) }
    val loggedMorph = remember { Morph(MaterialShapes.Cookie9Sided, MaterialShapes.SoftBurst) }
    val flex = remember { Animatable(0f) }
    val turn = remember { Animatable(0f) }
    val burst = remember { Animatable(0f) }

    // Both morphs start from the cookie, so one has to be back there before the other begins.
    LaunchedEffect(phase) {
        if (phase == HeroPhase.Reading) {
            burst.animateTo(0f, tween(durationMillis = 200))
            flex.animateTo(1f, infiniteRepeatable(tween(BADGE_MORPH_MS), RepeatMode.Reverse))
        } else {
            flex.animateTo(0f, tween(durationMillis = 120))
            burst.animateTo(if (isLogged) 1f else 0f, spatial)
        }
    }
    LaunchedEffect(phase == HeroPhase.Reading) {
        if (phase == HeroPhase.Reading) {
            turn.snapTo(turn.value % FULL_TURN)
            turn.animateTo(turn.value + FULL_TURN, infiniteRepeatable(tween(BADGE_TURN_MS, easing = LinearEasing)))
        } else {
            // Spin out the rest of the turn so the badge always comes to rest upright.
            turn.animateTo(ceil(turn.value / FULL_TURN) * FULL_TURN, spatial)
        }
    }

    Box(
        modifier = Modifier
            .size(BadgeSize)
            .drawWithCache {
                val path = Path()
                val scaleToSize = Matrix().apply { scale(size.width, size.height) }
                onDrawBehind {
                    if (burst.value > 0f) {
                        loggedMorph.toPath(burst.value.coerceAtMost(1f), path)
                    } else {
                        readingMorph.toPath(flex.value, path)
                    }
                    path.transform(scaleToSize)
                    rotate(turn.value) { drawPath(path, container) }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = phase.iconRes(),
            transitionSpec = {
                (scaleIn(spatial, initialScale = 0.4f) + fadeIn()) togetherWith (scaleOut(targetScale = 0.4f) + fadeOut())
            },
            label = "badge_icon"
        ) { iconRes ->
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(40.dp)
            )
        }
    }
}

@DrawableRes
private fun HeroPhase.iconRes(): Int = when (this) {
    HeroPhase.Idle -> R.drawable.ic_nfc_monochrome
    HeroPhase.Reading -> R.drawable.ic_sparkle_monochrome
    is HeroPhase.Logged -> R.drawable.ic_check
}

private fun HeroPhase.textTag(hasDefaultWallet: Boolean): String = when (this) {
    HeroPhase.Idle -> if (hasDefaultWallet) "hero_default_wallet_badge" else "hero_idle"
    HeroPhase.Reading -> "hero_reading"
    is HeroPhase.Logged -> "hero_payment_logged"
}

@Composable
private fun IdleText(selectedTarget: SwitchTarget, defaultWalletApp: DiscoveredWalletApp?) {
    HeroText(
        iconPackage = defaultWalletApp?.packageName,
        label = defaultWalletApp?.let { stringResource(R.string.section_default_wallet) },
        supporting = when (selectedTarget) {
            SwitchTarget.NFC_PAYMENTS -> stringResource(R.string.hero_shortcut_nfc)
            SwitchTarget.DEFAULT_APPS -> stringResource(R.string.hero_shortcut_defaults)
        }
    ) {
        HeroHeadline(defaultWalletApp?.label ?: stringResource(R.string.hero_title))
    }
}

@Composable
private fun ReadingText(progress: ParsingProgress?) {
    // Keeps the last position while this text fades out, after the sync has already finished.
    var lastProgress by remember { mutableStateOf(progress) }
    if (progress != null && progress != lastProgress) lastProgress = progress
    val shown = lastProgress
    HeroText(
        iconPackage = null,
        label = stringResource(R.string.hero_reading_label),
        supporting = if (shown != null && shown.total > 1) {
            stringResource(R.string.hero_reading_progress, shown.current, shown.total)
        } else {
            stringResource(R.string.hero_reading_on_device)
        }
    ) {
        HeroHeadline(stringResource(R.string.hero_reading_title))
    }
}

@Composable
private fun LoggedText(payments: List<TransactionRecord>) {
    val newest = payments.maxBy { it.transactionTimeMs }
    val merchant = newest.merchant.ifBlank { newest.walletLabel }
    HeroText(
        iconPackage = newest.sourcePackage,
        label = pluralStringResource(R.plurals.hero_payments_logged, payments.size, payments.size),
        supporting = if (payments.size == 1) {
            stringResource(R.string.hero_payment_detail, merchant, stringResource(newest.category.labelRes))
        } else {
            payments.map { it.merchant.ifBlank { it.walletLabel } }.distinct().joinToString()
        }
    ) {
        CountUpAmount(remember(payments) { payments.totalsByCurrency() })
    }
}

/** Amounts in different currencies can't be added up, so each currency keeps its own total. */
private fun List<TransactionRecord>.totalsByCurrency(): List<Pair<String, Long>> =
    groupBy { it.currency }.map { (currency, payments) -> currency to payments.sumOf { it.amountMinor } }

private fun List<Pair<String, Long>>.formatted(fraction: Float = 1f): String = joinToString(" + ") { (currency, amountMinor) ->
    formatMinorAmount(if (fraction >= 1f) amountMinor else (amountMinor * fraction.toDouble()).toLong(), currency)
}

@Composable
private fun HeroText(iconPackage: String?, label: String?, supporting: String, headline: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (iconPackage != null) {
            Box(modifier = Modifier.padding(bottom = 12.dp)) { AppIconOrFallback(packageName = iconPackage) }
        }
        if (label != null) {
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = LocalContentColor.current.copy(alpha = 0.8f))
        }
        headline()
        Text(
            text = supporting,
            style = MaterialTheme.typography.bodyMedium,
            color = LocalContentColor.current.copy(alpha = 0.8f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HeroHeadline(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

/** Counts up to the amount at the size the final amount needs, so the text never resizes midway. */
@Composable
private fun CountUpAmount(totals: List<Pair<String, Long>>) {
    val finalText = remember(totals) { totals.formatted() }
    val progress = remember(totals) { Animatable(0f) }
    var fontSize by remember(totals) { mutableStateOf(TextUnit.Unspecified) }
    val style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
    LaunchedEffect(totals) { progress.animateTo(1f, tween(AMOUNT_COUNT_UP_MS, TEXT_AFTER_WAVE_MS, FastOutSlowInEasing)) }

    // Screen readers get only the final amount, not every step of the count.
    Box(modifier = Modifier.clearAndSetSemantics { text = AnnotatedString(finalText) }) {
        Text(
            text = finalText,
            style = style,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = style.fontSize),
            onTextLayout = { fontSize = it.layoutInput.style.fontSize },
            modifier = Modifier.alpha(0f)
        )
        if (fontSize != TextUnit.Unspecified) {
            Text(text = totals.formatted(progress.value), style = style, fontSize = fontSize, maxLines = 1, softWrap = false)
        }
    }
}
