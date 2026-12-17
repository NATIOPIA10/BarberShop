package com.natiopia.queue.barber.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.natiopia.queue.barber.R
import com.natiopia.queue.barber.ui.blocked.AddBlockScreen
import com.natiopia.queue.barber.ui.blocked.BlockedTimesScreen
import com.natiopia.queue.barber.ui.bookings.BookingsScreen
import com.natiopia.queue.barber.ui.reports.ReportsScreen
import com.natiopia.queue.barber.ui.location.LocationPickerScreen
import com.natiopia.queue.barber.ui.login.LoginScreen
import com.natiopia.queue.barber.ui.settings.HoursScreen
import com.natiopia.queue.barber.ui.settings.ProfileScreen
import com.natiopia.queue.barber.ui.settings.SettingsScreen
import com.natiopia.queue.barber.ui.styles.NEW_STYLE_ID
import com.natiopia.queue.barber.ui.styles.StyleEditScreen
import com.natiopia.queue.barber.ui.styles.StylesScreen
import com.natiopia.queue.barber.ui.today.AppointmentScreen
import com.natiopia.queue.barber.ui.today.TodayScreen

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val HOME = "home"
    const val TODAY = "today"
    const val BOOKINGS = "bookings"
    const val REPORTS = "reports"
    const val APPOINTMENT = "today/appointment/{id}"
    fun appointment(id: String) = "today/appointment/$id"
    const val STYLES = "styles"
    const val STYLE_EDIT = "styles/edit/{id}"
    fun styleEdit(id: String) = "styles/edit/$id"
    const val SETTINGS = "settings"
    const val SETTINGS_PROFILE = "settings/profile"
    const val SETTINGS_HOURS = "settings/hours"
    const val SETTINGS_LOCATION = "settings/location"
    const val SETTINGS_BLOCKED = "settings/blocked"
    const val SETTINGS_BLOCKED_ADD = "settings/blocked/add"
}

@Composable
fun AppNav() {
    val nav = rememberNavController()
    val sessionVm: SessionViewModel = hiltViewModel()

    NavHost(navController = nav, startDestination = Routes.SPLASH) {
        composable(Routes.SPLASH) {
            val session by sessionVm.session.collectAsStateWithLifecycle()
            LaunchedEffect(session) {
                when (session) {
                    Session.Loading -> Unit
                    Session.LoggedOut -> nav.navigate(Routes.LOGIN) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                    Session.Barber -> nav.navigate(Routes.HOME) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                }
            }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo),
                        contentDescription = "App Logo",
                        modifier = Modifier
                            .size(160.dp)
                            .clip(RoundedCornerShape(32.dp))
                    )
                    Spacer(Modifier.height(24.dp))
                    Text(
                        text = "BarberShop Admin",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(32.dp))
                    CircularProgressIndicator()
                }
            }
        }
        composable(Routes.LOGIN) {
            LoginScreen(onLoggedIn = {
                nav.navigate(Routes.HOME) { popUpTo(Routes.LOGIN) { inclusive = true } }
            })
        }
        composable(Routes.HOME) {
            HomeShell(onLogout = {
                sessionVm.signOut()
                nav.navigate(Routes.LOGIN) { popUpTo(Routes.HOME) { inclusive = true } }
            })
        }
    }
}

@Composable
private fun HomeShell(onLogout: () -> Unit) {
    val inner = rememberNavController()
    val backStack by inner.currentBackStackEntryAsState()
    val current = backStack?.destination?.route

    Scaffold(
        bottomBar = {
            BarberBottomBar(
                currentRoute = current,
                onNavigate = { route ->
                    inner.navigate(route) {
                        popUpTo(inner.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        },
    ) { padding ->
        NavHost(inner, startDestination = Routes.TODAY, modifier = Modifier.padding(padding)) {
            composable(Routes.TODAY) {
                TodayScreen(onOpen = { id -> inner.navigate(Routes.appointment(id)) })
            }
            composable(Routes.BOOKINGS) {
                BookingsScreen(onOpen = { id -> inner.navigate(Routes.appointment(id)) })
            }
            composable(Routes.REPORTS) {
                ReportsScreen()
            }
            composable(
                route = Routes.APPOINTMENT,
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { AppointmentScreen(onBack = { inner.popBackStack() }) }
            composable(Routes.STYLES) {
                StylesScreen(
                    onAdd = { inner.navigate(Routes.styleEdit(NEW_STYLE_ID)) },
                    onEdit = { id -> inner.navigate(Routes.styleEdit(id)) },
                )
            }
            composable(
                route = Routes.STYLE_EDIT,
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { StyleEditScreen(onBack = { inner.popBackStack() }) }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onProfile = { inner.navigate(Routes.SETTINGS_PROFILE) },
                    onHours = { inner.navigate(Routes.SETTINGS_HOURS) },
                    onBlocked = { inner.navigate(Routes.SETTINGS_BLOCKED) },
                    onLogout = onLogout,
                )
            }
            composable(Routes.SETTINGS_PROFILE) {
                ProfileScreen(
                    onBack = { inner.popBackStack() },
                    onSetLocation = { inner.navigate(Routes.SETTINGS_LOCATION) },
                )
            }
            composable(Routes.SETTINGS_LOCATION) { LocationPickerScreen(onBack = { inner.popBackStack() }) }
            composable(Routes.SETTINGS_BLOCKED) {
                BlockedTimesScreen(
                    onBack = { inner.popBackStack() },
                    onAdd = { inner.navigate(Routes.SETTINGS_BLOCKED_ADD) },
                )
            }
            composable(Routes.SETTINGS_BLOCKED_ADD) { AddBlockScreen(onBack = { inner.popBackStack() }) }
            composable(Routes.SETTINGS_HOURS) { HoursScreen(onBack = { inner.popBackStack() }) }
        }
    }
}

@Composable
private fun BarberBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)),
        color = Color.White,
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BarberNavItem(
                icon = Icons.Filled.Home,
                label = "Home",
                selected = currentRoute == Routes.TODAY,
                onClick = { onNavigate(Routes.TODAY) }
            )
            BarberNavItem(
                icon = Icons.Filled.DateRange,
                label = "Bookings",
                selected = currentRoute == Routes.BOOKINGS,
                onClick = { onNavigate(Routes.BOOKINGS) }
            )
            BarberNavItem(
                icon = Icons.Filled.Person,
                label = "Styles",
                selected = currentRoute == Routes.STYLES,
                onClick = { onNavigate(Routes.STYLES) }
            )
            BarberNavItem(
                icon = Icons.Filled.DateRange,
                label = "Reports",
                selected = currentRoute == Routes.REPORTS,
                onClick = { onNavigate(Routes.REPORTS) }
            )
            BarberNavItem(
                icon = Icons.Filled.Settings,
                label = "Settings",
                selected = currentRoute?.startsWith(Routes.SETTINGS) == true,
                onClick = { onNavigate(Routes.SETTINGS) }
            )
        }
    }
}

@Composable
private fun BarberNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val activeColor = Color(0xFFFF7D13)
    val inactiveColor = Color(0xFF777777)
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (selected) activeColor else inactiveColor,
            modifier = Modifier.size(24.dp)
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) activeColor else inactiveColor
        )
    }
}
