package com.roblex.mapita.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.roblex.mapita.R
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.roblex.mapita.data.model.UserRole
import com.roblex.mapita.ui.area.AreaScreen
import com.roblex.mapita.ui.components.BottomNavBar
import com.roblex.mapita.ui.components.bottomNavItems
import com.roblex.mapita.ui.contact.ContactScreen
import com.roblex.mapita.ui.help.HelpScreen
import com.roblex.mapita.ui.legal.LegalScreen
import com.roblex.mapita.ui.login.LoginScreen
import com.roblex.mapita.ui.map.MapScreen
import com.roblex.mapita.ui.onboarding.OnboardingScreen
import com.roblex.mapita.ui.profile.ChangePasswordScreen
import com.roblex.mapita.ui.profile.ProfileScreen
import com.roblex.mapita.ui.register.RegisterScreen
import com.roblex.mapita.ui.resetpassword.ResetPasswordScreen
import com.roblex.mapita.ui.route.RouteScreen
import com.roblex.mapita.ui.schedule.ClassDetailScreen
import com.roblex.mapita.ui.schedule.ClassEditScreen
import com.roblex.mapita.ui.schedule.ScheduleScreen
import com.roblex.mapita.ui.settings.SettingsScreen
import com.roblex.mapita.ui.splash.SplashScreen
import com.roblex.mapita.ui.verifyemail.VerifyEmailScreen
import com.roblex.mapita.util.Routes
import kotlinx.coroutines.launch

/** Routes where the session is not active yet, so a session event must not navigate away from them. */
private val authRoutes = setOf(
    Routes.SPLASH,
    Routes.ONBOARDING,
    Routes.LOGIN,
    Routes.REGISTER,
    Routes.VERIFY_EMAIL,
    Routes.RESET_PASSWORD,
)

@Composable
fun MapItaApp(
    // Activity-scoped: the same instance lives for the whole app.
    sessionViewModel: MapItaViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val session by sessionViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Visitors (and anyone without a member session) do not see Schedule.
    val navItems = if (session.role == UserRole.MEMBER) {
        bottomNavItems
    } else {
        bottomNavItems.filter { it.route != Routes.SCHEDULE }
    }

    val expiredPassMessage = stringResource(R.string.mapita_text_000)

    // Send the user back to Login when the session ends (sign-out or expired visitor pass).
    LaunchedEffect(sessionViewModel, navController, expiredPassMessage) {
        sessionViewModel.events.collect { event ->
            if (navController.currentDestination?.route !in authRoutes) {
                navController.clearAndNavigate(Routes.LOGIN)
            }
            if (event == SessionEvent.PASS_EXPIRED) {
                launch {
                    snackbarHostState.showSnackbar(
                        expiredPassMessage,
                    )
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            // Only show the bottom bar on top-level screens (not on Login, Splash, etc.)
            if (navItems.any { it.route == currentRoute }) {
                BottomNavBar(
                    currentRoute = currentRoute,
                    items = navItems,
                    onItemClick = { route ->
                        navController.navigate(route) {
                            // Map is the root of the main section (Splash/Login are removed from the stack)
                            popUpTo(Routes.MAP) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier.padding(innerPadding),
        ) {
            // ---------- Start and authentication (phase B) ----------
            composable(Routes.SPLASH) {
                SplashScreen(onFinished = { destination -> navController.clearAndNavigate(destination) })
            }
            composable(Routes.ONBOARDING) {
                OnboardingScreen(onFinished = { navController.clearAndNavigate(Routes.LOGIN) })
            }
            composable(Routes.LOGIN) {
                LoginScreen(
                    onSignedIn = { navController.clearAndNavigate(Routes.MAP) },
                    onNeedsVerification = { navController.clearAndNavigate(Routes.VERIFY_EMAIL) },
                    onNavigateToRegister = { navController.navigate(Routes.REGISTER) },
                    onNavigateToResetPassword = { navController.navigate(Routes.RESET_PASSWORD) },
                )
            }
            composable(Routes.REGISTER) {
                RegisterScreen(
                    onRegistered = { navController.clearAndNavigate(Routes.VERIFY_EMAIL) },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.VERIFY_EMAIL) {
                VerifyEmailScreen(
                    onVerified = { navController.clearAndNavigate(Routes.MAP) },
                    onSignedOut = { navController.clearAndNavigate(Routes.LOGIN) },
                )
            }
            composable(Routes.RESET_PASSWORD) {
                ResetPasswordScreen(onBack = { navController.popBackStack() })
            }

            // ---------- Map (phase C) ----------
            composable(Routes.MAP) {
                MapScreen(
                    onAreaClick = { areaId -> navController.navigate(Routes.area(areaId)) },
                    onOpenRoute = { navController.navigate(Routes.route()) },
                )
            }
            composable(
                route = Routes.AREA,
                arguments = listOf(navArgument(Routes.Args.AREA_ID) { type = NavType.StringType }),
            ) { entry ->
                AreaScreen(
                    areaId = entry.arguments?.getString(Routes.Args.AREA_ID).orEmpty(),
                    onNavigateToRoute = { areaId -> navController.navigate(Routes.route(areaId)) },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = Routes.ROUTE,
                arguments = listOf(
                    navArgument(Routes.Args.AREA_ID) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { entry ->
                RouteScreen(
                    destinationAreaId = entry.arguments?.getString(Routes.Args.AREA_ID),
                    onBack = { navController.popBackStack() },
                )
            }

            // ---------- Schedule (phase D) ----------
            composable(Routes.SCHEDULE) {
                ScheduleScreen(
                    onClassClick = { classId -> navController.navigate(Routes.classDetail(classId)) },
                    onAddClass = { navController.navigate(Routes.classEdit()) },
                )
            }
            composable(
                route = Routes.CLASS_DETAIL,
                arguments = listOf(navArgument(Routes.Args.CLASS_ID) { type = NavType.StringType }),
            ) { entry ->
                ClassDetailScreen(
                    classId = entry.arguments?.getString(Routes.Args.CLASS_ID).orEmpty(),
                    onEdit = { classId -> navController.navigate(Routes.classEdit(classId)) },
                    onGoToRoom = { areaId -> navController.navigate(Routes.route(areaId)) },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = Routes.CLASS_EDIT,
                arguments = listOf(
                    navArgument(Routes.Args.CLASS_ID) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { entry ->
                ClassEditScreen(
                    classId = entry.arguments?.getString(Routes.Args.CLASS_ID),
                    onBack = { navController.popBackStack() },
                )
            }

            // ---------- Profile and extras (phase E) ----------
            composable(Routes.PROFILE) {
                ProfileScreen(
                    onChangePassword = { navController.navigate(Routes.CHANGE_PASSWORD) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onOpenContact = { navController.navigate(Routes.CONTACT) },
                    onOpenHelp = { navController.navigate(Routes.HELP) },
                    onOpenLegal = { type -> navController.navigate(Routes.legal(type)) },
                    onSignedOut = { navController.clearAndNavigate(Routes.LOGIN) },
                )
            }
            composable(Routes.CHANGE_PASSWORD) {
                ChangePasswordScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.CONTACT) {
                ContactScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.HELP) {
                HelpScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = Routes.LEGAL,
                arguments = listOf(navArgument(Routes.Args.LEGAL_TYPE) { type = NavType.StringType }),
            ) { entry ->
                LegalScreen(
                    type = entry.arguments?.getString(Routes.Args.LEGAL_TYPE) ?: Routes.LegalType.TERMS,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

/** Navigates to [route] and clears the whole back stack (used after sign-in, sign-out, splash...). */
private fun NavHostController.clearAndNavigate(route: String) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
