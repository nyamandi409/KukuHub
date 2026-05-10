package com.nyamandi.kukuhub.ui.navigation

import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.nyamandi.kukuhub.ui.*
import com.nyamandi.kukuhub.viewmodel.AuthViewModel
import com.nyamandi.kukuhub.viewmodel.KnowledgeViewModel
import com.nyamandi.kukuhub.viewmodel.ProfileViewModel

@Composable
fun KukuHubNavGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    startDestination: String = Screen.Splash.route
) {
    val knowledgeViewModel: KnowledgeViewModel = viewModel()
    val authViewModel: AuthViewModel = viewModel()
    val isLoggedIn by authViewModel.isLoggedIn.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(isLoggedIn = isLoggedIn, onTimeout = { route ->

                val dest = if (isLoggedIn) Screen.Home.route else Screen.Onboarding.route
                navController.navigate(dest) {
                    popUpTo(Screen.Splash.route) { inclusive = true }
                }
            })
        }

        composable(Screen.Onboarding.route) {
            OnboardingScreen(onFinish = {
                navController.navigate(Screen.Login.route) {
                    popUpTo(Screen.Onboarding.route) { inclusive = true }
                }
            })
        }

        composable(Screen.Login.route) {
            LoginScreen(
                viewModel = authViewModel,
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                viewModel = authViewModel,
                onRegisterSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToLogin = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToDiagnose = { navController.navigate(Screen.Knowledge.route) },
                onNavigateToLog = { navController.navigate(Screen.Profile.route) },
                onNavigateToFindVet = { navController.navigate(Screen.Nearby.route) }
            )
        }

        composable(Screen.Knowledge.route) {
            KnowledgeScreen(
                viewModel = knowledgeViewModel,
                onArticleClick = { articleId ->
                    navController.navigate(Screen.ArticleDetail.createRoute(articleId))
                }
            )
        }

        composable(Screen.Community.route) {
            CommunityScreen(
                onUserClick = { userId ->
                    // For now navigate to profile, maybe later a specific user profile
                    navController.navigate(Screen.Profile.route) 
                }
            )
        }

        composable(Screen.Nearby.route) {
            NearbyScreen()
        }

        composable(Screen.Profile.route) {
            val profileViewModel: ProfileViewModel = viewModel()
            ProfileScreen(
                viewModel = profileViewModel,
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onDeleteAccount = {
                    authViewModel.deleteAccount {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
                onNavigateToNearby = {
                    navController.navigate(Screen.Nearby.route)
                },
                onNavigateToSaleDetail = { itemId ->
                    navController.navigate(Screen.SaleDetail.createRoute(itemId))
                }
            )
        }

        composable(
            route = Screen.ArticleDetail.route,
            arguments = listOf(navArgument("articleId") { type = NavType.StringType })
        ) { backStackEntry ->
            val articleId = backStackEntry.arguments?.getString("articleId") ?: ""
            val article = knowledgeViewModel.articles.value.find { it.id == articleId }

            if (article != null) {
                ArticleDetailScreen(
                    article = article,
                    onBackClick = { navController.popBackStack() }
                )
            } else {
                Text("Article not found")
            }
        }

        composable(
            route = Screen.SaleDetail.route,
            arguments = listOf(navArgument("itemId") { type = NavType.StringType }),
            deepLinks = listOf(
                androidx.navigation.navDeepLink {
                    uriPattern = "https://kukuhub.app/sale/{itemId}"
                }
            )
        ) { backStackEntry ->
            val itemId = backStackEntry.arguments?.getString("itemId") ?: ""
            val profileViewModel: ProfileViewModel = viewModel()
            SaleDetailScreen(
                itemId = itemId,
                viewModel = profileViewModel,
                onBackClick = { 
                    if (navController.previousBackStackEntry != null) {
                        navController.popBackStack()
                    } else {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }
    }
}
