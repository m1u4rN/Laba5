package hotel.data;

import hotel.model.Booking;

import java.util.List;

/**
 * Интерфейс репозитория бронирований (хранение в БД).
 */
public interface BookingRepository {

    /**
     * Текущий список бронирований (кэш в памяти).
     * Возвращается живая коллекция, но изменять её снаружи не нужно.
     */
    List<Booking> getAll();

    /** Перечитать все данные из БД в кэш. */
    void reloadFromDb();

    /** Добавить новое бронирование в БД и кэш. */
    void add(Booking booking);

    /** Обновить бронирование по индексу (индекс соответствует строке в таблице/кэше). */
    void update(int index, Booking booking);

    /** Удалить запись по индексу. */
    void remove(int index);

    /** Полностью очистить таблицу и кэш. */
    void clear();
}
