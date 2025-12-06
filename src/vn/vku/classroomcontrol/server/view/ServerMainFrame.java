package vn.vku.classroomcontrol.server.view;

import vn.vku.classroomcontrol.server.controller.ServerController;

import javax.swing.*;
import java.awt.*;

public class ServerMainFrame extends JFrame {

    private final ServerController controller;

    public ServerMainFrame(ServerController controller) {
        super("Classroom Control - Server");
        this.controller = controller;

        initUI();
    }

    private void initUI() {
        setSize(900, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        Color bg = new Color(18, 18, 18);
        Color topBarBg = new Color(30, 30, 30);
        Color cardBg = new Color(45, 45, 45);
        Color accentRed = new Color(220, 53, 69);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(bg);
        setContentPane(root);

        // ===== TOP BAR =====
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(topBarBg);
        topBar.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));

        JLabel title = new JLabel("Classroom Control - Server");
        title.setForeground(Color.WHITE);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));

        JLabel status = new JLabel("Server running at: localhost:1099 (ClassroomServer)");
        status.setForeground(new Color(180, 180, 180));

        JPanel leftTop = new JPanel(new GridLayout(2, 1));
        leftTop.setOpaque(false);
        leftTop.add(title);
        leftTop.add(status);

        topBar.add(leftTop, BorderLayout.WEST);
        root.add(topBar, BorderLayout.NORTH);

        // ===== CENTER - Your Address =====
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBackground(bg);

        JLabel lblYourAddress = new JLabel("Your Address");
        lblYourAddress.setHorizontalAlignment(SwingConstants.CENTER);
        lblYourAddress.setForeground(new Color(200, 200, 200));
        lblYourAddress.setFont(lblYourAddress.getFont().deriveFont(Font.PLAIN, 20f));

        JLabel lblAddressValue = new JLabel("123 456 789"); // sau này có thể đổi theo mã lớp/phòng
        lblAddressValue.setHorizontalAlignment(SwingConstants.CENTER);
        lblAddressValue.setForeground(accentRed);
        lblAddressValue.setFont(lblAddressValue.getFont().deriveFont(Font.BOLD, 40f));

        JPanel addressPanel = new JPanel(new GridLayout(2, 1, 0, 5));
        addressPanel.setOpaque(false);
        addressPanel.setBorder(BorderFactory.createEmptyBorder(25, 0, 25, 0));
        addressPanel.add(lblYourAddress);
        addressPanel.add(lblAddressValue);

        centerPanel.add(addressPanel, BorderLayout.NORTH);

        // ===== CARDS CHỨC NĂNG =====
        JPanel cardsPanel = new JPanel(new GridLayout(1, 4, 15, 0));
        cardsPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 20, 20));
        cardsPanel.setBackground(bg);

        // Card 1: LIST ALL
        JPanel cardManage = createCard(
                "Manage Clients",
                "Xem danh sách máy sinh viên đang kết nối.",
                cardBg
        );

        // Card 2: LOCK ALL
        JPanel cardLock = createActionCard(
                "LOCK ALL",
                "Khóa tất cả máy sinh viên.",
                cardBg,
                () -> {
                    try {
                        controller.lockAll();
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        showError("Không thể LOCK ALL");
                    }
                }
        );

        // Card 3: UNLOCK ALL
        JPanel cardUnlock = createActionCard(
                "UNLOCK ALL",
                "Mở khóa tất cả máy sinh viên.",
                cardBg,
                () -> {
                    try {
                        controller.unlockAll();
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        showError("Không thể UNLOCK ALL");
                    }
                }
        );

        // Card 4: SEND MESSAGE
        JPanel cardMsg = createActionCard(
                "Send Message",
                "Gửi thông báo đến tất cả máy sinh viên.",
                cardBg,
                () -> {
                    String msg = JOptionPane.showInputDialog(
                            this,
                            "Nhập nội dung tin nhắn:",
                            "Nộp bài đi em"
                    );
                    if (msg != null && !msg.trim().isEmpty()) {
                        try {
                            controller.sendMessageToAll(msg.trim());
                        } catch (Exception ex) {
                            ex.printStackTrace();
                            showError("Không thể gửi tin nhắn");
                        }
                    }
                }
        );

        cardsPanel.add(cardManage);
        cardsPanel.add(cardLock);
        cardsPanel.add(cardUnlock);
        cardsPanel.add(cardMsg);

        centerPanel.add(cardsPanel, BorderLayout.CENTER);

        root.add(centerPanel, BorderLayout.CENTER);
    }

    private JPanel createCard(String title, String desc, Color bg) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(bg);
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setForeground(Color.WHITE);
        lblTitle.setFont(lblTitle.getFont().deriveFont(Font.BOLD, 16f));

        JLabel lblDesc = new JLabel("<html><body style='width: 180px'>" + desc + "</body></html>");
        lblDesc.setForeground(new Color(200, 200, 200));

        panel.add(lblTitle, BorderLayout.NORTH);
        panel.add(lblDesc, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createActionCard(String title, String desc, Color bg, Runnable action) {
        JPanel panel = createCard(title, desc, bg);
        JButton btn = new JButton(title);
        btn.addActionListener(e -> action.run());
        panel.add(btn, BorderLayout.SOUTH);
        return panel;
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
