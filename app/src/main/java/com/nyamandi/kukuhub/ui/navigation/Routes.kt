package com.nyamandi.kukuhub.ui.navigation

sealed class Screen(val route: String, val title: String) {
    data object Splash : Screen("splash", "Splash")
    data object Onboarding : Screen("onboarding", "Onboarding")
    data object Login : Screen("login", "Login")
    data object Register : Screen("register", "Register")
    data object Home : Screen("home", "Home")
    data object Knowledge : Screen("knowledge", "Knowledge")
    data object Community : Screen("community", "Community")
    data object Nearby : Screen("nearby", "Nearby")
    data object Profile : Screen("profile", "Profile")

    data object ArticleDetail : Screen("article/{articleId}", "Article") {
        fun createRoute(articleId: String) = "article/$articleId"
    }

    data object SaleDetail : Screen("sale/{itemId}", "Sale Item") {
        fun createRoute(itemId: String) = "sale/$itemId"
    }
}
