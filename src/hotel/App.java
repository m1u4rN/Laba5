package hotel;

import hotel.ui.MainFrame;

import javax.swing.*;
import java.awt.*;

public class App {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}

            MainFrame frame = new MainFrame();
            frame.setMinimumSize(new Dimension(900, 520));
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
