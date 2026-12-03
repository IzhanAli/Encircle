package com.izhandroid.lenssearch.ui.help

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.izhandroid.lenssearch.R
import com.izhandroid.lenssearch.assist.PhoneBrand
import com.izhandroid.lenssearch.ui.components.GroupPosition
import com.izhandroid.lenssearch.ui.components.Illustration
import com.izhandroid.lenssearch.ui.components.Overline
import com.izhandroid.lenssearch.ui.components.SectionCard
import com.izhandroid.lenssearch.ui.components.shape

class HelpContent(
    /** This phone, when its brand is known. */
    val phone: PhoneBrand.Match?,
    val roleCommands: List<String>,
    val screenCommands: List<String>,
)

/**
 * Setup guide for phones whose skin hides the digital-assistant setting: this phone's path
 * first, a Settings-search tip that works anywhere, what to turn on next and how to open it,
 * other brands, and (collapsed) the ADB commands that make the same choice Settings would.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(content: HelpContent, onBack: () -> Unit, openSettings: () -> Unit, copy: (String) -> Unit) {
    val scroll = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.help_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.help_back))
                    }
                },
                scrollBehavior = scroll,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { insets ->
        val others = PhoneBrand.entries.filter { it != content.phone?.family }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = insets.calculateTopPadding() + 8.dp,
                bottom = insets.calculateBottomPadding() + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 12.dp)) {
                    Text(
                        stringResource(R.string.help_heading),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.help_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            content.phone?.let { phone ->
                item { BrandCard(phone, openSettings) }
            }
            item {
                GuideCard(
                    overline = stringResource(R.string.help_search_overline),
                    title = R.string.help_search_title,
                    body = stringResource(R.string.help_search_body),
                ) {
                    Spacer(Modifier.height(16.dp))
                    OpenSettingsButton(tonal = true, onClick = openSettings)
                }
            }
            item {
                GuideCard(
                    overline = stringResource(R.string.help_screenshot_overline),
                    title = R.string.step_screen_title,
                    body = stringResource(R.string.help_screenshot_body),
                    art = R.drawable.illo_toggles,
                )
            }
            item {
                GuideCard(
                    overline = stringResource(R.string.help_invoke_overline),
                    title = R.string.help_invoke_title,
                    body = stringResource(R.string.ready_body),
                    art = R.drawable.illo_gesture,
                )
            }
            item {
                Overline(
                    stringResource(R.string.help_others_overline),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(start = 8.dp, top = 12.dp)
                        .semantics { heading() },
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    others.forEachIndexed { index, brand ->
                        val position = when {
                            others.size == 1 -> GroupPosition.Single
                            index == 0 -> GroupPosition.First
                            index == others.lastIndex -> GroupPosition.Last
                            else -> GroupPosition.Middle
                        }
                        BrandRow(brand, position)
                    }
                }
            }
            item { AdbCard(content, copy) }
            item {
                Text(
                    stringResource(R.string.help_footnote),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun BrandCard(phone: PhoneBrand.Match, openSettings: () -> Unit) {
    SectionCard(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Overline(stringResource(R.string.help_brand_overline, phone.name), color = MaterialTheme.colorScheme.onPrimaryContainer)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.help_brand_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        Text(stringResource(phone.family.path), style = MaterialTheme.typography.bodyLarge)
        phone.family.keyTip?.let {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(it), style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(16.dp))
        OpenSettingsButton(tonal = false, onClick = openSettings)
    }
}

@Composable
private fun GuideCard(
    overline: String,
    @StringRes title: Int,
    body: String,
    @DrawableRes art: Int? = null,
    extra: @Composable () -> Unit = {},
) {
    SectionCard {
        Overline(overline)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(6.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (art != null) {
            Spacer(Modifier.height(16.dp))
            Illustration(art, height = 120.dp)
        }
        extra()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OpenSettingsButton(tonal: Boolean, onClick: () -> Unit) {
    val content: @Composable () -> Unit = {
        Icon(painterResource(R.drawable.ic_open_external), null, Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(stringResource(R.string.action_open_settings))
    }
    if (tonal) {
        FilledTonalButton(onClick = onClick, shapes = ButtonDefaults.shapes()) { content() }
    } else {
        Button(onClick = onClick, shapes = ButtonDefaults.shapes()) { content() }
    }
}

@Composable
private fun BrandRow(brand: PhoneBrand, position: GroupPosition) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = position.shape(),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
            Text(stringResource(brand.label), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(2.dp))
            Text(
                stringResource(brand.path),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AdbCard(content: HelpContent, copy: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) 180f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "chevron")
    val expanded = stringResource(R.string.help_adb_expanded)
    val collapsed = stringResource(R.string.help_adb_collapsed)
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { open = !open }
                    .semantics { stateDescription = if (open) expanded else collapsed }
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Overline(stringResource(R.string.help_adb_overline))
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.help_adb_title), style = MaterialTheme.typography.titleLarge)
                }
                Icon(painterResource(R.drawable.ic_expand_more), null, Modifier.rotate(turn))
            }
            AnimatedVisibility(
                visible = open,
                enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeIn(),
                exit = shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeOut(),
            ) {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
                    AdbText(R.string.help_adb_body)
                    content.roleCommands.forEach { CommandRow(it, copy) }
                    Spacer(Modifier.height(12.dp))
                    AdbText(R.string.help_adb_screenshot)
                    content.screenCommands.forEach { CommandRow(it, copy) }
                    Spacer(Modifier.height(12.dp))
                    AdbText(R.string.help_adb_undo)
                }
            }
        }
    }
}

@Composable
private fun AdbText(@StringRes text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun CommandRow(command: String, copy: (String) -> Unit) {
    Row(
        Modifier
            .padding(bottom = 8.dp)
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(16.dp))
            .padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            command,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.weight(1f).padding(vertical = 6.dp),
        )
        IconButton(onClick = { copy(command) }) {
            Icon(painterResource(R.drawable.ic_copy), stringResource(R.string.help_adb_copy), Modifier.size(20.dp))
        }
    }
}
