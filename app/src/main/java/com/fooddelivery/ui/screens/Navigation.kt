package com.fooddelivery.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.fooddelivery.data.repository.TokenStore
import com.fooddelivery.MainActivity
import com.fooddelivery.ui.theme.FoodDeliveryTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val HOME = "home"
    const val MENU = "menu"
    const val SEARCH = "search"
    const val FOOD_DETAIL = "food_detail/{foodId}"
    const val CART = "cart"
    const val ORDER = "order"
    const val PROFILE = "profile"
    fun foodDetail(id: Long) = "food_detail/$id"
}

@HiltViewModel
class ThemeViewModel @Inject constructor(private val tokenStore: TokenStore) : ViewModel() {
    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode = _isDarkMode.asStateFlow()

    fun toggleTheme() { _isDarkMode.value = !_isDarkMode.value }

    fun logout(onComplete: () -> Unit) {
        viewModelScope.launch {
            tokenStore.clearToken()
            onComplete()
        }
    }
}

private data class MenuTab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    MenuTab(Routes.HOME, "Меню", Icons.Default.RestaurantMenu),
    MenuTab(Routes.SEARCH, "Поиск", Icons.Default.Search),
    MenuTab(Routes.CART, "Корзина", Icons.Default.ShoppingBag),
    MenuTab(Routes.PROFILE, "Профиль", Icons.Default.PersonOutline)
)

private fun NavHostController.openTab(route: String) {
    navigate(route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = route != Routes.HOME
    }
}

@Composable
fun FoodDeliveryApp(themeViewModel: ThemeViewModel = hiltViewModel()) {
    val isDarkMode by themeViewModel.isDarkMode.collectAsState()
    val view = LocalView.current
    SideEffect {
        (view.context as? MainActivity)?.window?.let {
            val controller = WindowCompat.getInsetsController(it, view)
            controller.isAppearanceLightStatusBars = !isDarkMode
            controller.isAppearanceLightNavigationBars = !isDarkMode
        }
    }
    FoodDeliveryTheme(darkTheme = isDarkMode) {
        val navController = rememberNavController()
        val entry by navController.currentBackStackEntryAsState()
        val route = entry?.destination?.route
        val showTabs = tabs.any { it.route == route }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                val current = entry
                if (showTabs && current != null) {
                    val menu = remember(current) { navController.getBackStackEntry(Routes.MENU) }
                    val cart: CartViewModel = hiltViewModel(menu)
                    val items by cart.items.collectAsState()
                    MenuNavigation(route, items.sumOf { it.quantity }, navController::openTab)
                }
            }
        ) { padding ->
            NavHost(navController, startDestination = Routes.LOGIN, modifier = Modifier.padding(padding).consumeWindowInsets(padding)) {
                composable(Routes.LOGIN) {
                    LoginScreen(
                        onLoginSuccess = {
                            navController.navigate(Routes.MENU) { popUpTo(Routes.LOGIN) { inclusive = true } }
                        },
                        onNavigateToRegister = { navController.navigate(Routes.REGISTER) }
                    )
                }
                composable(Routes.REGISTER) {
                    RegisterScreen(
                        onRegisterSuccess = {
                            navController.navigate(Routes.MENU) { popUpTo(Routes.LOGIN) { inclusive = true } }
                        },
                        onNavigateToLogin = { navController.popBackStack() }
                    )
                }
                navigation(startDestination = Routes.HOME, route = Routes.MENU) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            onFoodClick = { navController.navigate(Routes.foodDetail(it)) },
                            onSearch = { navController.openTab(Routes.SEARCH) }
                        )
                    }
                    composable(Routes.SEARCH) {
                        SearchScreen(onFoodClick = { navController.navigate(Routes.foodDetail(it)) })
                    }
                    composable(Routes.FOOD_DETAIL, arguments = listOf(navArgument("foodId") { type = NavType.LongType })) { backStack ->
                        val menu = remember(backStack) { navController.getBackStackEntry(Routes.MENU) }
                        FoodDetailScreen(
                            onBack = { navController.popBackStack() },
                            onAddToCart = {
                                navController.popBackStack()
                                navController.openTab(Routes.CART)
                            },
                            cartViewModel = hiltViewModel(menu)
                        )
                    }
                    composable(Routes.CART) { backStack ->
                        val menu = remember(backStack) { navController.getBackStackEntry(Routes.MENU) }
                        CartScreen(
                            onCheckout = { navController.navigate(Routes.ORDER) },
                            onBrowse = { navController.openTab(Routes.HOME) },
                            viewModel = hiltViewModel(menu)
                        )
                    }
                    composable(Routes.ORDER) { backStack ->
                        val menu = remember(backStack) { navController.getBackStackEntry(Routes.MENU) }
                        OrderScreen(
                            onBack = { navController.popBackStack() },
                            onFinish = { navController.popBackStack(Routes.HOME, inclusive = false) },
                            viewModel = hiltViewModel(menu)
                        )
                    }
                    composable(Routes.PROFILE) {
                        ProfileScreen(
                            onLogout = {
                                themeViewModel.logout {
                                    navController.navigate(Routes.LOGIN) { popUpTo(Routes.MENU) { inclusive = true } }
                                }
                            },
                            isDarkMode = isDarkMode, onToggleTheme = themeViewModel::toggleTheme
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuNavigation(route: String?, cartCount: Int, onSelect: (String) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 4.dp),
        color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(23.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            windowInsets = WindowInsets(0, 0, 0, 0),
            modifier = Modifier.height(66.dp)
        ) {
            tabs.forEach { tab ->
                NavigationBarItem(
                    selected = route == tab.route, onClick = { onSelect(tab.route) },
                    icon = {
                        if (tab.route == Routes.CART && cartCount > 0) {
                            BadgedBox(badge = { Badge { Text(if (cartCount > 99) "99+" else cartCount.toString()) } }) {
                                Icon(tab.icon, contentDescription = null, Modifier.size(22.dp))
                            }
                        } else {
                            Icon(tab.icon, contentDescription = null, Modifier.size(22.dp))
                        }
                    },
                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}
