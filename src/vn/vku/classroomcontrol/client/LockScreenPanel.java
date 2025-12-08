package vn.vku.classroomcontrol.client;

import javax.swing.*;
import java.awt.*;

public class LockScreenPanel extends JPanel {

    public LockScreenPanel() {
        setBackground(Color.BLACK);
        setLayout(new GridBagLayout());

        JLabel label = new JLabel("MÀN HÌNH ĐÃ BỊ KHÓA");
        label.setForeground(Color.WHITE);
        label.setFont(new Font("Arial", Font.BOLD, 36));
        add(label);
    }
}
