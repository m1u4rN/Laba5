package hotel.ui;

import hotel.model.Booking;
import hotel.model.BookingType;
import hotel.service.BookingException;
import hotel.service.BookingManager;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.ItemEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class BookingFormDialog extends JDialog {

    private final BookingManager manager;
    private final boolean editMode;
    private final Integer editIndex;

    private JTextField tfGuest;
    private JComboBox<BookingType> cbType;
    private JSpinner spNights;
    private JTextField tfPrice;
    private JTextField tfDiscount;
    private JLabel lblFinal;

    // КОНСТРУКТОР ДЛЯ ДОБАВЛЕНИЯ
    public BookingFormDialog(Window owner, BookingManager manager) {
        this(owner, manager, null, null);
    }

    // КОНСТРУКТОР ДЛЯ РЕДАКТИРОВАНИЯ
    public BookingFormDialog(Window owner,
                             BookingManager manager,
                             Booking toEdit,
                             Integer editIndex) {
        super(owner, "", ModalityType.APPLICATION_MODAL);
        this.manager = manager;
        this.editMode = (toEdit != null && editIndex != null);
        this.editIndex = editIndex;

        setTitle(editMode ? "Изменить бронирование" : "Добавить бронирование");
        initUi();
        if (editMode) {
            fillForm(toEdit);
        }
        pack();
        setLocationRelativeTo(owner);
    }

    private void initUi() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 4, 4, 4);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1.0;

        tfGuest = new JTextField(20);
        cbType = new JComboBox<>(BookingType.values());
        spNights = new JSpinner(new SpinnerNumberModel(1, 1, 365, 1));
        tfPrice = new JTextField(10);
        tfDiscount = new JTextField(10);
        lblFinal = new JLabel("0.00");

        int row = 0;

        gc.gridx = 0; gc.gridy = row;
        form.add(new JLabel("Имя гостя:"), gc);
        gc.gridx = 1;
        form.add(tfGuest, gc);
        row++;

        gc.gridx = 0; gc.gridy = row;
        form.add(new JLabel("Тип клиента:"), gc);
        gc.gridx = 1;
        form.add(cbType, gc);
        row++;

        gc.gridx = 0; gc.gridy = row;
        form.add(new JLabel("Количество ночей:"), gc);
        gc.gridx = 1;
        form.add(spNights, gc);
        row++;

        gc.gridx = 0; gc.gridy = row;
        form.add(new JLabel("Цена за ночь, руб:"), gc);
        gc.gridx = 1;
        form.add(tfPrice, gc);
        row++;

        gc.gridx = 0; gc.gridy = row;
        form.add(new JLabel("Скидка, %:"), gc);
        gc.gridx = 1;
        form.add(tfDiscount, gc);
        row++;

        gc.gridx = 0; gc.gridy = row;
        form.add(new JLabel("Итоговая стоимость, руб:"), gc);
        gc.gridx = 1;
        form.add(lblFinal, gc);
        row++;

        panel.add(form, BorderLayout.CENTER);

        JButton btnOk = new JButton("OK");
        JButton btnCancel = new JButton("Отмена");

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(btnOk);
        buttons.add(btnCancel);

        panel.add(buttons, BorderLayout.SOUTH);

        setContentPane(panel);

        // включение/отключение скидки в зависимости от типа клиента
        cbType.addItemListener(e -> {
            if (e.getStateChange() == ItemEvent.SELECTED) {
                BookingType t = (BookingType) cbType.getSelectedItem();
                boolean vip = (t == BookingType.VIP);
                tfDiscount.setEnabled(vip);
                if (!vip) {
                    tfDiscount.setText("0");
                }
                updateFinalLabel();
            }
        });

        spNights.addChangeListener(e -> updateFinalLabel());
        tfPrice.getDocument().addDocumentListener((SimpleDocumentListener) e -> updateFinalLabel());
        tfDiscount.getDocument().addDocumentListener((SimpleDocumentListener) e -> updateFinalLabel());

        btnOk.addActionListener(e -> onOk());
        btnCancel.addActionListener(e -> dispose());

        // ESC — закрыть
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        // Enter — сохранить
        getRootPane().setDefaultButton(btnOk);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                tfGuest.requestFocusInWindow();
            }
        });

        // начальное состояние скидки
        BookingType t = (BookingType) cbType.getSelectedItem();
        boolean vip = (t == BookingType.VIP);
        tfDiscount.setEnabled(vip);
        if (!vip) {
            tfDiscount.setText("0");
        }
    }

    private void fillForm(Booking b) {
        tfGuest.setText(b.getGuestName());
        cbType.setSelectedItem(b.getType());
        spNights.setValue(b.getNights());
        tfPrice.setText(String.valueOf(b.getPricePerNight()));
        tfDiscount.setText(String.valueOf(b.getDiscountPercent()));
        updateFinalLabel();
    }

    private void updateFinalLabel() {
        try {
            String guest = tfGuest.getText();
            BookingType type = (BookingType) cbType.getSelectedItem();
            int nights = (Integer) spNights.getValue();
            double price = parseDouble(tfPrice.getText());
            double disc = parseDouble(tfDiscount.getText());

            Booking temp = new Booking(guest, type, nights, price, disc);
            lblFinal.setText(String.format("%.2f", temp.finalCost()));
        } catch (Exception ex) {
            lblFinal.setText("—");
        }
    }

    private double parseDouble(String s) {
        if (s == null) return 0.0;
        s = s.trim().replace(" ", "");
        if (s.isEmpty()) return 0.0;
        s = s.replace(',', '.');
        return Double.parseDouble(s);
    }

    private void onOk() {
        try {
            String guest = tfGuest.getText();
            BookingType type = (BookingType) cbType.getSelectedItem();
            int nights = (Integer) spNights.getValue();
            double price = parseDouble(tfPrice.getText());
            double disc = parseDouble(tfDiscount.getText());

            Booking b = new Booking(guest, type, nights, price, disc);
            if (editMode && editIndex != null) {
                manager.update(editIndex, b);
            } else {
                manager.add(b);
            }
            dispose();
        } catch (BookingException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Ошибка", JOptionPane.ERROR_MESSAGE);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Некорректное число: " + ex.getMessage(),
                    "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Упрощенный DocumentListener для лямбд.
     */
    @FunctionalInterface
    private interface SimpleDocumentListener extends DocumentListener {
        void update(DocumentEvent e);

        @Override
        default void insertUpdate(DocumentEvent e) { update(e); }

        @Override
        default void removeUpdate(DocumentEvent e) { update(e); }

        @Override
        default void changedUpdate(DocumentEvent e) { update(e); }
    }
}
