package vn.vku.classroomcontrol.client;

import javax.swing.*;
import java.awt.*;

public class ClientMainFrame extends JFrame implements ClientController.ClientUI {

    private ClientController controller;

    private JLabel statusLabel = new JLabel("Chưa kết nối");
    private LockScreenPanel lockPanel = new LockScreenPanel();
    private ChatDialog chatDialog;

    private JLabel titleLabel;

    public ClientMainFrame() {
        super("Classroom - Client");
        initUI();
    }

    public void attachController(ClientController controller) {
        this.controller = controller;
    }

    private void initUI() {

        Color bg = new Color(18, 18, 18);
        Color topBarBg = new Color(30, 30, 30);
        Color cardBg = new Color(45, 45, 45);

        setSize(900, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(bg);
        setContentPane(root);

        // ===== TOP BAR =====
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(topBarBg);
        topBar.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        titleLabel = new JLabel("Classroom – Chưa đăng nhập");
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 18f));

        statusLabel.setForeground(new Color(180, 180, 180));

        JPanel topLeft = new JPanel(new GridLayout(2, 1));
        topLeft.setOpaque(false);
        topLeft.add(titleLabel);
        topLeft.add(statusLabel);

        JButton btnConnect = new JButton("Connect");
        btnConnect.addActionListener(e -> showConnectDialog());

        topBar.add(topLeft, BorderLayout.WEST);
        topBar.add(btnConnect, BorderLayout.EAST);

        root.add(topBar, BorderLayout.NORTH);

        // ===== CENTER =====
        JPanel cards = new JPanel(new GridLayout(1, 3, 20, 0));
        cards.setBackground(bg);
        cards.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        cards.add(createCard("Chat với giáo viên",
                "Trao đổi trực tiếp với giáo viên qua cửa sổ chat.",
                cardBg, this::openChat));

        cards.add(createCard("Thông báo",
                "Xem các thông báo được giáo viên gửi đến.",
                cardBg,
                () -> JOptionPane.showMessageDialog(this,
                        "Không có thông báo mới.", "Thông báo",
                        JOptionPane.INFORMATION_MESSAGE)));

        cards.add(createCard("Tình trạng máy",
                "Hiển thị trạng thái: khóa / mở khóa.",
                cardBg,
                () -> JOptionPane.showMessageDialog(this,
                        lockPanel.isVisible() ? "Đang bị khóa" : "Đang mở",
                        "Status", JOptionPane.INFORMATION_MESSAGE)));

        root.add(cards, BorderLayout.CENTER);

        add(lockPanel);
        lockPanel.setVisible(false);
    }

    private JPanel createCard(String title, String desc, Color bg, Runnable action) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(bg);
        p.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel t = new JLabel(title);
        t.setForeground(Color.WHITE);
        t.setFont(t.getFont().deriveFont(Font.BOLD, 16f));

        JLabel d = new JLabel("<html><body style='width:180px'>" + desc + "</body></html>");
        d.setForeground(new Color(200, 200, 200));

        JButton btn = new JButton(title);
        btn.addActionListener(e -> action.run());

        p.add(t, BorderLayout.NORTH);
        p.add(d, BorderLayout.CENTER);
        p.add(btn, BorderLayout.SOUTH);

        return p;
    }

    private void showConnectDialog() {
        JTextField tfId = new JTextField();
        JTextField tfName = new JTextField();

        JPanel p = new JPanel(new GridLayout(2, 2));
        p.add(new JLabel("Client ID:"));
        p.add(tfId);
        p.add(new JLabel("Tên SV:"));
        p.add(tfName);

        int r = JOptionPane.showConfirmDialog(this, p,
                "Kết nối đến Server", JOptionPane.OK_CANCEL_OPTION);

        if (r == JOptionPane.OK_OPTION) {
            controller.connect(tfId.getText().trim(), tfName.getText().trim());
        }
    }

    private void openChat() {
        if (chatDialog == null)
            chatDialog = new ChatDialog(this, controller);
        chatDialog.setVisible(true);
    }

    // ============ NEW: POPUP CONFIRM LOCK ============
    @Override
    public void onLockRequest() {
        int r = JOptionPane.showConfirmDialog(
                this,
                "Giáo viên muốn khóa màn hình của bạn.\nBạn có đồng ý không?",
                "Yêu cầu khóa",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (r == JOptionPane.OK_OPTION) {
            onLock();
        }
    }

    @Override
    public void onUnlockRequest() {
        int r = JOptionPane.showConfirmDialog(
                this,
                "Giáo viên muốn mở khóa màn hình.\nBạn có đồng ý không?",
                "Yêu cầu mở khóa",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (r == JOptionPane.OK_OPTION) {
            onUnlock();
        }
    }

    // ===== REAL ACTIONS =====
    @Override public void onLock() { lockPanel.setVisible(true); }
    @Override public void onUnlock() { lockPanel.setVisible(false); }

    // ===== POPUP & OTHERS =====
    @Override public void onConnected() { statusLabel.setText("Đã kết nối"); }
    @Override public void onDisconnected() { statusLabel.setText("Mất kết nối"); }

    @Override public void onShowPopup(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Thông báo", JOptionPane.INFORMATION_MESSAGE);
    }

    @Override public void onShutdown() {
        JOptionPane.showMessageDialog(this, "Máy sẽ tắt!", "Shutdown", JOptionPane.WARNING_MESSAGE);
        System.exit(0);
    }

    @Override public void onReceiveChat(String from, String msg) {
        openChat();
        chatDialog.addMessage(from + ": " + msg);
    }

    // ===== UPDATE TITLE =====
    public void updateTitle(String name, String id) {
        setTitle("Classroom – " + name + " – " + id);
        titleLabel.setText("Classroom – " + name + " – " + id);
    }
}
