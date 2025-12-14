package hotel.ui;

import hotel.data.BookingRepository;
import hotel.data.SqliteBookingRepository;
import hotel.io.CsvIO;
import hotel.io.CsvIO.ImportResult;
import hotel.model.Booking;
import hotel.service.BookingException;
import hotel.service.BookingManager;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.io.File;

public class MainFrame extends JFrame {

    // Репозиторий + менеджер теперь работают поверх БД SQLite
    private final BookingRepository repository =
            new SqliteBookingRepository("jdbc:sqlite:hotel.db");

    private final BookingManager manager = new BookingManager(repository);
    private final BookingTableModel model = new BookingTableModel(manager);
    private final JTable table = new JTable(model);

    public MainFrame() {
        super("Система бронирования отеля (SQLite)");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        initUi();
        pack();
    }

    private void initUi() {
        setLayout(new BorderLayout(5, 5));

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowSorter(new TableRowSorter<>(model));

        JScrollPane scroll = new JScrollPane(table);
        add(scroll, BorderLayout.CENTER);

        JToolBar toolbar = new JToolBar();
        toolbar.setFloatable(false);

        JButton btnAdd = new JButton("Добавить");
        JButton btnEdit = new JButton("Изменить");
        JButton btnDelete = new JButton("Удалить");
        JButton btnImport = new JButton("Импорт CSV → БД");
        JButton btnExport = new JButton("Экспорт БД → CSV");
        JButton btnStats = new JButton("Статистика");
        JButton btnChangePrices = new JButton("Изменить цены");

        toolbar.add(btnAdd);
        toolbar.add(btnEdit);
        toolbar.add(btnDelete);
        toolbar.addSeparator();
        toolbar.add(btnImport);
        toolbar.add(btnExport);
        toolbar.addSeparator();
        toolbar.add(btnStats);
        toolbar.add(btnChangePrices);

        add(toolbar, BorderLayout.NORTH);

        btnAdd.addActionListener(e -> onAdd());
        btnEdit.addActionListener(e -> onEdit());
        btnDelete.addActionListener(e -> onDelete());
        btnImport.addActionListener(e -> onImport());
        btnExport.addActionListener(e -> onExport());
        btnStats.addActionListener(e -> onStats());
        btnChangePrices.addActionListener(e -> onChangePrices());
    }

    private int getSelectedModelRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return -1;
        return table.convertRowIndexToModel(viewRow);
    }

    private void onAdd() {
        BookingFormDialog dlg = new BookingFormDialog(this, manager);
        dlg.setVisible(true);
        model.fireAll();
    }

    private void onEdit() {
        int idx = getSelectedModelRow();
        if (idx < 0) {
            JOptionPane.showMessageDialog(this,
                    "Выберите бронирование для редактирования",
                    "Внимание", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Booking b = model.getAt(idx);
        BookingFormDialog dlg = new BookingFormDialog(this, manager, b, idx);
        dlg.setVisible(true);
        model.fireAll();
    }

    private void onDelete() {
        int idx = getSelectedModelRow();
        if (idx < 0) {
            JOptionPane.showMessageDialog(this,
                    "Выберите бронирование для удаления",
                    "Внимание", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int res = JOptionPane.showConfirmDialog(this,
                "Удалить выбранное бронирование?",
                "Подтверждение",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (res == JOptionPane.YES_OPTION) {
            try {
                manager.remove(idx);
                model.fireAll();
            } catch (BookingException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(),
                        "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /** Импорт из CSV в БД через BookingManager (manager.add → репозиторий → SQLite). */
    private void onImport() {
        JFileChooser fc = createFileChooser("Импорт CSV в БД");
        int res = fc.showOpenDialog(this);
        if (res != JFileChooser.APPROVE_OPTION) return;

        File file = fc.getSelectedFile();
        if (file == null) return;

        try {
            ImportResult ir = CsvIO.load(file, manager);
            model.fireAll();
            JOptionPane.showMessageDialog(this,
                    String.format("Импорт завершен.\nДобавлено: %d\nПропущено: %d\nВсего строк: %d",
                            ir.getAdded(), ir.getSkipped(), ir.getTotal()),
                    "Импорт CSV", JOptionPane.INFORMATION_MESSAGE);
        } catch (BookingException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Ошибка импорта", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Экспорт текущего состояния БД в CSV. */
    private void onExport() {
        JFileChooser fc = createFileChooser("Экспорт БД в CSV");
        int res = fc.showSaveDialog(this);
        if (res != JFileChooser.APPROVE_OPTION) return;

        File file = fc.getSelectedFile();
        if (file == null) return;
        file = appendCsvIfMissing(file);

        try {
            CsvIO.save(file, manager.getBookings());
            JOptionPane.showMessageDialog(this,
                    "Экспорт завершен:\n" + file.getAbsolutePath(),
                    "Экспорт CSV", JOptionPane.INFORMATION_MESSAGE);
        } catch (BookingException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Ошибка экспорта", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onStats() {
        try {
            double avg = manager.averageFinalCost();
            double total = manager.totalFinalCost();
            JOptionPane.showMessageDialog(this,
                    String.format("Средняя стоимость бронирования: %.2f руб%n" +
                                    "Общая сумма по всем бронированиям: %.2f руб",
                            avg, total),
                    "Статистика", JOptionPane.INFORMATION_MESSAGE);
        } catch (BookingException ex) {
            JOptionPane.showMessageDialog(this,
                    ex.getMessage(),
                    "Статистика", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void onChangePrices() {
        String s = JOptionPane.showInputDialog(this,
                "Введите процент изменения цены (например, 10 или -15):",
                "Изменение цен", JOptionPane.QUESTION_MESSAGE);
        if (s == null) return;
        s = s.trim().replace(" ", "");
        if (s.isEmpty()) return;
        s = s.replace(',', '.');

        try {
            double percent = Double.parseDouble(s);
            manager.changeAllPrices(percent);
            model.fireAll();
            JOptionPane.showMessageDialog(this,
                    "Цены успешно изменены",
                    "Изменение цен", JOptionPane.INFORMATION_MESSAGE);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Некорректное число: " + ex.getMessage(),
                    "Ошибка", JOptionPane.ERROR_MESSAGE);
        } catch (BookingException ex) {
            JOptionPane.showMessageDialog(this,
                    ex.getMessage(),
                    "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static JFileChooser createFileChooser(String title) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle(title);
        fc.setFileFilter(new FileNameExtensionFilter("CSV файлы", "csv"));
        return fc;
    }

    private static File appendCsvIfMissing(File f) {
        String name = f.getName().toLowerCase();
        if (!name.endsWith(".csv")) {
            return new File(f.getParentFile(), f.getName() + ".csv");
        }
        return f;
    }
}
