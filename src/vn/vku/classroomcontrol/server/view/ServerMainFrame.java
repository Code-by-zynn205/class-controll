package vn.vku.classroomcontrol.server.view;

import vn.vku.classroomcontrol.server.controller.ServerController;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;
import java.util.function.Consumer;

public class ServerMainFrame extends JFrame {

    private final ServerController controller;

    // UI status
    private JLabel lblAllowedInfo;
    private JLabel lblLoginInfo;

    // ✅ Login state
    private boolean loggedIn = false;

    // ✅ callback logout để quay lại Login Frame
    private Runnable onLogout;

    // ✅ giữ reference các nút để enable/disable
    private JButton btnManage;
    private JButton btnImport;
    private JButton btnLockAll;
    private JButton btnUnlockAll;
    private JButton btnSendAll;
    private JButton btnLogin;
    private JButton btnLogout;

    public ServerMainFrame(ServerController controller) {
        super("Classroom Control - Server");
        this.controller = controller;
        initUI();

        // ✅ mặc định: CHƯA login => khóa chức năng
        setLoggedIn(false);
    }

    // ✅ TeacherLoginFrame sẽ set callback này
    public void setOnLogout(Runnable onLogout) {
        this.onLogout = onLogout;
    }

    /** ✅ Gọi hàm này sau khi login success / logout */
    public void setLoggedIn(boolean value) {
        this.loggedIn = value;

        boolean enable = loggedIn;

        if (btnManage != null) btnManage.setEnabled(enable);
        if (btnImport != null) btnImport.setEnabled(enable);
        if (btnLockAll != null) btnLockAll.setEnabled(enable);
        if (btnUnlockAll != null) btnUnlockAll.setEnabled(enable);
        if (btnSendAll != null) btnSendAll.setEnabled(enable);

        if (btnLogin != null) btnLogin.setEnabled(!enable);
        if (btnLogout != null) btnLogout.setEnabled(enable);

        if (lblLoginInfo != null) {
            lblLoginInfo.setText(enable ? "Teacher: ✅ Logged in" : "Teacher: 🔒 Locked (login required)");
        }

        setTitle(enable ? "Classroom Control - Server (Teacher)" : "Classroom Control - Server (LOCKED)");
    }

    private void initUI() {
        setSize(980, 520);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        Color bg = new Color(18, 18, 18);
        Color topBarBg = new Color(30, 30, 30);
        Color cardBg = new Color(45, 45, 45);
        Color accentRed = new Color(220, 53, 69);
        Color accentGreen = new Color(40, 200, 120);
        Color accentBlue = new Color(120, 170, 255);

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

        lblAllowedInfo = new JLabel("Allowed IDs: (chưa import)");
        lblAllowedInfo.setForeground(accentGreen);
        lblAllowedInfo.setFont(lblAllowedInfo.getFont().deriveFont(Font.PLAIN, 12f));

        lblLoginInfo = new JLabel("Teacher: 🔒 Locked (login required)");
        lblLoginInfo.setForeground(accentBlue);
        lblLoginInfo.setFont(lblLoginInfo.getFont().deriveFont(Font.PLAIN, 12f));

        JPanel leftTop = new JPanel(new GridLayout(4, 1));
        leftTop.setOpaque(false);
        leftTop.add(title);
        leftTop.add(status);
        leftTop.add(lblAllowedInfo);
        leftTop.add(lblLoginInfo);

        topBar.add(leftTop, BorderLayout.WEST);
        root.add(topBar, BorderLayout.NORTH);

        // ===== CENTER =====
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBackground(bg);

        JLabel lblYourAddress = new JLabel("Your Address");
        lblYourAddress.setHorizontalAlignment(SwingConstants.CENTER);
        lblYourAddress.setForeground(new Color(200, 200, 200));
        lblYourAddress.setFont(lblYourAddress.getFont().deriveFont(Font.PLAIN, 20f));

        JLabel lblAddressValue = new JLabel("123 456 789");
        lblAddressValue.setHorizontalAlignment(SwingConstants.CENTER);
        lblAddressValue.setForeground(accentRed);
        lblAddressValue.setFont(lblAddressValue.getFont().deriveFont(Font.BOLD, 40f));

        JPanel addressPanel = new JPanel(new GridLayout(2, 1, 0, 5));
        addressPanel.setOpaque(false);
        addressPanel.setBorder(BorderFactory.createEmptyBorder(20, 0, 15, 0));
        addressPanel.add(lblYourAddress);
        addressPanel.add(lblAddressValue);

        centerPanel.add(addressPanel, BorderLayout.NORTH);

        // ===== CARDS =====
        JPanel cardsPanel = new JPanel(new GridLayout(2, 4, 15, 15));
        cardsPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 20, 20));
        cardsPanel.setBackground(bg);

        JPanel cardManage = createActionCard(
                "Manage Clients",
                "Xem danh sách máy sinh viên đang kết nối.",
                cardBg,
                () -> {
                    if (!loggedIn) { showError("Bạn phải đăng nhập giáo viên trước!"); return; }
                    try {
                        this.setVisible(false);
                        ManageClientsFrame frame = new ManageClientsFrame(this, controller);
                        frame.setVisible(true);
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        showError("Không thể mở màn hình Manage Clients");
                    }
                },
                b -> btnManage = b
        );

        JPanel cardImport = createActionCard(
                "Import IDs",
                "Chọn file chứa danh sách ID sinh viên (txt/csv).",
                cardBg,
                () -> {
                    if (!loggedIn) { showError("Bạn phải đăng nhập giáo viên trước!"); return; }
                    importAllowedIds();
                },
                b -> btnImport = b
        );

        JPanel cardLock = createActionCard(
                "LOCK ALL",
                "Khóa tất cả máy sinh viên.",
                cardBg,
                () -> {
                    if (!loggedIn) { showError("Bạn phải đăng nhập giáo viên trước!"); return; }
                    try { controller.lockAll(); }
                    catch (Exception ex) { ex.printStackTrace(); showError("Không thể LOCK ALL"); }
                },
                b -> btnLockAll = b
        );

        JPanel cardUnlock = createActionCard(
                "UNLOCK ALL",
                "Mở khóa tất cả máy sinh viên.",
                cardBg,
                () -> {
                    if (!loggedIn) { showError("Bạn phải đăng nhập giáo viên trước!"); return; }
                    try { controller.unlockAll(); }
                    catch (Exception ex) { ex.printStackTrace(); showError("Không thể UNLOCK ALL"); }
                },
                b -> btnUnlockAll = b
        );

        JPanel cardMsg = createActionCard(
                "Send Message",
                "Gửi thông báo đến tất cả máy sinh viên.",
                cardBg,
                () -> {
                    if (!loggedIn) { showError("Bạn phải đăng nhập giáo viên trước!"); return; }

                    String msg = JOptionPane.showInputDialog(
                            this, "Nhập nội dung tin nhắn:", "Gửi tin nhắn"
                    );
                    if (msg != null && !msg.trim().isEmpty()) {
                        try { controller.sendMessageToAll(msg.trim()); }
                        catch (Exception ex) { ex.printStackTrace(); showError("Không thể gửi tin nhắn"); }
                    }
                },
                b -> btnSendAll = b
        );

        JPanel cardLogin = createActionCard(
                "Login",
                "Đăng nhập giáo viên để mở khóa chức năng.",
                cardBg,
                this::showTeacherLoginDialog,
                b -> btnLogin = b
        );

        JPanel cardLogout = createActionCard(
                "Logout",
                "Đăng xuất (khóa lại toàn bộ chức năng).",
                cardBg,
                this::doLogout,
                b -> btnLogout = b
        );

        cardsPanel.add(cardManage);
        cardsPanel.add(cardImport);
        cardsPanel.add(cardLock);
        cardsPanel.add(cardUnlock);
        cardsPanel.add(cardMsg);
        cardsPanel.add(cardLogin);
        cardsPanel.add(cardLogout);
        cardsPanel.add(createEmptyCard(bg)); // filler

        centerPanel.add(cardsPanel, BorderLayout.CENTER);
        root.add(centerPanel, BorderLayout.CENTER);

        refreshAllowedInfoSafe();
    }

    private JPanel createEmptyCard(Color bg) {
        JPanel p = new JPanel();
        p.setOpaque(true);
        p.setBackground(bg);
        return p;
    }

    // ================= LOGIN / LOGOUT =================

    private void showTeacherLoginDialog() {
        final String USER = "teacher";
        final String PASS = "123";

        JTextField tfUser = new JTextField();
        JPasswordField tfPass = new JPasswordField();

        JPanel p = new JPanel(new GridLayout(2, 2, 8, 8));
        p.add(new JLabel("Tài khoản:"));
        p.add(tfUser);
        p.add(new JLabel("Mật khẩu:"));
        p.add(tfPass);

        int r = JOptionPane.showConfirmDialog(
                this, p, "Teacher Login",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (r != JOptionPane.OK_OPTION) return;

        String u = tfUser.getText().trim();
        String pw = new String(tfPass.getPassword());

        if (USER.equals(u) && PASS.equals(pw)) {
            setLoggedIn(true);
            JOptionPane.showMessageDialog(this, "✅ Login thành công!", "OK", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "❌ Sai tài khoản hoặc mật khẩu!", "Fail", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void doLogout() {
        if (!loggedIn) return;

        int c = JOptionPane.showConfirmDialog(
                this,
                "Bạn muốn đăng xuất?",
                "Logout",
                JOptionPane.YES_NO_OPTION
        );
        if (c != JOptionPane.YES_OPTION) return;

        setLoggedIn(false);

        // ✅ gọi callback để quay lại TeacherLoginFrame
        if (onLogout != null) onLogout.run();
    }

    // ================= IMPORT IDS =================

    private void importAllowedIds() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Chọn file danh sách ID sinh viên (.txt/.csv)");

        int r = fc.showOpenDialog(this);
        if (r != JFileChooser.APPROVE_OPTION) return;

        try {
            Path file = fc.getSelectedFile().toPath();
            int count = controller.loadAllowedIdsFromFile(file);

            lblAllowedInfo.setText("Allowed IDs: ✅ " + count + " ID");

            JOptionPane.showMessageDialog(
                    this,
                    "✅ Import danh sách ID thành công!\n" +
                            "File: " + file.getFileName() + "\n" +
                            "Số lượng: " + count,
                    "OK",
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (Exception ex) {
            ex.printStackTrace();
            showError("Import thất bại: " + ex.getMessage());
        }
    }

    private void refreshAllowedInfoSafe() {
        try {
            int count = controller.getAllowedCount();
            if (count <= 0) lblAllowedInfo.setText("Allowed IDs: (chưa import)");
            else lblAllowedInfo.setText("Allowed IDs: ✅ " + count + " ID");
        } catch (Exception ignored) { }
    }

    // ================= UI HELPERS =================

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

    private JPanel createActionCard(String title, String desc, Color bg, Runnable action, Consumer<JButton> buttonOut) {
        JPanel panel = createCard(title, desc, bg);

        JButton btn = new JButton(title);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> action.run());

        if (buttonOut != null) buttonOut.accept(btn);

        panel.add(btn, BorderLayout.SOUTH);
        return panel;
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
