package com.example.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.HisaabIcons
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

@Composable
fun HomeTopBar(
    gregorianDate: String,
    hijriDate: String,
    privacyMode: Boolean,
    onTogglePrivacy: () -> Unit,
    onOpenPrayer: () -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenCustomize: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = Space.s, bottom = Space.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Welcome back",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (hijriDate.isNotBlank()) "$gregorianDate · $hijriDate" else gregorianDate,
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier
                    .size(Sizes.minTouch)
                    .testTag("home_search_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search ledger",
                    tint = colors.ink,
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = onOpenCustomize,
                modifier = Modifier
                    .size(Sizes.minTouch)
                    .testTag("home_customize_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "Customize Home",
                    tint = colors.inkSecondary,
                    modifier = Modifier.size(21.dp)
                )
            }

            IconButton(
                onClick = onTogglePrivacy,
                modifier = Modifier
                    .size(Sizes.minTouch)
                    .testTag("home_privacy_button")
            ) {
                Icon(
                    imageVector = if (privacyMode) HisaabIcons.EyeHidden else HisaabIcons.Eye,
                    contentDescription = stringResource(R.string.home_privacy_toggle),
                    tint = colors.inkSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
