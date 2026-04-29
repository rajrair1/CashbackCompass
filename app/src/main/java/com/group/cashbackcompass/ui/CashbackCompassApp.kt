package com.group.cashbackcompass.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.group.cashbackcompass.data.CashbackCompassDatabase
import com.group.cashbackcompass.location.LocationService
import com.group.cashbackcompass.repository.CardRepository
import com.group.cashbackcompass.repository.StoreRepository
import com.group.cashbackcompass.ui.navigation.Screen
import com.group.cashbackcompass.ui.screens.CardFormScreen
import com.group.cashbackcompass.ui.screens.CardsScreen
import com.group.cashbackcompass.ui.screens.HomeScreen
import com.group.cashbackcompass.ui.screens.StoreDetailScreen
import com.group.cashbackcompass.ui.viewmodel.CardFormViewModel
import com.group.cashbackcompass.ui.viewmodel.CardFormViewModelFactory
import com.group.cashbackcompass.ui.viewmodel.CardsViewModel
import com.group.cashbackcompass.ui.viewmodel.CardsViewModelFactory
import com.group.cashbackcompass.ui.viewmodel.HomeViewModel
import com.group.cashbackcompass.ui.viewmodel.HomeViewModelFactory
import com.group.cashbackcompass.ui.viewmodel.StoreDetailViewModel
import com.group.cashbackcompass.ui.viewmodel.StoreDetailViewModelFactory

@Composable
fun CashbackCompassApp(
    database: CashbackCompassDatabase,
    locationService: LocationService
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val cardRepository = CardRepository(database.cardDao())
    val storeRepository = remember { StoreRepository(context.applicationContext) }

    Scaffold(
        bottomBar = { BottomNavigationBar(navController = navController) }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                val viewModel: HomeViewModel = viewModel(
                    factory = HomeViewModelFactory(cardRepository, storeRepository, locationService)
                )
                HomeScreen(
                    viewModel = viewModel,
                    onStoreClick = { storeId ->
                        navController.navigate(Screen.StoreDetail.createRoute(storeId))
                    }
                )
            }

            composable(Screen.Cards.route) {
                val viewModel: CardsViewModel = viewModel(
                    factory = CardsViewModelFactory(cardRepository)
                )
                CardsScreen(
                    viewModel = viewModel,
                    onAddCard = { navController.navigate(Screen.CardForm.createRoute()) },
                    onEditCard = { cardId ->
                        navController.navigate(Screen.CardForm.createRoute(cardId))
                    }
                )
            }

            composable(Screen.CardForm.route) { backStackEntry ->
                val cardId = backStackEntry.arguments?.getString("cardId")?.toLongOrNull() ?: -1L
                val viewModel: CardFormViewModel = viewModel(
                    factory = CardFormViewModelFactory(cardRepository, cardId)
                )
                CardFormScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.StoreDetail.route) { backStackEntry ->
                val storeId = backStackEntry.arguments?.getString("storeId").orEmpty()
                val viewModel: StoreDetailViewModel = viewModel(
                    factory = StoreDetailViewModelFactory(
                        cardRepository = cardRepository,
                        storeRepository = storeRepository,
                        locationService = locationService,
                        storeId = storeId
                    )
                )
                StoreDetailScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun BottomNavigationBar(navController: NavHostController) {
    val items = listOf(Screen.Home, Screen.Cards)
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationBar {
        items.forEach { screen ->
            val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
            NavigationBarItem(
                selected = selected,
                onClick = {
                    navController.navigate(screen.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = {
                    when (screen) {
                        Screen.Home -> Icon(Icons.Default.Home, contentDescription = "Home")
                        Screen.Cards -> Icon(Icons.Default.CreditCard, contentDescription = "Cards")
                        else -> Unit
                    }
                },
                label = {
                    Text(
                        text = when (screen) {
                            Screen.Home -> "Nearby"
                            Screen.Cards -> "My Cards"
                            else -> ""
                        }
                    )
                }
            )
        }
    }
}
