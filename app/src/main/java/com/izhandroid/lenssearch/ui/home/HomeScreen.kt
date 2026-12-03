package com.izhandroid.lenssearch.ui.home

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.izhandroid.lenssearch.R
import com.izhandroid.lenssearch.settings.CaptureMode
import com.izhandroid.lenssearch.ui.MorphingShapeView
import com.izhandroid.lenssearch.ui.components.GroupPosition
import com.izhandroid.lenssearch.ui.components.Illustration
import com.izhandroid.lenssearch.ui.components.Overline
import com.izhandroid.lenssearch.ui.components.SectionCard
import com.izhandroid.lenssearch.ui.components.SettingsRow

/** Everything the home screen shows; refreshed whenever the screen resumes. */
data class HomeState(
    val assistant: Boolean,
    /** True when "Use screenshot" is on or a capture has worked; null when it can't be told. */
    val screenAccess: Boolean?,
    val lensInstalled: Boolean,
    val mode: CaptureMode,
) {
    val setupDone get() = assistant && screenAccess == true
}

class HomeActions(
    val openSettings: () -> Unit,
    val openGuide: () -> Unit,
    val tryIt: () -> Unit,
    val setMode: (CaptureMode) -> Unit,
)

/**
 * Setup first (a two-step checklist that collapses into a "Ready" card once both steps are
 * done), then preferences: capture style as a choice between two tiles, plus the settings
 * links. Nothing here is a step once setup is finished.
 */
@Composable
fun HomeScreen(state: HomeState, actions: HomeActions, snackbars: SnackbarHostState) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(snackbars) },
    ) { insets ->
        // Clip scrolling content below the status bar; let it run under the navigation bar.
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = insets.calculateTopPadding()),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 24.dp,
                bottom = insets.calculateBottomPadding() + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "hero") { Hero(active = state.assistant) }
            if (!state.lensInstalled) {
                item(key = "lens") { LensMissingCard() }
            }
            item(key = "setup") {
                Box(Modifier.animateItem()) {
                    if (state.setupDone) ReadyCard(onTry = actions.tryIt) else SetupCard(state, actions)
                }
            }
            item(key = "prefs") {
                Overline(
                    stringResource(R.string.prefs_label),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(start = 8.dp, top = 20.dp, bottom = 4.dp)
                        .semantics { heading() },
                )
            }
            item(key = "mode") { CaptureStyleCard(state.mode, actions.setMode) }
            item(key = "links") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsRow(
                        icon = R.drawable.ic_lens_glyph,
                        title = stringResource(R.string.row_assistant_title),
                        body = stringResource(R.string.row_assistant_body),
                        trailing = R.drawable.ic_open_external,
                        position = GroupPosition.First,
                        onClick = actions.openSettings,
                    )
                    SettingsRow(
                        icon = R.drawable.ic_info,
                        title = stringResource(R.string.row_help_title),
                        body = stringResource(R.string.row_help_body),
                        trailing = R.drawable.ic_chevron_right,
                        position = GroupPosition.Last,
                        onClick = actions.openGuide,
                    )
                }
            }
        }
    }
}

@Composable
private fun Hero(active: Boolean) {
    Column(Modifier.padding(horizontal = 8.dp).padding(bottom = 12.dp)) {
        AndroidView(
            factory = { MorphingShapeView(it) },
            update = { it.setActive(active) },
            modifier = Modifier.size(104.dp),
        )
        Spacer(Modifier.height(20.dp))
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp),
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))

    }
}

@Composable
private fun LensMissingCard() {
    SectionCard(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(painterResource(R.drawable.ic_info), contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(16.dp))
            Column {
                Text(stringResource(R.string.lens_missing_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.lens_missing_body), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SetupCard(state: HomeState, actions: HomeActions) {
    val screenDone = state.screenAccess == true
    val done = listOf(state.assistant, screenDone).count { it }
    val progress by animateFloatAsState(done / 2f, MaterialTheme.motionScheme.slowSpatialSpec(), label = "setup")

    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.setup_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Text(
                stringResource(R.string.setup_progress, done, 2),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(12.dp))
        LinearWavyProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))

        Step(number = 1, title = R.string.step_assistant_title, done = state.assistant, current = !state.assistant) {
            StepBody(R.string.step_assistant_body)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PrimaryAction(R.string.action_open_settings, R.drawable.ic_open_external, actions.openSettings)
                TextButton(onClick = actions.openGuide) { Text(stringResource(R.string.action_cant_find)) }
            }
        }
        Spacer(Modifier.height(20.dp))
        Step(number = 2, title = R.string.step_screen_title, done = screenDone, current = state.assistant && !screenDone) {
            StepBody(R.string.step_screen_body)
            Illustration(R.drawable.illo_toggles, height = 108.dp, modifier = Modifier.padding(bottom = 16.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PrimaryAction(R.string.action_open_settings, R.drawable.ic_open_external, actions.openSettings)
                FilledTonalButton(onClick = actions.tryIt, shapes = ButtonDefaults.shapes()) {
                    Icon(painterResource(R.drawable.ic_lens_glyph), null, Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.action_try))
                }
            }
        }
    }
}

/** One checklist step: numbered badge (a check once done); details only for the current step. */
@Composable
private fun Step(
    number: Int,
    @StringRes title: Int,
    done: Boolean,
    current: Boolean,
    details: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val badge by animateColorAsState(
        when {
            done -> colors.primary
            current -> colors.primaryContainer
            else -> colors.surfaceContainerHighest
        },
        label = "badge",
    )
    val badgeContent = when {
        done -> colors.onPrimary
        current -> colors.onPrimaryContainer
        else -> colors.onSurfaceVariant
    }
    val doneLabel = stringResource(R.string.step_done)
    Row {
        Surface(shape = CircleShape, color = badge, contentColor = badgeContent, modifier = Modifier.size(32.dp)) {
            Box(contentAlignment = Alignment.Center) {
                if (done) {
                    Icon(painterResource(R.drawable.ic_check), contentDescription = doneLabel, modifier = Modifier.size(18.dp))
                } else {
                    Text("$number", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(title),
                style = MaterialTheme.typography.titleMedium,
                color = if (current) colors.onSurface else colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
            AnimatedVisibility(
                visible = current,
                enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeIn(),
                exit = shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeOut(),
            ) {
                Column(Modifier.padding(top = 6.dp), content = details)
            }
        }
    }
}

@Composable
private fun StepBody(@StringRes text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 12.dp),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PrimaryAction(@StringRes label: Int, @DrawableRes icon: Int, onClick: () -> Unit) {
    Button(onClick = onClick, shapes = ButtonDefaults.shapes()) {
        Icon(painterResource(icon), null, Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(stringResource(label))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReadyCard(onTry: () -> Unit) {
    SectionCard(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Illustration(R.drawable.illo_gesture, height = 128.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.ready_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.ready_body), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onTry, shapes = ButtonDefaults.shapes()) {
            Icon(painterResource(R.drawable.ic_lens_glyph), null, Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.action_try))
        }
    }
}

@Composable
private fun CaptureStyleCard(mode: CaptureMode, onChange: (CaptureMode) -> Unit) {
    val view = LocalView.current
    SectionCard {
        Text(
            stringResource(R.string.mode_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier
                .height(IntrinsicSize.Max)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            for (option in CaptureMode.entries) {
                ModeTile(
                    option = option,
                    selected = option == mode,
                    onSelect = {
                        if (option != mode) {
                            view.performHapticFeedback(
                                if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.CLOCK_TICK,
                            )
                            onChange(option)
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun ModeTile(option: CaptureMode, selected: Boolean, onSelect: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        if (selected) colors.primaryContainer else colors.surfaceContainerLowest,
        MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "tile",
    )
    val (art, icon, title) = when (option) {
        CaptureMode.INSTANT -> Tile(R.drawable.illo_mode_instant, R.drawable.ic_bolt, R.string.mode_instant)
        CaptureMode.CIRCLE -> Tile(R.drawable.illo_mode_circle, R.drawable.ic_lens_glyph, R.string.mode_circle)
    }
    Surface(
        modifier = modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
        shape = RoundedCornerShape(20.dp),
        color = container,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
        border = if (selected) BorderStroke(2.dp, colors.primary) else BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(Modifier.padding(12.dp)) {
            Box {
                Image(
                    painterResource(art),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(320f / 184f),
                )
                androidx.compose.animation.AnimatedVisibility(
                    visible = selected,
                    enter = scaleIn(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeIn(),
                    exit = scaleOut() + fadeOut(),
                    modifier = Modifier.align(Alignment.TopStart),
                ) {
                    Surface(shape = CircleShape, color = colors.primary, contentColor = colors.onPrimary, modifier = Modifier.size(24.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(painterResource(R.drawable.ic_check), null, Modifier.size(16.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(icon), null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

private data class Tile(
    @param:DrawableRes val art: Int,
    @param:DrawableRes val icon: Int,
    @param:StringRes val title: Int,
)
