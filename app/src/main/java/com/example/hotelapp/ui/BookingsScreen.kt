package com.example.hotelapp.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.hotelapp.R
import com.example.hotelapp.data.local.entity.BookingEntity
import com.example.hotelapp.data.local.entity.GuestEntity
import com.example.hotelapp.data.local.entity.RoomEntity
import com.example.hotelapp.data.local.entity.RoomTypeEntity
import com.example.hotelapp.data.local.entity.PaymentEntity
import com.example.hotelapp.data.local.entity.HotelServiceEntity
import com.example.hotelapp.domain.model.BookingStatus
import com.example.hotelapp.domain.model.HotelDateFormat
import com.example.hotelapp.domain.model.MoneyFormat
import com.example.hotelapp.domain.model.PaymentMethod
import com.example.hotelapp.domain.model.PaymentStatus
import com.example.hotelapp.domain.model.ServiceOrderStatus

private val bookingScreenPadding = 20.dp
private val bookingContentSpacing = 12.dp
private val bookingCardSpacing = 10.dp
private val bookingCardPadding = 16.dp
private val bookingButtonSpacing = 8.dp

@Composable
fun BookingsScreen(viewModel: HotelViewModel) {
    val bookings by viewModel.bookings.collectAsStateWithLifecycle()
    val guests by viewModel.guests.collectAsStateWithLifecycle()
    val rooms by viewModel.rooms.collectAsStateWithLifecycle()
    val roomTypes by viewModel.roomTypes.collectAsStateWithLifecycle()
    val services by viewModel.services.collectAsStateWithLifecycle()
    val employees by viewModel.employees.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val guestsById = guests.associateBy(GuestEntity::id)
    val roomsById = rooms.associateBy(RoomEntity::id)
    val employeesById = employees.associateBy { it.id }
    var query by rememberSaveable { mutableStateOf(EMPTY_QUERY) }
    var editingBooking by remember { mutableStateOf<BookingEntity?>(null) }
    var detailsBooking by remember { mutableStateOf<BookingEntity?>(null) }
    var paymentBooking by remember { mutableStateOf<BookingEntity?>(null) }
    var paymentToRefund by remember { mutableStateOf<PaymentEntity?>(null) }
    var serviceBooking by remember { mutableStateOf<BookingEntity?>(null) }
    var formVisible by rememberSaveable { mutableStateOf(false) }
    val filteredBookings = bookings.filter { booking ->
        val guestName = guestsById[booking.guestId]?.fullName.orEmpty()
        val roomNumber = roomsById[booking.roomId]?.roomNumber.orEmpty()
        guestName.contains(query, ignoreCase = true) || roomNumber.contains(query, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bookingScreenPadding),
        verticalArrangement = Arrangement.spacedBy(bookingContentSpacing),
    ) {
        Text(
            text = stringResource(R.string.bookings_title),
            style = MaterialTheme.typography.headlineMedium,
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.bookings_search)) },
            singleLine = true,
        )
        message?.let { currentMessage ->
            Text(text = stringResource(hotelUiMessageResource(currentMessage)))
        }
        BookingList(
            modifier = Modifier.weight(1f),
            bookings = filteredBookings,
            guestsById = guestsById,
            roomsById = roomsById,
            onEdit = { booking ->
                editingBooking = booking
                formVisible = true
            },
            onChangeStatus = viewModel::changeBookingStatus,
            onDetails = { detailsBooking = it },
        )
        Button(
            onClick = {
                editingBooking = null
                formVisible = true
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = guests.isNotEmpty() && rooms.isNotEmpty(),
        ) {
            Text(text = stringResource(R.string.booking_add))
        }
    }

    if (formVisible) {
        BookingFormDialog(
            booking = editingBooking,
            guests = guests,
            rooms = rooms,
            roomTypes = roomTypes,
            viewModel = viewModel,
            onDismiss = { formVisible = false },
            onSave = { booking ->
                viewModel.saveBooking(booking)
                formVisible = false
            },
        )
    }
    detailsBooking?.let { booking ->
        BookingDetailsDialog(
            booking = booking,
            guestName = guestsById[booking.guestId]?.fullName,
            roomNumber = roomsById[booking.roomId]?.roomNumber,
            employeeName = booking.employeeId?.let { employeesById[it]?.fullName },
            services = services,
            viewModel = viewModel,
            onDismiss = { detailsBooking = null },
            onAddPayment = { detailsBooking = null; paymentBooking = booking },
            onAddService = { detailsBooking = null; serviceBooking = booking },
            onRefund = { payment -> detailsBooking = null; paymentToRefund = payment },
        )
    }
    paymentBooking?.let { booking ->
        PaymentFormDialog(
            booking = booking,
            viewModel = viewModel,
            onDismiss = { paymentBooking = null; detailsBooking = booking },
        )
    }
    serviceBooking?.let { booking ->
        ServiceOrderFormDialog(
            booking = booking,
            services = services.filter(HotelServiceEntity::isActive),
            viewModel = viewModel,
            onDismiss = { serviceBooking = null; detailsBooking = booking },
        )
    }
    paymentToRefund?.let { payment ->
        RefundConfirmationDialog(
            payment = payment,
            onDismiss = {
                paymentToRefund = null
                detailsBooking = bookings.firstOrNull { it.id == payment.bookingId }
            },
            onConfirm = {
                viewModel.refundPayment(payment.id)
                paymentToRefund = null
                detailsBooking = bookings.firstOrNull { it.id == payment.bookingId }
            },
        )
    }
}

@Composable
private fun BookingList(
    modifier: Modifier,
    bookings: List<BookingEntity>,
    guestsById: Map<Long, GuestEntity>,
    roomsById: Map<Long, RoomEntity>,
    onEdit: (BookingEntity) -> Unit,
    onChangeStatus: (Long, BookingStatus) -> Unit,
    onDetails: (BookingEntity) -> Unit,
) {
    if (bookings.isEmpty()) {
        Text(text = stringResource(R.string.bookings_empty), modifier = modifier)
    } else {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = bookingScreenPadding),
            verticalArrangement = Arrangement.spacedBy(bookingCardSpacing),
        ) {
            items(bookings, key = BookingEntity::id) { booking ->
                BookingCard(
                    booking = booking,
                    guest = guestsById[booking.guestId],
                    room = roomsById[booking.roomId],
                    onEdit = onEdit,
                    onChangeStatus = onChangeStatus,
                    onDetails = onDetails,
                )
            }
        }
    }
}

@Composable
private fun BookingCard(
    booking: BookingEntity,
    guest: GuestEntity?,
    room: RoomEntity?,
    onEdit: (BookingEntity) -> Unit,
    onChangeStatus: (Long, BookingStatus) -> Unit,
    onDetails: (BookingEntity) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(bookingCardPadding),
            verticalArrangement = Arrangement.spacedBy(bookingButtonSpacing),
        ) {
            Text(
                text = stringResource(R.string.booking_card_title, booking.id),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(text = stringResource(R.string.booking_guest, guest?.fullName ?: "—"))
            Text(text = stringResource(R.string.booking_room, room?.roomNumber ?: "—"))
            Text(text = stringResource(R.string.booking_dates, booking.checkInDate, booking.checkOutDate))
            Text(text = stringResource(bookingStatusResource(booking.status)))
            BookingActions(
                booking = booking,
                onEdit = onEdit,
                onChangeStatus = onChangeStatus,
            )
            TextButton(onClick = { onDetails(booking) }) {
                Text(stringResource(R.string.booking_details))
            }
        }
    }
}

@Composable
private fun BookingActions(
    booking: BookingEntity,
    onEdit: (BookingEntity) -> Unit,
    onChangeStatus: (Long, BookingStatus) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(bookingButtonSpacing)) {
        if (booking.status == BookingStatus.REQUESTED || booking.status == BookingStatus.CONFIRMED) {
            TextButton(onClick = { onEdit(booking) }) {
                Text(text = stringResource(R.string.common_edit))
            }
        }
        when (booking.status) {
            BookingStatus.REQUESTED -> {
                TextButton(onClick = { onChangeStatus(booking.id, BookingStatus.CONFIRMED) }) {
                    Text(text = stringResource(R.string.booking_confirm))
                }
                CancelBookingButton(booking.id, onChangeStatus)
            }

            BookingStatus.CONFIRMED -> {
                TextButton(onClick = { onChangeStatus(booking.id, BookingStatus.CHECKED_IN) }) {
                    Text(text = stringResource(R.string.booking_check_in))
                }
                CancelBookingButton(booking.id, onChangeStatus)
            }

            BookingStatus.CHECKED_IN -> {
                TextButton(onClick = { onChangeStatus(booking.id, BookingStatus.CHECKED_OUT) }) {
                    Text(text = stringResource(R.string.booking_check_out))
                }
            }

            BookingStatus.CHECKED_OUT, BookingStatus.CANCELLED -> Unit
        }
    }
}

@Composable
private fun CancelBookingButton(
    bookingId: Long,
    onChangeStatus: (Long, BookingStatus) -> Unit,
) {
    TextButton(onClick = { onChangeStatus(bookingId, BookingStatus.CANCELLED) }) {
        Text(text = stringResource(R.string.booking_cancel))
    }
}

@Composable
private fun RefundConfirmationDialog(
    payment: PaymentEntity,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.payment_refund_title)) },
        text = {
            Text(stringResource(
                R.string.payment_refund_confirm,
                MoneyFormat.formatCents(payment.amountCents),
            ))
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.payment_refund)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}

@Composable
private fun BookingDetailsDialog(
    booking: BookingEntity,
    guestName: String?,
    roomNumber: String?,
    employeeName: String?,
    services: List<HotelServiceEntity>,
    viewModel: HotelViewModel,
    onDismiss: () -> Unit,
    onAddPayment: () -> Unit,
    onAddService: () -> Unit,
    onRefund: (PaymentEntity) -> Unit,
) {
    val payments by viewModel.paymentsForBooking(booking.id).collectAsStateWithLifecycle(initialValue = emptyList())
    val orders by viewModel.serviceOrdersForBooking(booking.id).collectAsStateWithLifecycle(initialValue = emptyList())
    val message by viewModel.message.collectAsStateWithLifecycle()
    val serviceById = services.associateBy(HotelServiceEntity::id)
    val nights = runCatching { HotelDateFormat.nightsBetween(booking.checkInDate, booking.checkOutDate) }.getOrDefault(0L)
    val accommodation = nights * booking.nightlyRateCents
    val servicesTotal = orders.filter { it.status != ServiceOrderStatus.CANCELLED }
        .sumOf { it.quantity.toLong() * it.unitPriceCents }
    val total = accommodation + servicesTotal
    val paid = payments.filter { it.status == PaymentStatus.COMPLETED }.sumOf(PaymentEntity::amountCents)
    val balance = total - paid
    val canOrderServices = booking.status == BookingStatus.CONFIRMED || booking.status == BookingStatus.CHECKED_IN

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.booking_details_title, booking.id)) },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(bookingButtonSpacing),
            ) {
                Text(stringResource(R.string.booking_guest, guestName ?: "—"))
                Text(stringResource(R.string.booking_room, roomNumber ?: "—"))
                employeeName?.let { Text(stringResource(R.string.booking_employee, it)) }
                Text(stringResource(R.string.booking_dates, booking.checkInDate, booking.checkOutDate))
                Text(stringResource(R.string.booking_nights, nights))
                Text(stringResource(R.string.booking_accommodation_total, MoneyFormat.formatCents(accommodation)))
                Text(stringResource(R.string.booking_service_total, MoneyFormat.formatCents(servicesTotal)))
                Text(stringResource(R.string.booking_total, MoneyFormat.formatCents(total)), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.booking_paid_total, MoneyFormat.formatCents(paid)))
                Text(stringResource(R.string.booking_balance, MoneyFormat.formatCents(balance)), style = MaterialTheme.typography.titleMedium)

                Text(stringResource(R.string.booking_services_title), style = MaterialTheme.typography.titleSmall)
                if (orders.isEmpty()) Text(stringResource(R.string.booking_no_service_orders))
                orders.forEach { order ->
                    Column {
                        val label = serviceById[order.serviceId]?.name ?: stringResource(R.string.service_unknown)
                        Text(stringResource(R.string.booking_service_line, label, order.quantity, MoneyFormat.formatCents(order.unitPriceCents * order.quantity)))
                        Text(stringResource(serviceOrderStatusResource(order.status)))
                        if (order.status == ServiceOrderStatus.ORDERED) {
                            TextButton(onClick = {
                                viewModel.changeServiceOrderStatus(order.id, ServiceOrderStatus.COMPLETED)
                            }) { Text(stringResource(R.string.service_mark_completed)) }
                        }
                    }
                }
                if (canOrderServices) {
                    TextButton(onClick = onAddService, enabled = services.any(HotelServiceEntity::isActive)) {
                        Text(stringResource(R.string.service_order_add))
                    }
                }

                Text(stringResource(R.string.booking_payments_title), style = MaterialTheme.typography.titleSmall)
                if (payments.isEmpty()) Text(stringResource(R.string.booking_no_payments))
                payments.forEach { payment ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(paymentMethodResource(payment.method)))
                            Text(stringResource(R.string.booking_payment_line, MoneyFormat.formatCents(payment.amountCents)))
                            Text(stringResource(paymentStatusResource(payment.status)))
                        }
                        if (payment.status == PaymentStatus.COMPLETED) {
                            TextButton(onClick = { onRefund(payment) }) {
                                Text(stringResource(R.string.payment_refund))
                            }
                        }
                    }
                }
                if (message != null) Text(stringResource(hotelUiMessageResource(message!!)))
                if (booking.status != BookingStatus.CANCELLED && balance > 0) {
                    TextButton(onClick = onAddPayment) { Text(stringResource(R.string.payment_add)) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_close)) } },
    )
}

@Composable
private fun PaymentFormDialog(
    booking: BookingEntity,
    viewModel: HotelViewModel,
    onDismiss: () -> Unit,
) {
    var amountText by rememberSaveable(booking.id) { mutableStateOf(EMPTY_PAYMENT_AMOUNT) }
    var method by remember(booking.id) { mutableStateOf(PaymentMethod.CASH) }
    val amountCents = MoneyFormat.parseRublesToCents(amountText)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.payment_add_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(bookingButtonSpacing)) {
                OutlinedTextField(
                    amountText,
                    { amountText = it },
                    label = { Text(stringResource(R.string.payment_amount)) },
                    singleLine = true,
                )
                PaymentMethodSelector(method) { method = it }
                Text(stringResource(R.string.payment_positive_hint))
            }
        },
        confirmButton = {
            TextButton(
                enabled = amountCents != null && amountCents > 0,
                onClick = {
                    viewModel.addPayment(booking.id, amountCents ?: 0, method)
                    onDismiss()
                },
            ) { Text(stringResource(R.string.common_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}

@Composable
private fun PaymentMethodSelector(method: PaymentMethod, onSelect: (PaymentMethod) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        OutlinedTextField(
            value = stringResource(paymentMethodResource(method)),
            onValueChange = {},
            readOnly = true,
            modifier = Modifier.fillMaxWidth().clickable { expanded = true },
            label = { Text(stringResource(R.string.payment_method)) },
        )
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            PaymentMethod.entries.forEach { value ->
                DropdownMenuItem(
                    text = { Text(stringResource(paymentMethodResource(value))) },
                    onClick = { onSelect(value); expanded = false },
                )
            }
        }
    }
}

@Composable
private fun ServiceOrderFormDialog(
    booking: BookingEntity,
    services: List<HotelServiceEntity>,
    viewModel: HotelViewModel,
    onDismiss: () -> Unit,
) {
    var serviceId by rememberSaveable(booking.id) { mutableStateOf(services.firstOrNull()?.id) }
    var quantityText by rememberSaveable(booking.id) { mutableStateOf(DEFAULT_SERVICE_QUANTITY) }
    val quantity = quantityText.toIntOrNull()
    val service = services.firstOrNull { it.id == serviceId }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.service_order_add_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(bookingButtonSpacing)) {
                if (services.isEmpty()) Text(stringResource(R.string.services_empty_active))
                else ServiceSelector(services, serviceId) { serviceId = it }
                OutlinedTextField(
                    quantityText,
                    { quantityText = it },
                    label = { Text(stringResource(R.string.service_quantity)) },
                    singleLine = true,
                )
                if (service != null && quantity != null && quantity > 0) {
                    Text(stringResource(
                        R.string.service_order_total,
                        MoneyFormat.formatCents(service.priceCents * quantity),
                    ))
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = serviceId != null && quantity != null && quantity > 0,
                onClick = {
                    serviceId?.let { id -> viewModel.addServiceOrder(booking.id, id, quantity ?: 0) }
                    onDismiss()
                },
            ) { Text(stringResource(R.string.common_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}

@Composable
private fun ServiceSelector(
    services: List<HotelServiceEntity>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val selected = services.firstOrNull { it.id == selectedId }
    Box {
        OutlinedTextField(
            value = selected?.name.orEmpty(),
            onValueChange = {},
            readOnly = true,
            modifier = Modifier.fillMaxWidth().clickable { expanded = true },
            label = { Text(stringResource(R.string.service_select)) },
        )
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            services.forEach { service ->
                DropdownMenuItem(
                    text = { Text("${service.name} — ${MoneyFormat.formatCents(service.priceCents)}") },
                    onClick = { onSelect(service.id); expanded = false },
                )
            }
        }
    }
}

private fun paymentMethodResource(method: PaymentMethod): Int = when (method) {
    PaymentMethod.CASH -> R.string.payment_method_cash
    PaymentMethod.CARD -> R.string.payment_method_card
    PaymentMethod.BANK_TRANSFER -> R.string.payment_method_transfer
}

private fun paymentStatusResource(status: PaymentStatus): Int = when (status) {
    PaymentStatus.COMPLETED -> R.string.payment_status_completed
    PaymentStatus.REFUNDED -> R.string.payment_status_refunded
}

private fun serviceOrderStatusResource(status: ServiceOrderStatus): Int = when (status) {
    ServiceOrderStatus.ORDERED -> R.string.service_order_status_ordered
    ServiceOrderStatus.COMPLETED -> R.string.service_order_status_completed
    ServiceOrderStatus.CANCELLED -> R.string.service_order_status_cancelled
}

@Composable
private fun BookingFormDialog(
    booking: BookingEntity?,
    guests: List<GuestEntity>,
    rooms: List<RoomEntity>,
    roomTypes: List<RoomTypeEntity>,
    viewModel: HotelViewModel,
    onDismiss: () -> Unit,
    onSave: (BookingEntity) -> Unit,
) {
    val (form, actions) = rememberBookingForm(
        booking = booking,
        rooms = rooms,
        roomTypes = roomTypes,
        viewModel = viewModel,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            val titleResource = if (booking == null) {
                R.string.booking_add_title
            } else {
                R.string.booking_edit_title
            }
            Text(text = stringResource(titleResource))
        },
        text = { BookingFormFields(guests = guests, form = form, actions = actions) },
        confirmButton = {
            BookingSubmitButton(
                booking = booking,
                form = form,
                onSave = onSave,
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.common_cancel))
            }
        },
    )
}

@Composable
private fun BookingFormFields(
    guests: List<GuestEntity>,
    form: BookingFormState,
    actions: BookingFormActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(bookingButtonSpacing)) {
        GuestSelector(guests, form.guestId, actions.onGuestSelected)
        DateField(form.checkInDate, R.string.booking_check_in_date, actions.onCheckInChanged)
        DateField(form.checkOutDate, R.string.booking_check_out_date, actions.onCheckOutChanged)
        if (form.roomOptions.isEmpty()) {
            Text(text = stringResource(R.string.booking_no_rooms))
        } else {
            RoomSelector(form.roomOptions, form.roomId, actions.onRoomSelected)
        }
        form.nightlyRateCents?.let { rate ->
            Text(text = stringResource(R.string.booking_rate, MoneyFormat.formatCents(rate)))
        }
        Text(text = stringResource(R.string.booking_date_format_hint))
    }
}

@Composable
private fun BookingSubmitButton(
    booking: BookingEntity?,
    form: BookingFormState,
    onSave: (BookingEntity) -> Unit,
) {
    val bookingToSave = createBookingFromForm(booking, form)
    TextButton(
        onClick = { bookingToSave?.let(onSave) },
        enabled = form.isDateRangeValid && bookingToSave != null,
    ) {
        Text(text = stringResource(R.string.common_save))
    }
}

@Composable
private fun GuestSelector(
    guests: List<GuestEntity>,
    selectedGuestId: Long?,
    onGuestSelected: (Long) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val selectedGuest = guests.firstOrNull { it.id == selectedGuestId }

    Box {
        OutlinedTextField(
            value = selectedGuest?.fullName.orEmpty(),
            onValueChange = {},
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true },
            label = { Text(stringResource(R.string.booking_select_guest)) },
            readOnly = true,
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            guests.forEach { guest ->
                DropdownMenuItem(
                    text = { Text(guest.fullName) },
                    onClick = {
                        onGuestSelected(guest.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun RoomSelector(
    rooms: List<RoomEntity>,
    selectedRoomId: Long?,
    onRoomSelected: (Long) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val selectedRoom = rooms.firstOrNull { it.id == selectedRoomId }

    Box {
        OutlinedTextField(
            value = selectedRoom?.roomNumber.orEmpty(),
            onValueChange = {},
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true },
            label = { Text(stringResource(R.string.booking_select_room)) },
            readOnly = true,
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            rooms.forEach { room ->
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.hotel_room_number, room.roomNumber)) },
                    onClick = {
                        onRoomSelected(room.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun DateField(value: String, labelResource: Int, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(labelResource)) },
        singleLine = true,
        isError = value.isNotEmpty() && !HotelDateFormat.isValidDate(value),
    )
}

private fun bookingStatusResource(status: BookingStatus): Int = when (status) {
    BookingStatus.REQUESTED -> R.string.booking_status_requested
    BookingStatus.CONFIRMED -> R.string.booking_status_confirmed
    BookingStatus.CHECKED_IN -> R.string.booking_status_checked_in
    BookingStatus.CHECKED_OUT -> R.string.booking_status_checked_out
    BookingStatus.CANCELLED -> R.string.booking_status_cancelled
}

private const val EMPTY_QUERY = ""
private const val EMPTY_PAYMENT_AMOUNT = ""
private const val DEFAULT_SERVICE_QUANTITY = "1"
