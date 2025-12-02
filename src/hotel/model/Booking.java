package hotel.model;

import java.util.Locale;
import java.util.Objects;

public class Booking {
    private String guestName;
    private BookingType type;
    private int nights;
    private double pricePerNight;
    private double discountPercent;

    public Booking(String guestName,
                   BookingType type,
                   int nights,
                   double pricePerNight,
                   double discountPercent) {
        this.guestName = guestName;
        this.type = type;
        this.nights = nights;
        this.pricePerNight = pricePerNight;
        this.discountPercent = discountPercent;
    }

    public String getGuestName() {
        return guestName;
    }

    public void setGuestName(String guestName) {
        this.guestName = guestName;
    }

    public BookingType getType() {
        return type;
    }

    public void setType(BookingType type) {
        this.type = type;
    }

    public int getNights() {
        return nights;
    }

    public void setNights(int nights) {
        this.nights = nights;
    }

    public double getPricePerNight() {
        return pricePerNight;
    }

    public void setPricePerNight(double pricePerNight) {
        this.pricePerNight = pricePerNight;
    }

    public double getDiscountPercent() {
        return discountPercent;
    }

    public void setDiscountPercent(double discountPercent) {
        this.discountPercent = discountPercent;
    }

    /**
     * Итоговая стоимость с учетом скидки.
     */
    public double finalCost() {
        double base = pricePerNight * nights;
        if (type == BookingType.VIP) {
            double k = 1.0 - discountPercent / 100.0;
            if (k < 0) {
                k = 0;
            }
            return base * k;
        }
        return base;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Booking)) return false;
        Booking b = (Booking) o;
        return nights == b.nights
                && Double.compare(pricePerNight, b.pricePerNight) == 0
                && Double.compare(discountPercent, b.discountPercent) == 0
                && normName(guestName).equals(normName(b.guestName))
                && type == b.type;
    }

    @Override
    public int hashCode() {
        return Objects.hash(normName(guestName), type,
                Double.valueOf(pricePerNight),
                Double.valueOf(discountPercent),
                nights);
    }

    private static String normName(String s) {
        if (s == null) return "";
        return s.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
