package com.salat.gbinder.features.carFunctions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.salat.gbinder.R
import com.salat.gbinder.datastore.DataStoreRepository
import com.salat.gbinder.datastore.LauncherPrefs
import com.salat.gbinder.entity.CarFunctionPalette
import com.salat.gbinder.ui.RenderSwitcher
import com.salat.gbinder.ui.theme.AppTheme
import kotlinx.coroutines.launch

private val PALETTE = CarFunctionPalette.BLUE
private const val ACCENT = true
private const val YELLOW_LEVELS = false
private const val LABELS = true

@Composable
fun ColumnScope.FnPanelSettings(
    dataStore: DataStoreRepository,
    switcherModifier: Modifier = Modifier.padding(horizontal = 20.dp),
    contentHorizontalPadding: Dp = 42.dp,
    titleStyle: TextStyle = AppTheme.typography.screenTitle,
    subtitleStyle: TextStyle = AppTheme.typography.dialogSubtitle,
    subtitleColor: Color = AppTheme.colors.contentPrimary.copy(.4f),
    itemSpacing: Dp = 12.dp,
) {
    val scope = rememberCoroutineScope()
    val paletteOrdinal by dataStore
        .getValueFlow(LauncherPrefs.LAUNCHER_CAR_FUNCTION_PALETTE, PALETTE.ordinal)
        .collectAsState(initial = PALETTE.ordinal)
    val palette = CarFunctionPalette.fromOrdinal(paletteOrdinal)
    val accent by dataStore
        .getValueFlow(LauncherPrefs.LAUNCHER_CAR_FUNCTION_ACCENT, ACCENT)
        .collectAsState(initial = ACCENT)
    val yellowLevels by dataStore
        .getValueFlow(LauncherPrefs.CAR_FUNCTION_YELLOW_LEVELS, YELLOW_LEVELS)
        .collectAsState(initial = YELLOW_LEVELS)
    val labels by dataStore
        .getValueFlow(LauncherPrefs.CAR_FUNCTION_LABELS, LABELS)
        .collectAsState(initial = LABELS)

    Text(
        modifier = Modifier.padding(horizontal = contentHorizontalPadding),
        text = stringResource(R.string.car_function_palette),
        style = titleStyle,
        color = AppTheme.colors.contentPrimary
    )

    Spacer(Modifier.height(16.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = contentHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CarFunctionPalette.entries.forEach { option ->
            RenderCarFunctionPaletteOption(
                modifier = Modifier.weight(1f),
                palette = option,
                selected = option == palette,
                subtitleStyle = subtitleStyle,
                onSelect = {
                    scope.launch {
                        dataStore.saveValue(
                            LauncherPrefs.LAUNCHER_CAR_FUNCTION_PALETTE,
                            option.ordinal
                        )
                    }
                }
            )
        }
    }

    Spacer(Modifier.height(itemSpacing))

    RenderSwitcher(
        modifier = switcherModifier,
        title = stringResource(R.string.car_function_accent_mode),
        subtitle = stringResource(R.string.car_function_accent_mode_desc),
        value = accent,
        enable = true,
        isNegative = false,
        groupDivider = false,
        subtitleColor = subtitleColor,
        titleStyle = titleStyle,
        subtitleStyle = subtitleStyle,
        onChange = {
            scope.launch {
                dataStore.saveValue(LauncherPrefs.LAUNCHER_CAR_FUNCTION_ACCENT, it)
            }
        }
    )

    Spacer(Modifier.height(itemSpacing))

    RenderSwitcher(
        modifier = switcherModifier,
        title = stringResource(R.string.car_function_yellow_levels),
        subtitle = null,
        value = yellowLevels,
        enable = true,
        isNegative = false,
        groupDivider = false,
        subtitleColor = subtitleColor,
        titleStyle = titleStyle,
        subtitleStyle = subtitleStyle,
        onChange = {
            scope.launch {
                dataStore.saveValue(LauncherPrefs.CAR_FUNCTION_YELLOW_LEVELS, it)
            }
        }
    )

    Spacer(Modifier.height(itemSpacing))

    RenderSwitcher(
        modifier = switcherModifier,
        title = stringResource(R.string.car_function_labels),
        subtitle = null,
        value = labels,
        enable = true,
        isNegative = false,
        groupDivider = false,
        subtitleColor = subtitleColor,
        titleStyle = titleStyle,
        subtitleStyle = subtitleStyle,
        onChange = {
            scope.launch {
                dataStore.saveValue(LauncherPrefs.CAR_FUNCTION_LABELS, it)
            }
        }
    )
}

@Composable
private fun RenderCarFunctionPaletteOption(
    modifier: Modifier,
    palette: CarFunctionPalette,
    selected: Boolean,
    subtitleStyle: TextStyle,
    onSelect: () -> Unit
) {
    val colors = palette.colors(AppTheme.colors.isDark)
    val background = if (selected) colors.tile else colors.softTile
    val content = if (selected) Color.White else colors.softContent
    Row(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .clickable(onClick = onSelect)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(28.dp)
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_fn_climate),
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(palette.titleRes),
            style = subtitleStyle,
            color = content,
            maxLines = 1
        )
    }
}
