package com.group.cashbackcompass.ui.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Cards : Screen("cards")
    data object CardForm : Screen("card_form?cardId={cardId}") {
        fun createRoute(cardId: Long? = null): String {
            return if (cardId == null) "card_form?cardId=-1" else "card_form?cardId=$cardId"
        }
    }

    data object StoreDetail : Screen("store_detail/{storeId}") {
        fun createRoute(storeId: String): String = "store_detail/$storeId"
    }
}
