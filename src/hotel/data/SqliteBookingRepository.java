package hotel.data;

import hotel.model.Booking;
import hotel.model.BookingType;
import hotel.service.BookingException;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Реализация репозитория на SQLite.
 * Таблица bookings создаётся автоматически.
 */
public class SqliteBookingRepository implements BookingRepository {

    private final String url;
    private final List<Booking> cache = new ArrayList<>();
    private final List<Long> ids = new ArrayList<>();

    static {
        try {
            // Драйвер SQLite (jar sqlite-jdbc должен быть в classpath)
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError(
                    "Не найден JDBC-драйвер SQLite (org.sqlite.JDBC): " + e.getMessage());
        }
    }

    public SqliteBookingRepository(String url) {
        this.url = url;
        initDatabase();
        reloadFromDb();
    }

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection(url);
    }

    /** Создание таблицы, если её ещё нет. */
    private void initDatabase() {
        try (Connection conn = openConnection();
             Statement st = conn.createStatement()) {

            st.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS bookings (" +
                            "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                            "guest_name TEXT NOT NULL," +
                            "type TEXT NOT NULL," +
                            "nights INTEGER NOT NULL," +
                            "price_per_night REAL NOT NULL," +
                            "discount_percent REAL NOT NULL" +
                            ")"
            );
        } catch (SQLException e) {
            throw new BookingException("Ошибка инициализации БД: " + e.getMessage());
        }
    }

    @Override
    public synchronized List<Booking> getAll() {
        // возвращаем кэш (UI только читает)
        return cache;
    }

    @Override
    public synchronized void reloadFromDb() {
        cache.clear();
        ids.clear();

        try (Connection conn = openConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT id, guest_name, type, nights, price_per_night, discount_percent " +
                             "FROM bookings ORDER BY id")) {

            while (rs.next()) {
                long id = rs.getLong("id");
                String guest = rs.getString("guest_name");
                String typeStr = rs.getString("type");
                int nights = rs.getInt("nights");
                double price = rs.getDouble("price_per_night");
                double disc = rs.getDouble("discount_percent");

                BookingType type = BookingType.valueOf(typeStr);
                Booking b = new Booking(guest, type, nights, price, disc);

                cache.add(b);
                ids.add(id);
            }
        } catch (SQLException e) {
            throw new BookingException("Ошибка чтения из БД: " + e.getMessage());
        }
    }

    @Override
    public synchronized void add(Booking booking) {
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO bookings " +
                             "(guest_name, type, nights, price_per_night, discount_percent) " +
                             "VALUES (?,?,?,?,?)",
                     Statement.RETURN_GENERATED_KEYS
             )) {

            ps.setString(1, booking.getGuestName());
            ps.setString(2, booking.getType().name());
            ps.setInt(3, booking.getNights());
            ps.setDouble(4, booking.getPricePerNight());
            ps.setDouble(5, booking.getDiscountPercent());

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new BookingException("Не удалось добавить запись в БД");
            }

            long id = -1;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    id = keys.getLong(1);
                }
            }

            cache.add(booking);
            ids.add(id);

        } catch (SQLException e) {
            throw new BookingException("Ошибка добавления в БД: " + e.getMessage());
        }
    }

    private void checkIndex(int index) {
        if (index < 0 || index >= cache.size()) {
            throw new BookingException("Неверный индекс записи");
        }
    }

    @Override
    public synchronized void update(int index, Booking booking) {
        checkIndex(index);
        long id = ids.get(index);

        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE bookings SET " +
                             "guest_name = ?, " +
                             "type = ?, " +
                             "nights = ?, " +
                             "price_per_night = ?, " +
                             "discount_percent = ? " +
                             "WHERE id = ?"
             )) {

            ps.setString(1, booking.getGuestName());
            ps.setString(2, booking.getType().name());
            ps.setInt(3, booking.getNights());
            ps.setDouble(4, booking.getPricePerNight());
            ps.setDouble(5, booking.getDiscountPercent());
            ps.setLong(6, id);

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new BookingException("Запись для обновления не найдена в БД");
            }

            cache.set(index, booking);

        } catch (SQLException e) {
            throw new BookingException("Ошибка обновления в БД: " + e.getMessage());
        }
    }

    @Override
    public synchronized void remove(int index) {
        checkIndex(index);
        long id = ids.get(index);

        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "DELETE FROM bookings WHERE id = ?"
             )) {

            ps.setLong(1, id);
            ps.executeUpdate();

            cache.remove(index);
            ids.remove(index);

        } catch (SQLException e) {
            throw new BookingException("Ошибка удаления из БД: " + e.getMessage());
        }
    }

    @Override
    public synchronized void clear() {
        try (Connection conn = openConnection();
             Statement st = conn.createStatement()) {

            st.executeUpdate("DELETE FROM bookings");
            cache.clear();
            ids.clear();

        } catch (SQLException e) {
            throw new BookingException("Ошибка очистки БД: " + e.getMessage());
        }
    }
}
