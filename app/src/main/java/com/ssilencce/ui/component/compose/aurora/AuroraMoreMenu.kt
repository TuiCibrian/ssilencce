package com.ssilencce.ui.component.compose.aurora

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.ssilencce.R
import com.ssilencce.ui.theme.AuroraDesign

/** Actions available from the Aurora More overflow menu. */
enum class AuroraMoreAction {
    Equalizer,
    SleepTimer,
    Scan,
    Settings,
    About,
    CloseApp,
}

private val MenuIconTint = Color(0xFFB3B8C2)
private val DangerColor = Color(0xFFFF8A80)
private val MenuEasing = CubicBezierEasing(.2f, .8f, .2f, 1f)

/**
 * Scrim and floating glass menu shown while the Aurora More item is expanded. The menu is
 * anchored bottom-end above the secondary navigation row and the primary ribbon.
 */
@Composable
fun AuroraMoreMenuOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    onAction: (AuroraMoreAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val closeLabel = stringResource(R.string.close_action)
    val enterOffset = with(LocalDensity.current) { 6.dp.roundToPx() }
    Box(modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = .52f))
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .semantics { contentDescription = closeLabel },
            )
        }
        AnimatedVisibility(
            visible = visible,
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .navigationBarsPadding(),
            enter =
                fadeIn(tween(180, delayMillis = 40)) +
                    slideInVertically(tween(220, delayMillis = 20, easing = MenuEasing)) { enterOffset } +
                    scaleIn(initialScale = .98f, animationSpec = tween(220, easing = MenuEasing)),
            exit =
                fadeOut(tween(140)) +
                    slideOutVertically(tween(160, easing = MenuEasing)) { enterOffset } +
                    scaleOut(targetScale = .98f, animationSpec = tween(160, easing = MenuEasing)),
        ) {
            AuroraMoreMenu(
                onAction = onAction,
                modifier = Modifier.padding(end = 10.dp, bottom = 148.dp),
            )
        }
    }
}

@Composable
private fun AuroraMoreMenu(
    onAction: (AuroraMoreAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(AuroraDesign.cornerRadius + 4.dp)
    Column(
        modifier
            .width(238.dp)
            .shadow(18.dp, shape)
            .clip(shape)
            .background(AuroraDesign.glassStrong)
            .border(1.dp, AuroraDesign.border, shape)
            .pointerInput(Unit) { detectTapGestures { } }
            .padding(6.dp),
    ) {
        AuroraMoreMenuItem(R.drawable.ic_equalizer_24dp, R.string.equalizer_label) {
            onAction(AuroraMoreAction.Equalizer)
        }
        AuroraMoreMenuItem(R.drawable.ic_timer_24dp, R.string.action_sleep_timer) {
            onAction(AuroraMoreAction.SleepTimer)
        }
        AuroraMoreMenuItem(R.drawable.ic_search_24dp, R.string.action_scan) {
            onAction(AuroraMoreAction.Scan)
        }
        AuroraMoreMenuItem(R.drawable.ic_settings_24dp, R.string.settings_title) {
            onAction(AuroraMoreAction.Settings)
        }
        AuroraMoreMenuItem(R.drawable.ic_info_24dp, R.string.help_and_info) {
            onAction(AuroraMoreAction.About)
        }
        AuroraMoreMenuItem(R.drawable.ic_power_settings_new_24dp, R.string.close_app, danger = true) {
            onAction(AuroraMoreAction.CloseApp)
        }
    }
}

@Composable
private fun AuroraMoreMenuItem(
    icon: Int,
    label: Int,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val color = if (danger) DangerColor else AuroraDesign.foreground
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(21.dp),
            tint = if (danger) DangerColor else MenuIconTint,
        )
        Text(
            text = stringResource(label),
            color = color,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = (-.01).em,
        )
    }
}
