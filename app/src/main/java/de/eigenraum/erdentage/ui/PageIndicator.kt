// SPDX-FileCopyrightText: 2026 Thomas Kahle
// SPDX-License-Identifier: Apache-2.0

package de.eigenraum.erdentage.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.eigenraum.erdentage.R
import androidx.compose.ui.res.stringResource

@Composable
fun PageIndicator(
    pageCount: Int,
    selectedPage: Int,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(
        R.string.page_indicator,
        selectedPage + 1,
        pageCount,
    )
    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(PageIndicatorMath.spacingDp(pageCount).dp),
    ) {
        repeat(pageCount) { page ->
            Box(
                modifier = Modifier
                    .size(PageIndicatorMath.DOT_DP.dp)
                    .background(
                        color = if (page == selectedPage) {
                            MaterialTheme.colorScheme.onBackground
                        } else {
                            MaterialTheme.colorScheme.onBackground.copy(alpha = 0.28f)
                        },
                        shape = CircleShape,
                    ),
            )
        }
    }
}

internal object PageIndicatorMath {
    const val DOT_DP = 8

    /**
     * Twenty people plus the two trailing pages are 22 dots. iOS tightens the
     * spacing above twelve pages to keep them on the narrowest phone; the same
     * rule keeps the row inside a 320 dp screen here.
     */
    fun spacingDp(pageCount: Int): Int = if (pageCount > 12) 5 else 8

    fun widthDp(pageCount: Int): Int =
        if (pageCount <= 0) 0 else pageCount * DOT_DP + (pageCount - 1) * spacingDp(pageCount)
}
