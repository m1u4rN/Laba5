package hotel.model;

public enum BookingType {
    STANDARD("Стандартный"),
    VIP("VIP / льготный");

    private final String title;

    BookingType(String title) {
        this.title = title;
    }

    @Override
    public String toString() {
        return title;
    }
}
