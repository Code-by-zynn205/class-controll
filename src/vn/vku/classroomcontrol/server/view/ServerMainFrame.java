package vn.vku.classroomcontrol.server.view;

import vn.vku.classroomcontrol.server.ai.GeminiQuizService;
import vn.vku.classroomcontrol.server.controller.ServerController;

import javax.swing.*;
import java.awt.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

public class ServerMainFrame extends JFrame {

    private final ServerController controller;

    private JLabel lblAllowedInfo;
    private JLabel lblLoginInfo;

    private boolean loggedIn = false;
    private Runnable onLogout;

    private String teacherName = "Teacher";

    // Buttons
    private JButton btnManage;
    private JButton btnImport;
    private JButton btnLockAll;
    private JButton btnUnlockAll;
    private JButton btnSendAll;
    private JButton btnGenQuiz;
    private JButton btnBrowseQuizzes;
    private JButton btnLogout;

    public ServerMainFrame(ServerController controller) {
        super("Classroom Control - Server");
        this.controller = controller;
        initUI();
        setLoggedIn(false);
    }

    public void setOnLogout(Runnable onLogout) {
        this.onLogout = onLogout;
    }

    public void setTeacherName(String name) {
        if (name != null && !name.isBlank()) this.teacherName = name.trim();
    }

    public void setLoggedIn(boolean value) {
        this.loggedIn = value;
        boolean enable = loggedIn;

        if (btnManage != null) btnManage.setEnabled(enable);
        if (btnImport != null) btnImport.setEnabled(enable);
        if (btnLockAll != null) btnLockAll.setEnabled(enable);
        if (btnUnlockAll != null) btnUnlockAll.setEnabled(enable);
        if (btnSendAll != null) btnSendAll.setEnabled(enable);
        if (btnGenQuiz != null) btnGenQuiz.setEnabled(enable);
        if (btnBrowseQuizzes != null) btnBrowseQuizzes.setEnabled(enable);
        if (btnLogout != null) btnLogout.setEnabled(enable);

        if (lblLoginInfo != null) {
            lblLoginInfo.setText(enable ? ("Teacher: ✅ " + teacherName) : "Teacher: 🔒 Locked (login required)");
        }

        setTitle(enable ? ("Classroom Control - Server (" + teacherName + ")") : "Classroom Control - Server (LOCKED)");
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

        // TOP BAR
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

        // CENTER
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

        // CARDS (2x4 = 8 ô)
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
                    String msg = JOptionPane.showInputDialog(this, "Nhập nội dung tin nhắn:", "Gửi tin nhắn");
                    if (msg != null && !msg.trim().isEmpty()) {
                        try { controller.sendMessageToAll(msg.trim()); }
                        catch (Exception ex) { ex.printStackTrace(); showError("Không thể gửi tin nhắn"); }
                    }
                },
                b -> btnSendAll = b
        );

        JPanel cardGenQuiz = createActionCard(
                "Tạo đề thi (AI)",
                "Chọn file bài học (.txt) → AI tạo 20 câu JSON.",
                cardBg,
                () -> {
                    if (!loggedIn) { showError("Bạn phải đăng nhập giáo viên trước!"); return; }
                    generateQuizByAI();
                },
                b -> btnGenQuiz = b
        );

        // ✅ SỬA Ở ĐÂY: mở QuizBrowserDialog có callback gửi đề
        JPanel cardBrowseQuiz = createActionCard(
                "Xem các đề đã tạo",
                "Xem danh sách đề và hiển thị dạng trắc nghiệm + nút THI.",
                cardBg,
                () -> {
                    if (!loggedIn) { showError("Bạn phải đăng nhập giáo viên trước!"); return; }

                    QuizBrowserDialog dlg = new QuizBrowserDialog(
                            this,
                            Paths.get("generated_quizzes"),
                            quizJson -> {
                                try {
                                    controller.sendExamToAll(quizJson); // ✅ bạn phải có method này
                                    JOptionPane.showMessageDialog(
                                            this,
                                            "✅ Đã gửi đề thi đến tất cả client!",
                                            "OK",
                                            JOptionPane.INFORMATION_MESSAGE
                                    );
                                } catch (Exception ex) {
                                    ex.printStackTrace();
                                    showError("Không thể gửi đề thi: " + ex.getMessage());
                                }
                            }
                    );
                    dlg.setVisible(true);
                },
                b -> btnBrowseQuizzes = b
        );

        JPanel cardLogout = createActionCard(
                "Logout",
                "Đăng xuất và quay lại màn hình login.",
                cardBg,
                this::doLogout,
                b -> btnLogout = b
        );

        cardsPanel.add(cardManage);
        cardsPanel.add(cardImport);
        cardsPanel.add(cardLock);
        cardsPanel.add(cardUnlock);
        cardsPanel.add(cardMsg);
        cardsPanel.add(cardGenQuiz);
        cardsPanel.add(cardBrowseQuiz);
        cardsPanel.add(cardLogout);

        centerPanel.add(cardsPanel, BorderLayout.CENTER);
        root.add(centerPanel, BorderLayout.CENTER);

        refreshAllowedInfoSafe();
    }

    // ===== AI QUIZ =====
    private void generateQuizByAI() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Chọn file bài học (.txt)");
        int r = fc.showOpenDialog(this);
        if (r != JFileChooser.APPROVE_OPTION) return;

        Path lessonFile = fc.getSelectedFile().toPath();

        SwingWorker<Path, Void> worker = new SwingWorker<>() {
            @Override
            protected Path doInBackground() throws Exception {
                setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

                String lessonText = Files.readString(lessonFile, StandardCharsets.UTF_8);
                String quizJson = GeminiQuizService.generateQuizJson(lessonText);

                Path outDir = Paths.get("generated_quizzes");
                Files.createDirectories(outDir);

                String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
                Path outFile = outDir.resolve("quiz_" + ts + ".json");

                Files.writeString(outFile, quizJson, StandardCharsets.UTF_8);
                return outFile;
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    Path out = get();
                    JOptionPane.showMessageDialog(
                            ServerMainFrame.this,
                            "✅ Tạo đề thi thành công!\n" +
                                    "File: " + out.toAbsolutePath(),
                            "OK",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                } catch (Exception ex) {
                    ex.printStackTrace();
                    showError("Tạo đề thi thất bại: " + ex.getMessage());
                }
            }
        };

        worker.execute();
    }

    // ===== LOGOUT =====
    private void doLogout() {
        if (!loggedIn) return;

        int c = JOptionPane.showConfirmDialog(this, "Bạn muốn đăng xuất?", "Logout", JOptionPane.YES_NO_OPTION);
        if (c != JOptionPane.YES_OPTION) return;

        setLoggedIn(false);

        if (onLogout != null) onLogout.run();
        else dispose();
    }

    // ===== IMPORT IDS =====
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
                    "✅ Import danh sách ID thành công!\nFile: " + file.getFileName() + "\nSố lượng: " + count,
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

    // ===== UI helpers =====
    private JPanel createCard(String title, String desc, Color bg) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(bg);
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setForeground(Color.WHITE);
        lblTitle.setFont(lblTitle.getFont().deriveFont(Font.BOLD, 16f));

        JLabel lblDesc = new JLabel("<html><body style='width: 190px'>" + desc + "</body></html>");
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
