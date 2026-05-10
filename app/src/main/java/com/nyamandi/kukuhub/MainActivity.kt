package com.nyamandi.kukuhub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nyamandi.kukuhub.ui.navigation.BottomNavBar
import com.nyamandi.kukuhub.ui.navigation.KukuHubNavGraph
import com.nyamandi.kukuhub.ui.navigation.Screen
import com.nyamandi.kukuhub.ui.theme.KukuHubTheme
import com.nyamandi.kukuhub.viewmodel.AuthViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            KukuHubTheme {
                val navController = rememberNavController()
                val authViewModel: AuthViewModel = viewModel()
                val isLoggedIn by authViewModel.isLoggedIn.collectAsStateWithLifecycle()
                
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route


                val showBottomBar = isLoggedIn && currentRoute != Screen.Splash.route && 
                                   currentRoute != Screen.Onboarding.route &&
                                   currentRoute != Screen.Login.route &&
                                   currentRoute != Screen.Register.route

                Scaffold(
                    bottomBar = {
                        if (showBottomBar) {
                            BottomNavBar(navController)
                        }
                    }
                ) { padding ->
                    KukuHubNavGraph(
                        navController = navController,
                        modifier = Modifier.padding(padding),
                        startDestination = Screen.Splash.route
                    )
                }
            }
        }
    }
}
