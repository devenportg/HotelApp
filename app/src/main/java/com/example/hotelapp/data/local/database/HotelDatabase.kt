package com.example.hotelapp.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.hotelapp.data.local.dao.BookingDao
import com.example.hotelapp.data.local.dao.EmployeeDao
import com.example.hotelapp.data.local.dao.GuestDao
import com.example.hotelapp.data.local.dao.HotelServiceDao
import com.example.hotelapp.data.local.dao.PaymentDao
import com.example.hotelapp.data.local.dao.RoomDao
import com.example.hotelapp.data.local.dao.RoomTypeDao
import com.example.hotelapp.data.local.dao.ServiceOrderDao
import com.example.hotelapp.data.local.entity.BookingEntity
import com.example.hotelapp.data.local.entity.EmployeeEntity
import com.example.hotelapp.data.local.entity.GuestEntity
import com.example.hotelapp.data.local.entity.HotelServiceEntity
import com.example.hotelapp.data.local.entity.PaymentEntity
import com.example.hotelapp.data.local.entity.RoomEntity
import com.example.hotelapp.data.local.entity.RoomTypeEntity
import com.example.hotelapp.data.local.entity.ServiceOrderEntity
import com.example.hotelapp.domain.model.HotelDateFormat

@Database(
    entities = [
        GuestEntity::class,
        EmployeeEntity::class,
        RoomTypeEntity::class,
        RoomEntity::class,
        BookingEntity::class,
        PaymentEntity::class,
        HotelServiceEntity::class,
        ServiceOrderEntity::class,
    ],
    version = HOTEL_DATABASE_VERSION,
    exportSchema = true,
)
@TypeConverters(HotelConverters::class)
abstract class HotelDatabase : RoomDatabase() {
    abstract fun guestDao(): GuestDao

    abstract fun employeeDao(): EmployeeDao

    abstract fun roomTypeDao(): RoomTypeDao

    abstract fun roomDao(): RoomDao

    abstract fun bookingDao(): BookingDao

    abstract fun paymentDao(): PaymentDao

    abstract fun hotelServiceDao(): HotelServiceDao

    abstract fun serviceOrderDao(): ServiceOrderDao

    companion object {
        fun create(context: Context): HotelDatabase = Room.databaseBuilder(
            context.applicationContext,
            HotelDatabase::class.java,
            DATABASE_NAME,
        )
            .addCallback(HOTEL_DATABASE_CALLBACK)
            .build()
    }
}

object HotelDatabaseProvider {
    @Volatile
    private var instance: HotelDatabase? = null

    fun get(context: Context): HotelDatabase = instance ?: synchronized(this) {
        instance ?: HotelDatabase.create(context).also { instance = it }
    }
}

private val HOTEL_DATABASE_CALLBACK = object : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        createIntegrityTriggers(db)
        insertDemoData(db)
    }

    override fun onOpen(db: SupportSQLiteDatabase) {
        super.onOpen(db)
        createIntegrityTriggers(db)
    }
}

private fun createIntegrityTriggers(db: SupportSQLiteDatabase) {
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_booking_overlap_insert
        BEFORE INSERT ON bookings
        WHEN NEW.status IN ('REQUESTED', 'CONFIRMED', 'CHECKED_IN')
          AND EXISTS (
              SELECT 1 FROM bookings AS existing
              WHERE existing.roomId = NEW.roomId
                AND existing.status IN ('REQUESTED', 'CONFIRMED', 'CHECKED_IN')
                AND NEW.checkInDate < existing.checkOutDate
                AND NEW.checkOutDate > existing.checkInDate
          )
        BEGIN
            SELECT RAISE(ABORT, 'BOOKING_DATE_CONFLICT');
        END
        """.trimIndent(),
    )
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_booking_overlap_update
        BEFORE UPDATE OF roomId, checkInDate, checkOutDate, status ON bookings
        WHEN NEW.status IN ('REQUESTED', 'CONFIRMED', 'CHECKED_IN')
          AND EXISTS (
              SELECT 1 FROM bookings AS existing
              WHERE existing.roomId = NEW.roomId
                AND existing.id != NEW.id
                AND existing.status IN ('REQUESTED', 'CONFIRMED', 'CHECKED_IN')
                AND NEW.checkInDate < existing.checkOutDate
                AND NEW.checkOutDate > existing.checkInDate
          )
        BEGIN
            SELECT RAISE(ABORT, 'BOOKING_DATE_CONFLICT');
        END
        """.trimIndent(),
    )
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_booking_in_unavailable_room_insert
        BEFORE INSERT ON bookings
        WHEN NEW.status IN ('REQUESTED', 'CONFIRMED', 'CHECKED_IN')
          AND NOT EXISTS (
              SELECT 1 FROM rooms
              WHERE id = NEW.roomId AND technicalStatus = 'READY'
          )
        BEGIN
            SELECT RAISE(ABORT, 'ROOM_NOT_READY');
        END
        """.trimIndent(),
    )
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_booking_in_unavailable_room_update
        BEFORE UPDATE ON bookings
        WHEN NEW.status IN ('REQUESTED', 'CONFIRMED', 'CHECKED_IN')
          AND NOT EXISTS (
              SELECT 1 FROM rooms
              WHERE id = NEW.roomId AND technicalStatus = 'READY'
          )
        BEGIN
            SELECT RAISE(ABORT, 'ROOM_NOT_READY');
        END
        """.trimIndent(),
    )
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_invalid_booking_dates_insert
        BEFORE INSERT ON bookings
        WHEN NEW.checkInDate >= NEW.checkOutDate
        BEGIN
            SELECT RAISE(ABORT, 'INVALID_BOOKING_DATES');
        END
        """.trimIndent(),
    )
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_invalid_booking_dates_update
        BEFORE UPDATE OF checkInDate, checkOutDate ON bookings
        WHEN NEW.checkInDate >= NEW.checkOutDate
        BEGIN
            SELECT RAISE(ABORT, 'INVALID_BOOKING_DATES');
        END
        """.trimIndent(),
    )
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_invalid_guest_insert
        BEFORE INSERT ON guests
        WHEN TRIM(NEW.fullName) = '' OR TRIM(NEW.phone) = ''
        BEGIN
            SELECT RAISE(ABORT, 'GUEST_NAME_AND_PHONE_REQUIRED');
        END
        """.trimIndent(),
    )
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_invalid_guest_update
        BEFORE UPDATE OF fullName, phone ON guests
        WHEN TRIM(NEW.fullName) = '' OR TRIM(NEW.phone) = ''
        BEGIN
            SELECT RAISE(ABORT, 'GUEST_NAME_AND_PHONE_REQUIRED');
        END
        """.trimIndent(),
    )
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_invalid_room_type_insert
        BEFORE INSERT ON room_types
        WHEN TRIM(NEW.name) = '' OR NEW.capacity <= 0 OR NEW.nightlyRateCents < 0
        BEGIN
            SELECT RAISE(ABORT, 'INVALID_ROOM_TYPE');
        END
        """.trimIndent(),
    )
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_invalid_room_type_update
        BEFORE UPDATE OF name, capacity, nightlyRateCents ON room_types
        WHEN TRIM(NEW.name) = '' OR NEW.capacity <= 0 OR NEW.nightlyRateCents < 0
        BEGIN
            SELECT RAISE(ABORT, 'INVALID_ROOM_TYPE');
        END
        """.trimIndent(),
    )
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_invalid_room_insert
        BEFORE INSERT ON rooms
        WHEN TRIM(NEW.roomNumber) = '' OR NEW.floor < 0
        BEGIN
            SELECT RAISE(ABORT, 'INVALID_ROOM');
        END
        """.trimIndent(),
    )
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_invalid_room_update
        BEFORE UPDATE OF roomNumber, floor ON rooms
        WHEN TRIM(NEW.roomNumber) = '' OR NEW.floor < 0
        BEGIN
            SELECT RAISE(ABORT, 'INVALID_ROOM');
        END
        """.trimIndent(),
    )
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_invalid_employee_insert
        BEFORE INSERT ON employees
        WHEN TRIM(NEW.fullName) = '' OR TRIM(NEW.jobTitle) = ''
        BEGIN
            SELECT RAISE(ABORT, 'EMPLOYEE_FIELDS_REQUIRED');
        END
        """.trimIndent(),
    )
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_invalid_employee_update
        BEFORE UPDATE OF fullName, jobTitle ON employees
        WHEN TRIM(NEW.fullName) = '' OR TRIM(NEW.jobTitle) = ''
        BEGIN
            SELECT RAISE(ABORT, 'EMPLOYEE_FIELDS_REQUIRED');
        END
        """.trimIndent(),
    )
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_invalid_hotel_service_insert
        BEFORE INSERT ON hotel_services
        WHEN TRIM(NEW.name) = '' OR NEW.priceCents < 0
        BEGIN
            SELECT RAISE(ABORT, 'INVALID_HOTEL_SERVICE');
        END
        """.trimIndent(),
    )
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_invalid_hotel_service_update
        BEFORE UPDATE OF name, priceCents ON hotel_services
        WHEN TRIM(NEW.name) = '' OR NEW.priceCents < 0
        BEGIN
            SELECT RAISE(ABORT, 'INVALID_HOTEL_SERVICE');
        END
        """.trimIndent(),
    )
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_invalid_payment_insert
        BEFORE INSERT ON payments
        WHEN NEW.amountCents <= 0
        BEGIN
            SELECT RAISE(ABORT, 'PAYMENT_AMOUNT_MUST_BE_POSITIVE');
        END
        """.trimIndent(),
    )
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_invalid_payment_update
        BEFORE UPDATE OF amountCents ON payments
        WHEN NEW.amountCents <= 0
        BEGIN
            SELECT RAISE(ABORT, 'PAYMENT_AMOUNT_MUST_BE_POSITIVE');
        END
        """.trimIndent(),
    )
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_invalid_service_order_insert
        BEFORE INSERT ON service_orders
        WHEN NEW.quantity <= 0 OR NEW.unitPriceCents < 0
        BEGIN
            SELECT RAISE(ABORT, 'INVALID_SERVICE_ORDER');
        END
        """.trimIndent(),
    )
    db.execSQL(
        """
        CREATE TRIGGER IF NOT EXISTS prevent_invalid_service_order_update
        BEFORE UPDATE OF quantity, unitPriceCents ON service_orders
        WHEN NEW.quantity <= 0 OR NEW.unitPriceCents < 0
        BEGIN
            SELECT RAISE(ABORT, 'INVALID_SERVICE_ORDER');
        END
        """.trimIndent(),
    )
}

private fun insertDemoData(db: SupportSQLiteDatabase) {
    db.execSQL(
        """
        INSERT INTO room_types (id, name, capacity, nightlyRateCents, description) VALUES
        (1, 'Стандарт', 2, 450000, 'Номер для одного или двух гостей'),
        (2, 'Комфорт', 2, 650000, 'Улучшенный номер с рабочей зоной'),
        (3, 'Семейный', 4, 900000, 'Просторный номер для семьи')
        """.trimIndent(),
    )
    db.execSQL(
        """
        INSERT INTO rooms (id, roomNumber, floor, roomTypeId, technicalStatus) VALUES
        (1, '101', 1, 1, 'READY'),
        (2, '102', 1, 1, 'READY'),
        (3, '103', 1, 2, 'READY'),
        (4, '104', 1, 2, 'READY'),
        (5, '201', 2, 1, 'READY'),
        (6, '202', 2, 1, 'READY'),
        (7, '203', 2, 2, 'READY'),
        (8, '204', 2, 3, 'READY'),
        (9, '301', 3, 2, 'READY'),
        (10, '302', 3, 3, 'READY')
        """.trimIndent(),
    )
    db.execSQL(
        """
        INSERT INTO employees (id, fullName, jobTitle, isActive) VALUES
        (1, 'Иванова Анна', 'Администратор', 1),
        (2, 'Петров Сергей', 'Администратор стойки регистрации', 1)
        """.trimIndent(),
    )
    db.execSQL(
        """
        INSERT INTO hotel_services (id, name, description, priceCents, isActive) VALUES
        (1, 'Завтрак', 'Завтрак для одного гостя', 120000, 1),
        (2, 'Парковка', 'Одно парковочное место за сутки', 80000, 1),
        (3, 'Трансфер', 'Трансфер до аэропорта', 1500000, 1),
        (4, 'Стирка', 'Стирка одной загрузки белья', 250000, 1)
        """.trimIndent(),
    )
    db.execSQL(
        """
        INSERT INTO guests (id, fullName, phone, email, documentNumber) VALUES
        (1, 'Смирнова Анна', '+7 900 000-00-01', 'anna@example.test', NULL),
        (2, 'Кузнецов Илья', '+7 900 000-00-02', 'ilya@example.test', NULL),
        (3, 'Орлова Мария', '+7 900 000-00-03', NULL, NULL)
        """.trimIndent(),
    )
    val now = System.currentTimeMillis()
    db.execSQL(
        """
        INSERT INTO bookings (
            id, guestId, roomId, employeeId, checkInDate, checkOutDate, status,
            nightlyRateCents, createdAtMillis, note
        ) VALUES (
            1, 1, 1, 1, '${HotelDateFormat.today()}', '${HotelDateFormat.tomorrow()}',
            'CONFIRMED', 450000, $now, 'Демонстрационная бронь'
        )
        """.trimIndent(),
    )
    db.execSQL(
        """
        INSERT INTO payments (id, bookingId, employeeId, amountCents, paidAtMillis, method, status, receiptNumber)
        VALUES (1, 1, 1, 200000, $now, 'CASH', 'COMPLETED', 'DEMO-001')
        """.trimIndent(),
    )
    db.execSQL(
        """
        INSERT INTO service_orders (id, bookingId, serviceId, employeeId, quantity, unitPriceCents, orderedAtMillis, status)
        VALUES (1, 1, 1, 1, 1, 120000, $now, 'ORDERED')
        """.trimIndent(),
    )
}

private const val DATABASE_NAME = "hotel.db"
private const val HOTEL_DATABASE_VERSION = 1
