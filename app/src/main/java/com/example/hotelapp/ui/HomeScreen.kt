package com.example.hotelapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import com.example.hotelapp.R
import com.example.hotelapp.data.local.entity.BookingEntity
import com.example.hotelapp.data.local.entity.GuestEntity
import com.example.hotelapp.data.local.entity.RoomEntity
import com.example.hotelapp.domain.model.BookingStatus
import com.example.hotelapp.domain.model.HotelDateFormat

private val homePadding = 18.dp
private val homeSpacing = 12.dp

@Composable
fun HomeScreen(
    viewModel: HotelViewModel,
    onRooms: () -> Unit,
    onGuests: () -> Unit,
    onBookings: () -> Unit,
) {
    val rooms by viewModel.rooms.collectAsStateWithLifecycle()
    val guests by viewModel.guests.collectAsStateWithLifecycle()
    val bookings by viewModel.bookings.collectAsStateWithLifecycle()
    val today = HotelDateFormat.today()
    val activeBookings = bookings.filter {
        it.status == BookingStatus.REQUESTED || it.status == BookingStatus.CONFIRMED || it.status == BookingStatus.CHECKED_IN
    }
    val occupiedNow = activeBookings.filter {
        it.status == BookingStatus.CHECKED_IN ||
            (it.status == BookingStatus.CONFIRMED && it.checkInDate <= today && it.checkOutDate > today)
    }.map(BookingEntity::roomId).distinct().size
    val arrivals = activeBookings.filter {
        it.checkInDate == today && it.status == BookingStatus.CONFIRMED
    }
    val departures = activeBookings.filter {
        it.checkOutDate == today && it.status == BookingStatus.CHECKED_IN
    }
    val message by viewModel.message.collectAsStateWithLifecycle()
    val guestById = guests.associateBy(GuestEntity::id)
    val roomById = rooms.associateBy(RoomEntity::id)

    Column(
        Modifier.fillMaxSize().padding(homePadding),
        verticalArrangement = Arrangement.spacedBy(homeSpacing),
    ) {
        Text(stringResource(R.string.dashboard_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.dashboard_date, today))
        message?.let { Text(stringResource(hotelUiMessageResource(it))) }
        Row(horizontalArrangement = Arrangement.spacedBy(homeSpacing)) {
            SummaryCard(stringResource(R.string.dashboard_rooms), "${rooms.size}", Modifier.weight(1f), MaterialTheme.colorScheme.primaryContainer)
            SummaryCard(stringResource(R.string.dashboard_occupied), "$occupiedNow", Modifier.weight(1f), MaterialTheme.colorScheme.surface)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(homeSpacing)) {
            SummaryCard(stringResource(R.string.dashboard_guests), "${guests.size}", Modifier.weight(1f), MaterialTheme.colorScheme.surface)
            SummaryCard(stringResource(R.string.dashboard_bookings), "${activeBookings.size}", Modifier.weight(1f), MaterialTheme.colorScheme.secondaryContainer)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(homeSpacing)) {
            Button(onClick = onRooms, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.navigation_rooms)) }
            Button(onClick = onGuests, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.navigation_guests)) }
        }
        Button(onClick = onBookings, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.navigation_bookings))
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = homePadding),
            verticalArrangement = Arrangement.spacedBy(homeSpacing),
        ) {
            item { Text(stringResource(R.string.dashboard_arrivals), style = MaterialTheme.typography.titleMedium) }
            if (arrivals.isEmpty()) item { Text(stringResource(R.string.dashboard_no_arrivals)) }
            items(arrivals, key = { "arrival-${it.id}" }) { booking ->
                AppointmentRow(booking, guestById[booking.guestId]?.fullName, roomById[booking.roomId]?.roomNumber)
            }
            item { Text(stringResource(R.string.dashboard_departures), style = MaterialTheme.typography.titleMedium) }
            if (departures.isEmpty()) item { Text(stringResource(R.string.dashboard_no_departures)) }
            items(departures, key = { "departure-${it.id}" }) { booking ->
                AppointmentRow(booking, guestById[booking.guestId]?.fullName, roomById[booking.roomId]?.roomNumber)
            }
        }
    }
}

@Composable
private fun SummaryCard(title: String, value: String, modifier: Modifier = Modifier, containerColor: Color) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(homeSpacing), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.headlineSmall)
        }
    }
}

@Composable
private fun AppointmentRow(booking: BookingEntity, guest: String?, roomNumber: String?) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(homeSpacing),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(guest ?: stringResource(R.string.booking_guest_unknown))
                Text(stringResource(R.string.hotel_room_number, roomNumber ?: "—"))
            }
            Text("#${booking.id}")
        }
    }
}

@Composable
fun MoreScreen(onServices: () -> Unit, onEmployees: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(homePadding),
        verticalArrangement = Arrangement.spacedBy(homeSpacing),
    ) {
        Text(stringResource(R.string.more_title), style = MaterialTheme.typography.headlineMedium)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(homeSpacing)) {
                Text(stringResource(R.string.services_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.more_services_description))
                TextButton(onClick = onServices) { Text(stringResource(R.string.more_open)) }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(homeSpacing)) {
                Text(stringResource(R.string.employees_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.more_employees_description))
                TextButton(onClick = onEmployees) { Text(stringResource(R.string.more_open)) }
            }
        }
        Text(stringResource(R.string.more_local_data_notice))
    }
}
