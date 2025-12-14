package hotel.service;

import hotel.data.BookingRepository;
import hotel.model.Booking;
import hotel.model.BookingType;

import java.util.List;

public class BookingManager {

    private final BookingRepository repository;

    public BookingManager(BookingRepository repository) {
        this.repository = repository;
    }

    /** Текущий список бронирований (зеркало кэша репозитория). */
    public List<Booking> getBookings() {
        return repository.getAll();
    }

    private static String normName(String s) {
        if (s == null) return "";
        return s.trim().replaceAll("\\s+", " ");
    }

    private static String stripSpaces(String s) {
        return normName(s).replace(" ", "");
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    public static void validateName(String name) {
        String n = normName(name);
        if (n.isEmpty()) {
            throw new BookingException("Имя гостя не должно быть пустым");
        }
        if (n.length() > 100) {
            throw new BookingException("Имя гостя слишком длинное (макс. 100 символов)");
        }
        if (!stripSpaces(n).matches("[A-Za-zА-Яа-яЁё\\-]+")) {
            throw new BookingException("Имя гостя: только буквы, пробел и дефис");
        }
    }

    public static void validateNights(int nights) {
        if (nights < 1 || nights > 365) {
            throw new BookingException("Количество ночей должно быть от 1 до 365");
        }
    }

    public static void validatePrice(double price) {
        if (price < 0.01 || price > 100_000.00) {
            throw new BookingException("Цена за ночь должна быть от 0.01 до 100000.00");
        }
    }

    public static void validateDiscount(double d) {
        if (d < 0 || d > 100) {
            throw new BookingException("Скидка должна быть от 0 до 100%");
        }
    }

    private boolean sameBooking(Booking a, Booking b) {
        return normName(a.getGuestName()).equalsIgnoreCase(normName(b.getGuestName()))
                && a.getType() == b.getType()
                && a.getNights() == b.getNights()
                && Double.compare(a.getPricePerNight(), b.getPricePerNight()) == 0
                && Double.compare(a.getDiscountPercent(), b.getDiscountPercent()) == 0;
    }

    public void add(Booking b) {
        if (b == null) {
            throw new BookingException("Бронирование не задано");
        }
        validateName(b.getGuestName());
        validateNights(b.getNights());
        validatePrice(b.getPricePerNight());
        if (b.getType() == BookingType.VIP) {
            validateDiscount(b.getDiscountPercent());
        } else {
            b.setDiscountPercent(0.0);
        }

        List<Booking> all = repository.getAll();
        for (Booking existing : all) {
            if (sameBooking(existing, b)) {
                throw new BookingException("Такое бронирование уже существует");
            }
        }

        b.setPricePerNight(round2(b.getPricePerNight()));
        b.setDiscountPercent(round2(b.getDiscountPercent()));

        repository.add(b);
    }

    public void update(int index, Booking b) {
        List<Booking> all = repository.getAll();
        if (index < 0 || index >= all.size()) {
            throw new BookingException("Неверный индекс");
        }
        if (b == null) {
            throw new BookingException("Бронирование не задано");
        }
        validateName(b.getGuestName());
        validateNights(b.getNights());
        validatePrice(b.getPricePerNight());
        if (b.getType() == BookingType.VIP) {
            validateDiscount(b.getDiscountPercent());
        } else {
            b.setDiscountPercent(0.0);
        }

        for (int i = 0; i < all.size(); i++) {
            if (i == index) continue;
            if (sameBooking(all.get(i), b)) {
                throw new BookingException("Такое бронирование уже существует");
            }
        }

        b.setPricePerNight(round2(b.getPricePerNight()));
        b.setDiscountPercent(round2(b.getDiscountPercent()));

        repository.update(index, b);
    }

    public void remove(int index) {
        List<Booking> all = repository.getAll();
        if (index < 0 || index >= all.size()) {
            throw new BookingException("Неверный индекс");
        }
        repository.remove(index);
    }

    public void clear() {
        repository.clear();
    }

    /** Явно перечитать данные из БД (если нужно). */
    public void reloadFromDb() {
        repository.reloadFromDb();
    }

    public double averageFinalCost() {
        List<Booking> all = repository.getAll();
        if (all.isEmpty()) {
            throw new BookingException("Список пуст, среднее значение не определено");
        }
        double sum = 0.0;
        for (Booking b : all) {
            sum += b.finalCost();
        }
        return round2(sum / all.size());
    }

    public double totalFinalCost() {
        List<Booking> all = repository.getAll();
        double sum = 0.0;
        for (Booking b : all) {
            sum += b.finalCost();
        }
        return round2(sum);
    }

    /**
     * Массовое изменение цены за ночь для всех бронирований.
     */
    public void changeAllPrices(double percent) {
        double factor = 1.0 + percent / 100.0;
        if (factor <= 0.0) {
            throw new BookingException("Процент слишком мал: цена станет ≤ 0");
        }
        if (percent > 1000) {
            throw new BookingException("Процент слишком велик");
        }

        List<Booking> all = repository.getAll();
        for (int i = 0; i < all.size(); i++) {
            Booking b = all.get(i);
            double newPrice = round2(b.getPricePerNight() * factor);
            validatePrice(newPrice);
            b.setPricePerNight(newPrice);
            repository.update(i, b);
        }
    }
}
