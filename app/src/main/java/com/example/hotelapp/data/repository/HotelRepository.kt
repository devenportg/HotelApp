package com.example.hotelapp.data.repository

import androidx.room.withTransaction
import com.example.hotelapp.data.local.database.HotelDatabase
import com.example.hotelapp.data.local.entity.BookingEntity
import com.example.hotelapp.data.local.entity.EmployeeEntity
import com.example.hotelapp.data.local.entity.GuestEntity
import com.example.hotelapp.data.local.entity.HotelServiceEntity
import com.example.hotelapp.data.local.entity.PaymentEntity
import com.example.hotelapp.data.local.entity.RoomEntity
import com.example.hotelapp.data.local.entity.RoomTypeEntity
import com.example.hotelapp.data.local.entity.ServiceOrderEntity
import com.example.hotelapp.domain.model.BookingStatus
import com.example.hotelapp.domain.model.HotelDateFormat
import com.example.hotelapp.domain.model.PaymentStatus
import com.example.hotelapp.domain.model.ServiceOrderStatus
import kotlinx.coroutines.flow.Flow

class PaymentExceedsBalanceException : IllegalStateException("Платёж больше суммы к оплате")
class InvalidFinancialOperationException(message: String) : IllegalStateException(message)

class HotelRepository(private val database: HotelDatabase) {
    private val guestDao = database.guestDao()
    private val employeeDao = database.employeeDao()
    private val roomTypeDao = database.roomTypeDao()
    private val roomDao = database.roomDao()
    private val bookingDao = database.bookingDao()
    private val paymentDao = database.paymentDao()
    private val hotelServiceDao = database.hotelServiceDao()
    private val serviceOrderDao = database.serviceOrderDao()

    val guests: Flow<List<GuestEntity>> = guestDao.observeAll()
    val employees: Flow<List<EmployeeEntity>> = employeeDao.observeAll()
    val roomTypes: Flow<List<RoomTypeEntity>> = roomTypeDao.observeAll()
    val rooms: Flow<List<RoomEntity>> = roomDao.observeAll()
    val bookings: Flow<List<BookingEntity>> = bookingDao.observeAll()
    val services: Flow<List<HotelServiceEntity>> = hotelServiceDao.observeAll()

    fun searchGuests(query: String): Flow<List<GuestEntity>> = guestDao.search(query)

    fun findAvailableRooms(
        checkInDate: String,
        checkOutDate: String,
        excludedBookingId: Long = NEW_ENTITY_ID,
    ): Flow<List<RoomEntity>> = roomDao.observeAvailable(
        checkInDate = checkInDate,
        checkOutDate = checkOutDate,
        excludedBookingId = excludedBookingId,
    )

    suspend fun saveGuest(guest: GuestEntity): Long = if (guest.id == NEW_ENTITY_ID) {
        guestDao.insert(guest)
    } else {
        check(guestDao.update(guest) == ONE_UPDATED_ROW) { GUEST_NOT_FOUND }
        guest.id
    }

    suspend fun deleteGuest(guest: GuestEntity) {
        check(guestDao.delete(guest) == ONE_UPDATED_ROW) { GUEST_NOT_FOUND }
    }

    suspend fun saveRoom(room: RoomEntity): Long = roomDao.saveRoom(room)

    suspend fun saveRoomType(roomType: RoomTypeEntity): Long = if (roomType.id == NEW_ENTITY_ID) {
        roomTypeDao.insert(roomType)
    } else {
        check(roomTypeDao.update(roomType) == ONE_UPDATED_ROW) { ROOM_TYPE_NOT_FOUND }
        roomType.id
    }

    suspend fun saveBooking(booking: BookingEntity): Long = bookingDao.saveWithoutOverlap(
        booking.copy(employeeId = booking.employeeId ?: employeeDao.firstActiveId()),
    )

    suspend fun changeBookingStatus(bookingId: Long, status: BookingStatus) {
        bookingDao.transitionStatus(bookingId, status)
    }

    suspend fun saveEmployee(employee: EmployeeEntity): Long = if (employee.id == NEW_ENTITY_ID) {
        employeeDao.insert(employee)
    } else {
        check(employeeDao.update(employee) == ONE_UPDATED_ROW) { EMPLOYEE_NOT_FOUND }
        employee.id
    }

    suspend fun saveService(service: HotelServiceEntity): Long = if (service.id == NEW_ENTITY_ID) {
        hotelServiceDao.insert(service)
    } else {
        check(hotelServiceDao.update(service) == ONE_UPDATED_ROW) { SERVICE_NOT_FOUND }
        service.id
    }

    suspend fun addPayment(payment: PaymentEntity): Long = database.withTransaction {
        require(payment.amountCents > 0) { "Сумма оплаты должна быть больше нуля" }
        val booking = bookingDao.findById(payment.bookingId) ?: error(BOOKING_NOT_FOUND)
        if (booking.status == BookingStatus.CANCELLED) {
            throw InvalidFinancialOperationException("Нельзя принять оплату по отменённой брони")
        }
        val accommodationCents = Math.multiplyExact(
            HotelDateFormat.nightsBetween(booking.checkInDate, booking.checkOutDate),
            booking.nightlyRateCents,
        )
        val totalCharges = Math.addExact(
            accommodationCents,
            serviceOrderDao.totalActiveChargesCents(payment.bookingId),
        )
        val balance = totalCharges - paymentDao.totalCompletedCents(payment.bookingId)
        if (payment.amountCents > balance) throw PaymentExceedsBalanceException()
        paymentDao.insert(payment.copy(employeeId = payment.employeeId ?: employeeDao.firstActiveId()))
    }

    suspend fun refundPayment(paymentId: Long) = database.withTransaction {
        val payment = paymentDao.findById(paymentId) ?: error(PAYMENT_NOT_FOUND)
        check(payment.status == PaymentStatus.COMPLETED) { PAYMENT_ALREADY_REFUNDED }
        check(paymentDao.updateStatus(paymentId, PaymentStatus.REFUNDED) == ONE_UPDATED_ROW) {
            PAYMENT_NOT_FOUND
        }
    }

    suspend fun addServiceOrder(order: ServiceOrderEntity): Long = database.withTransaction {
        require(order.quantity > 0) { "Количество должно быть больше нуля" }
        val booking = bookingDao.findById(order.bookingId) ?: error(BOOKING_NOT_FOUND)
        if (booking.status != BookingStatus.CONFIRMED && booking.status != BookingStatus.CHECKED_IN) {
            throw InvalidFinancialOperationException("Услугу можно добавить только к действующей брони")
        }
        val service = hotelServiceDao.findById(order.serviceId) ?: error(SERVICE_NOT_FOUND)
        check(service.isActive) { SERVICE_INACTIVE }
        Math.multiplyExact(service.priceCents, order.quantity.toLong())
        serviceOrderDao.insert(
            order.copy(
                employeeId = order.employeeId ?: employeeDao.firstActiveId(),
                unitPriceCents = service.priceCents,
            ),
        )
    }

    suspend fun changeServiceOrderStatus(orderId: Long, status: ServiceOrderStatus) {
        check(serviceOrderDao.updateStatus(orderId, status) == ONE_UPDATED_ROW) { SERVICE_ORDER_NOT_FOUND }
    }

    fun paymentsForBooking(bookingId: Long): Flow<List<PaymentEntity>> =
        paymentDao.observeForBooking(bookingId)

    fun serviceOrdersForBooking(bookingId: Long): Flow<List<ServiceOrderEntity>> =
        serviceOrderDao.observeForBooking(bookingId)

    private companion object {
        const val NEW_ENTITY_ID = 0L
        const val ONE_UPDATED_ROW = 1
        const val GUEST_NOT_FOUND = "Гость не найден"
        const val ROOM_TYPE_NOT_FOUND = "Тип номера не найден"
        const val BOOKING_NOT_FOUND = "Бронирование не найдено"
        const val PAYMENT_NOT_FOUND = "Платёж не найден"
        const val PAYMENT_ALREADY_REFUNDED = "Платёж уже возвращён"
        const val EMPLOYEE_NOT_FOUND = "Сотрудник не найден"
        const val SERVICE_NOT_FOUND = "Услуга не найдена"
        const val SERVICE_INACTIVE = "Услуга отключена"
        const val SERVICE_ORDER_NOT_FOUND = "Заказ услуги не найден"
    }
}
