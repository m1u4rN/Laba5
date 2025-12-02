package hotel.io;

import hotel.model.Booking;
import hotel.model.BookingType;
import hotel.service.BookingException;
import hotel.service.BookingManager;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

public class CsvIO {

    /**
     * Сохранение в CSV (UTF-8 с BOM), разделитель ';'.
     */
    public static void save(File file, List<Booking> items) {
        try (OutputStream os = new FileOutputStream(file);
             OutputStreamWriter osw = new OutputStreamWriter(os, StandardCharsets.UTF_8);
             PrintWriter out = new PrintWriter(osw)) {

            // BOM для корректного открытия в Excel
            os.write(0xEF);
            os.write(0xBB);
            os.write(0xBF);

            // заголовок
            out.println("Гость;Тип;Ночей;ЦенаЗаНочь;СкидкаПроцент");

            for (Booking b : items) {
                String line = String.join(";",
                        escape(b.getGuestName()),
                        b.getType().name(),
                        Integer.toString(b.getNights()),
                        formatDouble(b.getPricePerNight()),
                        formatDouble(b.getDiscountPercent())
                );
                out.println(line);
            }
        } catch (IOException ex) {
            throw new BookingException("Ошибка записи файла: " + ex.getMessage());
        }
    }

    /**
     * Загрузка из CSV.
     */
    public static ImportResult load(File file, BookingManager manager) {
        int added = 0;
        int skipped = 0;
        int total = 0;

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {

            String line;
            boolean first = true;
            while ((line = br.readLine()) != null) {
                total++;
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }

                // пропускаем заголовок
                if (first && looksLikeHeader(line)) {
                    first = false;
                    continue;
                }
                first = false;

                String[] parts = line.split(";");
                if (parts.length < 5) {
                    skipped++;
                    continue;
                }

                try {
                    String guest = unescape(parts[0]);
                    BookingType type = parseType(parts[1]);
                    int nights = Integer.parseInt(parts[2].trim());
                    double price = parseDouble(parts[3]);
                    double disc = parseDouble(parts[4]);

                    Booking b = new Booking(guest, type, nights, price, disc);
                    manager.add(b);
                    added++;
                } catch (Exception ex) {
                    skipped++;
                }
            }
        } catch (IOException ex) {
            throw new BookingException("Ошибка чтения файла: " + ex.getMessage());
        }

        return new ImportResult(added, skipped, total);
    }

    private static boolean looksLikeHeader(String line) {
        String low = line.toLowerCase(Locale.ROOT);
        return low.contains("гость") || low.contains("тип") || low.contains("ноч");
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace(";", ",");
    }

    private static String unescape(String s) {
        return s == null ? "" : s;
    }

    private static String formatDouble(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    private static double parseDouble(String s) {
        if (s == null) return 0.0;
        s = s.trim().replace(" ", "");
        if (s.isEmpty()) return 0.0;
        s = s.replace(',', '.');
        return Double.parseDouble(s);
    }

    private static BookingType parseType(String s) {
        if (s == null) return BookingType.STANDARD;
        String t = s.trim().toUpperCase(Locale.ROOT);
        try {
            return BookingType.valueOf(t);
        } catch (IllegalArgumentException ex) {
            if (t.contains("VIP")) {
                return BookingType.VIP;
            }
            return BookingType.STANDARD;
        }
    }

    /**
     * Результат импорта.
     */
    public static class ImportResult {
        private final int added;
        private final int skipped;
        private final int total;

        public ImportResult(int added, int skipped, int total) {
            this.added = added;
            this.skipped = skipped;
            this.total = total;
        }

        public int getAdded() {
            return added;
        }

        public int getSkipped() {
            return skipped;
        }

        public int getTotal() {
            return total;
        }
    }
}
