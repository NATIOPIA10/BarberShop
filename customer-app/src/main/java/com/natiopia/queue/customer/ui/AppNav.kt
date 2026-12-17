package com.natiopia.queue.customer.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.natiopia.queue.customer.R
import com.natiopia.queue.customer.ui.bookings.BookingDetailScreen
import com.natiopia.queue.customer.ui.bookings.MyBookingsScreen
import com.natiopia.queue.customer.ui.confirm.ConfirmScreen
import com.natiopia.queue.customer.ui.home.HomeScreen
import com.natiopia.queue.customer.ui.map.ShopMapScreen
import com.natiopia.queue.customer.ui.queue.QueueJoinScreen
import com.natiopia.queue.customer.ui.queue.QueueStatusScreen
import com.natiopia.queue.customer.ui.styles.StylesScreen
import com.natiopia.queue.customer.ui.success.SuccessScreen
import com.natiopia.queue.customer.ui.time.TimeScreen

object Routes {
    const val SPLASH = "splash"
    const val MODE_BOOK = "book"
    const val MODE_QUEUE = "queue"

    const val HOME = "home"
    const val STYLES = "styles/{mode}"
    const val TIME = "time/{styleId}"
    const val CONFIRM = "confirm/{styleId}/{start}"
    const val SUCCESS = "success/{appointmentId}"
    const val MY_BOOKINGS = "bookings"
    const val BOOKING_DETAIL = "bookings/{id}"
    const val QUEUE_JOIN = "queue/join/{styleId}"
    const val QUEUE_STATUS = "queue/{id}"
    const val SHOP_MAP = "map"

    fun styles(mode: String) = "styles/$mode"
    fun time(styleId: String) = "time/$styleId"
    fun confirm(styleId: String, start: Long) = "confirm/$styleId/$start"
    fun success(appointmentId: String) = "success/$appointmentId"
    fun bookingDetail(id: String) = "bookings/$id"
    fun queueJoin(styleId: String) = "queue/join/$styleId"
    fun queueStatus(id: String) = "queue/$id"
}

@Composable
fun AppNav() {
    val nav = rememberNavController()
    val navBackStackEntry by nav.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            if (currentRoute != Routes.SPLASH) {
                CustomerBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        nav.navigate(route) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { padding ->
        NavHost(nav, startDestination = Routes.SPLASH, modifier = Modifier.padding(padding)) {
            composable(Routes.SPLASH) {
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(1000)
                    nav.navigate(Routes.HOME) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFFF7F7FA)),
                    contentAlignment = Alignment.Center
                ) {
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
                            text = "Melke Barbershop",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFF7D13)
                        )
                        Spacer(Modifier.height(32.dp))
                        CircularProgressIndicator(color = Color(0xFFFF7D13))
                    }
                }
            }
            composable(Routes.HOME) {
                HomeScreen(
                    onBook = { nav.navigate(Routes.styles(Routes.MODE_BOOK)) },
                    onJoinQueue = { nav.navigate(Routes.styles(Routes.MODE_QUEUE)) },
                    onOpenQueue = { id -> nav.navigate(Routes.queueStatus(id)) },
                    onMyBookings = { nav.navigate(Routes.MY_BOOKINGS) },
                    onViewMap = { nav.navigate(Routes.SHOP_MAP) },
                )
            }
            composable(Routes.SHOP_MAP) { ShopMapScreen(onBack = { nav.popBackStack() }) }
            composable(
                Routes.STYLES,
                arguments = listOf(navArgument("mode") { type = NavType.StringType }),
            ) { entry ->
                val mode = entry.arguments?.getString("mode").orEmpty()
                StylesScreen(
                    onBack = { nav.popBackStack() },
                    onPick = { styleId ->
                        if (mode == Routes.MODE_QUEUE) nav.navigate(Routes.queueJoin(styleId))
                        else nav.navigate(Routes.time(styleId))
                    },
                )
            }
            composable(
                Routes.TIME,
                arguments = listOf(navArgument("styleId") { type = NavType.StringType }),
            ) { entry ->
                val styleId = entry.arguments?.getString("styleId").orEmpty()
                TimeScreen(
                    onBack = { nav.popBackStack() },
                    onPick = { start -> nav.navigate(Routes.confirm(styleId, start)) },
                )
            }
            composable(
                Routes.CONFIRM,
                arguments = listOf(
                    navArgument("styleId") { type = NavType.StringType },
                    navArgument("start") { type = NavType.LongType },
                ),
            ) {
                ConfirmScreen(
                    onBack = { nav.popBackStack() },
                    onBooked = { id -> nav.navigate(Routes.success(id)) { popUpTo(Routes.HOME) } },
                )
            }
            composable(
                Routes.SUCCESS,
                arguments = listOf(navArgument("appointmentId") { type = NavType.StringType }),
            ) {
                SuccessScreen(
                    onHome = { nav.popBackStack(Routes.HOME, inclusive = false) },
                    onMyBookings = { nav.navigate(Routes.MY_BOOKINGS) { popUpTo(Routes.HOME) } },
                )
            }
            composable(Routes.MY_BOOKINGS) {
                MyBookingsScreen(
                    onBack = { nav.popBackStack() },
                    onOpen = { id -> nav.navigate(Routes.bookingDetail(id)) },
                )
            }
            composable(
                Routes.BOOKING_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { BookingDetailScreen(onBack = { nav.popBackStack() }) }
            composable(
                Routes.QUEUE_JOIN,
                arguments = listOf(navArgument("styleId") { type = NavType.StringType }),
            ) {
                QueueJoinScreen(
                    onBack = { nav.popBackStack() },
                    onJoined = { id -> nav.navigate(Routes.queueStatus(id)) { popUpTo(Routes.HOME) } },
                )
            }
            composable(
                Routes.QUEUE_STATUS,
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) {
                QueueStatusScreen(onHome = { nav.popBackStack(Routes.HOME, inclusive = false) })
            }
        }
    }
}

@Composable
private fun CustomerBottomBar(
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
                .padding(vertical = 10.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                icon = Icons.Filled.Home,
                label = "Home",
                selected = currentRoute == Routes.HOME || currentRoute == Routes.SPLASH,
                onClick = { onNavigate(Routes.HOME) }
            )
            BottomNavItem(
                icon = Icons.Filled.DateRange,
                label = "Bookings",
                selected = currentRoute == Routes.MY_BOOKINGS,
                onClick = { onNavigate(Routes.MY_BOOKINGS) }
            )
            BottomNavItem(
                icon = Icons.Filled.Menu,
                label = "Services",
                selected = currentRoute?.startsWith("styles") == true,
                onClick = { onNavigate(Routes.styles(Routes.MODE_BOOK)) }
            )
            BottomNavItem(
                icon = Icons.Filled.Person,
                label = "Profile",
                selected = currentRoute == Routes.SHOP_MAP,
                onClick = { onNavigate(Routes.SHOP_MAP) }
            )
        }
    }
}

@Composable
private fun BottomNavItem(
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
            .padding(horizontal = 14.dp, vertical = 4.dp),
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
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) activeColor else inactiveColor
        )
    }
}
