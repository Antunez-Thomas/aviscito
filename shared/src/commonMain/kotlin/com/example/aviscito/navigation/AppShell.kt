package com.example.aviscito.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aviscito.theme.focusOutline
import compose.icons.FeatherIcons
import compose.icons.feathericons.Activity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell(modifier: Modifier = Modifier) {
    val navViewModel = viewModel { NavViewModel() }
    val stack = navViewModel.bottomBarBackStack
    val current = stack.backStack.lastOrNull()
    val select: (TopLevelRoute) -> Unit = { route ->
        if (route == HomeScreen && stack.topLevelKey == HomeScreen && current == PillListScreen) {
            stack.removeLast()
        } else {
            stack.addTopLevel(route)
        }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= 760.dp
        Scaffold(
            bottomBar = {
                if (!wide) {
                    CompositionLocalProvider(LocalRippleConfiguration provides null) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                            TOP_LEVEL_ROUTES.forEach { route ->
                                val selected = route == current
                                val interactionSource = remember { MutableInteractionSource() }
                                val focused by interactionSource.collectIsFocusedAsState()
                                val pressed by interactionSource.collectIsPressedAsState()
                                val colors = MaterialTheme.colorScheme
                                val tabColor = when {
                                    focused -> lerp(colors.surfaceContainerHighest, colors.onSurface, 0.14f)
                                    selected || pressed -> colors.surfaceContainerHighest
                                    else -> Color.Transparent
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { select(route) },
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                        .background(tabColor, shape = MaterialTheme.shapes.medium),
                                    interactionSource = interactionSource,
                                    icon = { Icon(route.icon, contentDescription = null, Modifier.size(20.dp)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = Color.Transparent,
                                        selectedIconColor = colors.onSurfaceVariant,
                                        unselectedIconColor = colors.onSurfaceVariant,
                                        selectedTextColor = colors.onSurfaceVariant,
                                        unselectedTextColor = colors.onSurfaceVariant,
                                    ),
                                    label = { Text(route.label) },
                                )
                            }
                        }
                    }
                }
            },
        ) { padding ->
            Row(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
                if (wide) {
                    Surface(
                        modifier = Modifier.width(192.dp).fillMaxHeight(),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                            BrandMark(Modifier.padding(start = 8.dp, top = 12.dp, bottom = 20.dp))
                            Column(
                                Modifier.selectableGroup(),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                TOP_LEVEL_ROUTES.forEach { route ->
                                    NavigationDrawerItem(
                                        label = { Text(route.label) },
                                        selected = route == current,
                                        onClick = { select(route) },
                                        icon = { Icon(route.icon, contentDescription = null, Modifier.size(18.dp)) },
                                        modifier = Modifier.focusOutline(),
                                        shape = MaterialTheme.shapes.small,
                                        colors = NavigationDrawerItemDefaults.colors(
                                            selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                    VerticalDivider()
                }
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    if (!wide) {
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                            BrandMark(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp))
                        }
                    }
                    NavigationRoot(Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun BrandMark(modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primary) {
            Icon(FeatherIcons.Activity, null, Modifier.padding(7.dp).size(18.dp))
        }
        Text("Aviscito", style = MaterialTheme.typography.titleLarge)
    }
}
