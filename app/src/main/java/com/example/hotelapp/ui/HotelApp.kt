package com.example.hotelapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.hotelapp.R
import com.example.hotelapp.data.local.entity.GuestEntity

private const val HOME_ROUTE = "home"
private const val ROOMS_ROUTE = "rooms"
private const val GUESTS_ROUTE = "guests"
private const val BOOKINGS_ROUTE = "bookings"
private const val MORE_ROUTE = "more"
private const val SERVICES_ROUTE = "services"
private const val EMPLOYEES_ROUTE = "employees"

@Composable
fun HotelApp(viewModel: HotelViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val selectedTab = when (currentRoute) {
        SERVICES_ROUTE, EMPLOYEES_ROUTE -> MORE_ROUTE
        else -> currentRoute
    }

    Scaffold(
        bottomBar = {
            HotelNavigationBar(
                currentRoute = selectedTab,
                onNavigate = { route ->
                    viewModel.clearMessage()
                    navController.navigateToTopLevel(route)
                },
            )
        },
    ) { contentPadding ->
        NavHost(
            navController = navController,
            startDestination = HOME_ROUTE,
            modifier = Modifier.padding(contentPadding),
        ) {
            composable(HOME_ROUTE) {
                HomeScreen(
                    viewModel = viewModel,
                    onRooms = { navController.navigateToTopLevel(ROOMS_ROUTE) },
                    onGuests = { navController.navigateToTopLevel(GUESTS_ROUTE) },
                    onBookings = { navController.navigateToTopLevel(BOOKINGS_ROUTE) },
                )
            }
            composable(ROOMS_ROUTE) { RoomsScreen(viewModel = viewModel) }
            composable(GUESTS_ROUTE) { GuestsScreen(viewModel = viewModel) }
            composable(BOOKINGS_ROUTE) { BookingsScreen(viewModel = viewModel) }
            composable(MORE_ROUTE) {
                MoreScreen(
                    onServices = { navController.navigate(SERVICES_ROUTE) },
                    onEmployees = { navController.navigate(EMPLOYEES_ROUTE) },
                )
            }
            composable(SERVICES_ROUTE) { ServicesScreen(viewModel = viewModel) }
            composable(EMPLOYEES_ROUTE) { EmployeesScreen(viewModel = viewModel) }
        }
    }
}

private fun NavHostController.navigateToTopLevel(route: String) {
    if (currentDestination?.route == route) return
    navigate(route) {
        popUpTo(HOME_ROUTE) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun HotelNavigationBar(currentRoute: String?, onNavigate: (String) -> Unit) {
    NavigationBar {
        NavigationBarItem(
            selected = currentRoute == HOME_ROUTE,
            onClick = { onNavigate(HOME_ROUTE) },
            icon = { Text(stringResource(R.string.navigation_home_icon)) },
            label = { Text(stringResource(R.string.navigation_home)) },
        )
        NavigationBarItem(
            selected = currentRoute == ROOMS_ROUTE,
            onClick = { onNavigate(ROOMS_ROUTE) },
            icon = { Text(stringResource(R.string.navigation_rooms_icon)) },
            label = { Text(stringResource(R.string.navigation_rooms)) },
        )
        NavigationBarItem(
            selected = currentRoute == GUESTS_ROUTE,
            onClick = { onNavigate(GUESTS_ROUTE) },
            icon = { Text(stringResource(R.string.navigation_guests_icon)) },
            label = { Text(stringResource(R.string.navigation_guests)) },
        )
        NavigationBarItem(
            selected = currentRoute == BOOKINGS_ROUTE,
            onClick = { onNavigate(BOOKINGS_ROUTE) },
            icon = { Text(stringResource(R.string.navigation_bookings_icon)) },
            label = { Text(stringResource(R.string.navigation_bookings)) },
        )
        NavigationBarItem(
            selected = currentRoute == MORE_ROUTE,
            onClick = { onNavigate(MORE_ROUTE) },
            icon = { Text(stringResource(R.string.navigation_more_icon)) },
            label = { Text(stringResource(R.string.navigation_more)) },
        )
    }
}

@Composable
private fun GuestsScreen(viewModel: HotelViewModel) {
    val guests by viewModel.guests.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf(EMPTY_TEXT) }
    var editingGuest by remember { mutableStateOf<GuestEntity?>(null) }
    var guestToDelete by remember { mutableStateOf<GuestEntity?>(null) }
    var isFormVisible by rememberSaveable { mutableStateOf(false) }
    val visibleGuests = guests.filter { guest ->
        guest.fullName.contains(query, ignoreCase = true) || guest.phone.contains(query)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(screenPadding),
        verticalArrangement = Arrangement.spacedBy(contentSpacing),
    ) {
        Text(
            text = stringResource(R.string.guests_title),
            style = MaterialTheme.typography.headlineMedium,
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.guests_search_label)) },
            singleLine = true,
        )
        message?.let { currentMessage ->
            Text(text = stringResource(hotelUiMessageResource(currentMessage)))
        }
        GuestList(
            modifier = Modifier.weight(1f),
            guests = visibleGuests,
            onEdit = { guest ->
                editingGuest = guest
                isFormVisible = true
            },
            onDelete = { guestToDelete = it },
        )
        Button(
            onClick = {
                editingGuest = null
                isFormVisible = true
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.guest_add))
        }
    }

    if (isFormVisible) {
        GuestFormDialog(
            guest = editingGuest,
            onDismiss = { isFormVisible = false },
            onSave = { fullName, phone, email ->
                viewModel.saveGuest(fullName, phone, email, editingGuest)
                isFormVisible = false
            },
        )
    }
    guestToDelete?.let { guest ->
        AlertDialog(
            onDismissRequest = { guestToDelete = null },
            title = { Text(stringResource(R.string.guest_delete_title)) },
            text = { Text(stringResource(R.string.guest_delete_confirm, guest.fullName)) },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteGuest(guest); guestToDelete = null }) {
                    Text(stringResource(R.string.common_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { guestToDelete = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

}

@Composable
private fun GuestList(
    modifier: Modifier,
    guests: List<GuestEntity>,
    onEdit: (GuestEntity) -> Unit,
    onDelete: (GuestEntity) -> Unit,
) {
    if (guests.isEmpty()) {
        Text(
            text = stringResource(R.string.guests_empty),
            modifier = modifier,
        )
    } else {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(cardSpacing),
        ) {
            items(guests, key = GuestEntity::id) { guest ->
                GuestCard(guest = guest, onEdit = onEdit, onDelete = onDelete)
            }
        }
    }
}

@Composable
private fun GuestCard(
    guest: GuestEntity,
    onEdit: (GuestEntity) -> Unit,
    onDelete: (GuestEntity) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(cardTextSpacing),
        ) {
            Text(text = guest.fullName, style = MaterialTheme.typography.titleMedium)
            Text(text = guest.phone)
            guest.email?.let { email -> Text(text = email) }
            Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
                TextButton(onClick = { onEdit(guest) }) {
                    Text(text = stringResource(R.string.common_edit))
                }
                TextButton(onClick = { onDelete(guest) }) {
                    Text(text = stringResource(R.string.common_delete))
                }
            }
        }
    }
}

@Composable
private fun GuestFormDialog(
    guest: GuestEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
) {
    var fullName by rememberSaveable(guest?.id) { mutableStateOf(guest?.fullName.orEmpty()) }
    var phone by rememberSaveable(guest?.id) { mutableStateOf(guest?.phone.orEmpty()) }
    var email by rememberSaveable(guest?.id) { mutableStateOf(guest?.email.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (guest == null) R.string.guest_add_title else R.string.guest_edit_title,
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(dialogSpacing)) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(stringResource(R.string.guest_name)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(stringResource(R.string.guest_phone)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(stringResource(R.string.guest_email)) },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(fullName, phone, email) },
                enabled = fullName.isNotBlank() && phone.isNotBlank(),
            ) {
                Text(text = stringResource(R.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.common_cancel))
            }
        },
    )
}

private const val EMPTY_TEXT = ""
private val screenPadding = 20.dp
private val contentSpacing = 12.dp
private val cardSpacing = 10.dp
private val cardContentPadding = 16.dp
private val cardTextSpacing = 4.dp
private val buttonSpacing = 8.dp
private val dialogSpacing = 8.dp
