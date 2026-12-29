package com.colgateTotal77.tracker

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.colgateTotal77.tracker.core.ui.SmallGrayText
import com.colgateTotal77.tracker.core.ui.outerShadow
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions
import com.colgateTotal77.tracker.screens.analytics.Analytics
import com.colgateTotal77.tracker.screens.operations.Operations
import com.colgateTotal77.tracker.screens.overview.Overview
import com.colgateTotal77.tracker.screens.products.ProductsScreen
import kotlinx.coroutines.launch

@Composable
fun NavBar() {
    var selectedProductsTab by rememberSaveable { mutableIntStateOf(0) }

    val dimensions = LocalDimensions.current

    val items = listOf(
        R.string.tab_overview,
        R.string.tab_operations,
        R.string.tab_products,
        R.string.tab_analytics,
    )
    val icons = listOf(
        Icons.Default.Home,
        Icons.Default.CreditCard,
        Icons.Default.ShoppingCart,
        Icons.Default.Analytics,
    )

    val pagerState = rememberPagerState(pageCount = { items.size })
    val coroutineScope = rememberCoroutineScope()

    val changeTab: (Int) -> Unit = { index ->
        coroutineScope.launch {
            if (index == 2) selectedProductsTab = 0
            pagerState.animateScrollToPage(index)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold { paddingValues ->
            val contentModifier = Modifier
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)

            HorizontalPager(state = pagerState) { pageIndex ->
                when (pageIndex) {
                    0 -> Overview(
                        changeTab = { index -> changeTab(index) },
                        modifier = contentModifier
                    )

                    1 -> Operations(
                        changeTab = { index -> changeTab(index) },
                        modifier = contentModifier
                    )

                    2 -> ProductsScreen(
                        selectedTab = selectedProductsTab,
                        setSelectedTab = { index -> selectedProductsTab = index },
                        changeTab = { index -> changeTab(index) },
                        modifier = contentModifier
                    )

                    3 -> Analytics(
                        changeTab = { index -> changeTab(index) },
                        modifier = contentModifier
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    horizontal = dimensions.screenHorizontalPadding,
                    vertical = dimensions.spacingSmall
                )
                .outerShadow(RoundedCornerShape(dimensions.cornerRadius))
                .background(
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
                    RoundedCornerShape(dimensions.cornerRadius)
                ),
        ) {
            items.forEachIndexed { index, item ->
                NavBarItem(
                    selected = pagerState.currentPage == index,
                    onClick = { changeTab(index) },
                    icon = { Icon(icons[index], contentDescription = stringResource(item)) },
                    label = {
                        SmallGrayText(stringResource(item), color = LocalContentColor.current)
                    },
                )
            }
        }
    }
}

@Composable
private fun RowScope.NavBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: @Composable () -> Unit,
) {
    val iconColor by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    )
    val textColor by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    )

    Column(
        modifier = Modifier
            .weight(1f)
            .defaultMinSize(minHeight = LocalDimensions.current.navigationBarHeight)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab,
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            CompositionLocalProvider(LocalContentColor provides iconColor) {
                icon()
            }
        }

        CompositionLocalProvider(LocalContentColor provides textColor) {
            label()
        }
    }
}
