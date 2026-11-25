package com.example.hotelapp.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.hotelapp.R
import com.example.hotelapp.data.local.entity.RoomEntity
import com.example.hotelapp.data.local.entity.RoomTypeEntity
import com.example.hotelapp.domain.model.MoneyFormat
import com.example.hotelapp.domain.model.RoomTechnicalStatus

private val roomsPadding = 18.dp
private val roomsSpacing = 10.dp
private val roomCardPadding = 14.dp

@Composable
fun RoomsScreen(viewModel: HotelViewModel) {
    val rooms by viewModel.rooms.collectAsStateWithLifecycle()
    val roomTypes by viewModel.roomTypes.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf(EMPTY_ROOM_QUERY) }
    var statusFilter by rememberSaveable { mutableStateOf<RoomTechnicalStatus?>(null) }
    var filterExpanded by rememberSaveable { mutableStateOf(false) }
    var editingRoom by remember { mutableStateOf<RoomEntity?>(null) }
    var roomFormVisible by rememberSaveable { mutableStateOf(false) }
    var roomTypesVisible by rememberSaveable { mutableStateOf(false) }
    var editingRoomType by remember { mutableStateOf<RoomTypeEntity?>(null) }
    var roomTypeFormVisible by rememberSaveable { mutableStateOf(false) }
    val typesById = remember(roomTypes) { roomTypes.associateBy(RoomTypeEntity::id) }
    val filteredRooms = rooms.filter { room ->
        (room.roomNumber.contains(query, ignoreCase = true) ||
            typesById[room.roomTypeId]?.name?.contains(query, ignoreCase = true) == true) &&
            (statusFilter == null || room.technicalStatus == statusFilter)
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(roomsPadding),
        verticalArrangement = Arrangement.spacedBy(roomsSpacing),
    ) {
        Text(stringResource(R.string.rooms_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.rooms_count, rooms.size))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.rooms_search)) },
            singleLine = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(roomsSpacing)) {
            Box(modifier = Modifier.weight(1f)) {
                TextButton(onClick = { filterExpanded = true }) {
                    Text(stringResource(roomFilterLabel(statusFilter)))
                }
                DropdownMenu(expanded = filterExpanded, onDismissRequest = { filterExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.rooms_filter_all)) },
                        onClick = { statusFilter = null; filterExpanded = false },
                    )
                    RoomTechnicalStatus.entries.forEach { status ->
                        DropdownMenuItem(
                            text = { Text(stringResource(roomStatusLabel(status))) },
                            onClick = { statusFilter = status; filterExpanded = false },
                        )
                    }
                }
            }
            TextButton(onClick = { roomTypesVisible = true }) {
                Text(stringResource(R.string.room_types_manage))
            }
        }
        message?.let { Text(stringResource(hotelUiMessageResource(it))) }
        if (filteredRooms.isEmpty()) {
            Text(stringResource(R.string.rooms_empty), modifier = Modifier.weight(1f))
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = roomsPadding),
                verticalArrangement = Arrangement.spacedBy(roomsSpacing),
            ) {
                items(filteredRooms, key = RoomEntity::id) { room ->
                    RoomManagementCard(room, typesById[room.roomTypeId]) {
                        editingRoom = room
                        roomFormVisible = true
                    }
                }
            }
        }
        Button(
            onClick = { editingRoom = null; roomFormVisible = true },
            modifier = Modifier.fillMaxWidth(),
            enabled = roomTypes.isNotEmpty(),
        ) { Text(stringResource(R.string.room_add)) }
    }

    if (roomFormVisible) {
        RoomFormDialog(
            room = editingRoom,
            roomTypes = roomTypes,
            onDismiss = { roomFormVisible = false },
            onSave = { room -> viewModel.saveRoom(room); roomFormVisible = false },
        )
    }
    if (roomTypesVisible) {
        RoomTypesDialog(
            roomTypes = roomTypes,
            onDismiss = { roomTypesVisible = false },
            onAdd = { editingRoomType = null; roomTypeFormVisible = true },
            onEdit = { editingRoomType = it; roomTypeFormVisible = true },
        )
    }
    if (roomTypesVisible && roomTypeFormVisible) {
        RoomTypeFormDialog(
            roomType = editingRoomType,
            onDismiss = { roomTypeFormVisible = false; editingRoomType = null },
            onSave = { type ->
                viewModel.saveRoomType(type)
                roomTypeFormVisible = false
                editingRoomType = null
            },
        )
    }
}

@Composable
private fun RoomManagementCard(room: RoomEntity, roomType: RoomTypeEntity?, onEdit: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(roomCardPadding),
            verticalArrangement = Arrangement.spacedBy(roomsSpacing),
        ) {
            Text(
                stringResource(R.string.hotel_room_number, room.roomNumber),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(stringResource(R.string.hotel_room_floor, room.floor))
            Text(stringResource(R.string.hotel_room_type_name, roomType?.name ?: "—"))
            roomType?.let { Text(stringResource(R.string.room_type_price, MoneyFormat.formatCents(it.nightlyRateCents))) }
            Text(stringResource(roomStatusLabel(room.technicalStatus)))
            TextButton(onClick = onEdit) { Text(stringResource(R.string.common_edit)) }
        }
    }
}

@Composable
private fun RoomFormDialog(
    room: RoomEntity?,
    roomTypes: List<RoomTypeEntity>,
    onDismiss: () -> Unit,
    onSave: (RoomEntity) -> Unit,
) {
    var number by rememberSaveable(room?.id) { mutableStateOf(room?.roomNumber.orEmpty()) }
    var floorText by rememberSaveable(room?.id) { mutableStateOf(room?.floor?.toString().orEmpty()) }
    var typeId by rememberSaveable(room?.id) { mutableStateOf(room?.roomTypeId ?: roomTypes.firstOrNull()?.id) }
    var status by rememberSaveable(room?.id) { mutableStateOf(room?.technicalStatus ?: RoomTechnicalStatus.READY) }
    val floor = floorText.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (room == null) R.string.room_add_title else R.string.room_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(roomsSpacing)) {
                OutlinedTextField(number, { number = it }, label = { Text(stringResource(R.string.room_number)) }, singleLine = true)
                OutlinedTextField(floorText, { floorText = it }, label = { Text(stringResource(R.string.room_floor)) }, singleLine = true)
                RoomTypeSelector(roomTypes, typeId) { typeId = it }
                RoomStatusSelector(status) { status = it }
            }
        },
        confirmButton = {
            TextButton(
                enabled = number.isNotBlank() && floor != null && floor >= 0 && typeId != null,
                onClick = {
                    onSave(RoomEntity(
                        id = room?.id ?: NEW_ROOM_ID,
                        roomNumber = number.trim(),
                        floor = floor ?: 0,
                        roomTypeId = typeId ?: return@TextButton,
                        technicalStatus = status,
                    ))
                },
            ) { Text(stringResource(R.string.common_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}

@Composable
private fun RoomTypeSelector(types: List<RoomTypeEntity>, selectedId: Long?, onSelect: (Long) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val selected = types.firstOrNull { it.id == selectedId }
    Box {
        OutlinedTextField(
            value = selected?.name.orEmpty(), onValueChange = {}, readOnly = true,
            modifier = Modifier.fillMaxWidth().clickable { expanded = true },
            label = { Text(stringResource(R.string.room_type_select)) },
        )
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            types.forEach { type ->
                DropdownMenuItem(text = { Text(type.name) }, onClick = { onSelect(type.id); expanded = false })
            }
        }
    }
}

@Composable
private fun RoomStatusSelector(status: RoomTechnicalStatus, onSelect: (RoomTechnicalStatus) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        OutlinedTextField(
            value = stringResource(roomStatusLabel(status)), onValueChange = {}, readOnly = true,
            modifier = Modifier.fillMaxWidth().clickable { expanded = true },
            label = { Text(stringResource(R.string.room_technical_status)) },
        )
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            RoomTechnicalStatus.entries.forEach { value ->
                DropdownMenuItem(text = { Text(stringResource(roomStatusLabel(value))) }, onClick = { onSelect(value); expanded = false })
            }
        }
    }
}

@Composable
private fun RoomTypesDialog(
    roomTypes: List<RoomTypeEntity>,
    onDismiss: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (RoomTypeEntity) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.room_types_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(roomsSpacing)) {
                if (roomTypes.isEmpty()) Text(stringResource(R.string.room_types_empty))
                roomTypes.forEach { type ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(type.name, style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(R.string.room_type_price, MoneyFormat.formatCents(type.nightlyRateCents)))
                            Text(stringResource(R.string.room_type_capacity, type.capacity))
                        }
                        TextButton(onClick = { onEdit(type) }) { Text(stringResource(R.string.common_edit)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onAdd) { Text(stringResource(R.string.room_type_add)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_close)) } },
    )
}

@Composable
private fun RoomTypeFormDialog(roomType: RoomTypeEntity?, onDismiss: () -> Unit, onSave: (RoomTypeEntity) -> Unit) {
    var name by rememberSaveable(roomType?.id) { mutableStateOf(roomType?.name.orEmpty()) }
    var capacityText by rememberSaveable(roomType?.id) { mutableStateOf(roomType?.capacity?.toString().orEmpty()) }
    var rateText by rememberSaveable(roomType?.id) {
        mutableStateOf(roomType?.nightlyRateCents?.let { MoneyFormat.toRublesInput(it) } ?: EMPTY_MONEY)
    }
    var description by rememberSaveable(roomType?.id) { mutableStateOf(roomType?.description.orEmpty()) }
    val capacity = capacityText.toIntOrNull()
    val rateCents = MoneyFormat.parseRublesToCents(rateText)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (roomType == null) R.string.room_type_add else R.string.room_type_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(roomsSpacing)) {
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.room_type_name)) }, singleLine = true)
                OutlinedTextField(capacityText, { capacityText = it }, label = { Text(stringResource(R.string.room_type_capacity_label)) }, singleLine = true)
                OutlinedTextField(rateText, { rateText = it }, label = { Text(stringResource(R.string.room_type_rate)) }, singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text(stringResource(R.string.room_type_description)) })
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && capacity != null && capacity > 0 && rateCents != null && rateCents >= 0,
                onClick = {
                    onSave(RoomTypeEntity(
                        id = roomType?.id ?: NEW_ROOM_ID,
                        name = name.trim(), capacity = capacity ?: 1,
                        nightlyRateCents = rateCents ?: 0,
                        description = description.trim(),
                    ))
                },
            ) { Text(stringResource(R.string.common_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}

private fun roomStatusLabel(status: RoomTechnicalStatus): Int = when (status) {
    RoomTechnicalStatus.READY -> R.string.room_status_ready
    RoomTechnicalStatus.MAINTENANCE -> R.string.room_status_maintenance
    RoomTechnicalStatus.CLOSED -> R.string.room_status_closed
}

private fun roomFilterLabel(status: RoomTechnicalStatus?): Int = when (status) {
    null -> R.string.rooms_filter_all
    else -> roomStatusLabel(status)
}

private const val EMPTY_ROOM_QUERY = ""
private const val EMPTY_MONEY = "0.00"
private const val NEW_ROOM_ID = 0L
