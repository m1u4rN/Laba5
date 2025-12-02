package hotel.ui;

import hotel.model.Booking;
import hotel.model.BookingType;
import hotel.service.BookingManager;

import javax.swing.table.AbstractTableModel;

public class BookingTableModel extends AbstractTableModel {

    private final BookingManager manager;

    private final String[] cols = {
            "Гость",
            "Тип клиента",
            "Ночей",
            "Цена, руб/ночь",
            "Скидка, %",
            "Итог, руб"
    };

    public BookingTableModel(BookingManager manager) {
        this.manager = manager;
    }

    @Override
    public int getRowCount() {
        return manager.getBookings().size();
    }

    @Override
    public int getColumnCount() {
        return cols.length;
    }

    @Override
    public String getColumnName(int column) {
        return cols[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return switch (columnIndex) {
            case 0, 1 -> String.class;
            case 2 -> Integer.class;
            case 3, 4, 5 -> Double.class;
            default -> Object.class;
        };
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Booking b = manager.getBookings().get(rowIndex);
        return switch (columnIndex) {
            case 0 -> b.getGuestName();
            case 1 -> b.getType().toString();
            case 2 -> b.getNights();
            case 3 -> b.getPricePerNight();
            case 4 -> b.getType() == BookingType.VIP ? b.getDiscountPercent() : 0.0;
            case 5 -> b.finalCost();
            default -> null;
        };
    }

    public Booking getAt(int modelRow) {
        return manager.getBookings().get(modelRow);
    }

    public void fireAll() {
        fireTableDataChanged();
    }
}
