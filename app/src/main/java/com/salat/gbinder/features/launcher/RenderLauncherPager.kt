package com.salat.gbinder.features.launcher

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.salat.gbinder.R
import com.salat.gbinder.entity.LauncherTabs
import com.salat.gbinder.ui.theme.AppTheme

@Composable
internal fun rememberLauncherPagerState(defaultTab: Int) =
    rememberPagerState(initialPage = defaultTab) { LauncherTabs.entries.size }

@Composable
internal fun ColumnScope.RenderLauncherPager(
    state: PagerState,
    myAppsEmpty: Boolean,
    myApps: @Composable ColumnScope.() -> Unit,
    allApps: @Composable ColumnScope.() -> Unit
) {
    HorizontalPager(
        state = state,
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .animateContentSize(animationSpec = spring(stiffness = 1000f))
    ) { index ->
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when (LauncherTabs.entries[index]) {
                LauncherTabs.MyApss -> if (myAppsEmpty) {
                    Text(
                        modifier = Modifier.padding(horizontal = 100.dp),
                        text = stringResource(R.string.empty_grid_message),
                        style = AppTheme.typography.overlayLauncherToolbarTitle,
                        textAlign = TextAlign.Center,
                        color = AppTheme.colors.contentPrimary.copy(.6f)
                    )
                } else myApps()

                LauncherTabs.AllApps -> allApps()
            }
        }
    }
}
