package vn.vku.classroomcontrol.client;

import javax.swing.*;
import java.awt.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;

public class ClientMainFrame extends JFrame implements ClientController.ClientUI {

    private ClientController controller;

    // ===== UI =====
    private JLabel statusLabel = new JLabel("Chưa kết nối");
    private JLabel titleLabel;

    private final LockScreenPanel lockPanel = new LockScreenPanel();

    // Card pages
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel content = new JPanel(cardLayout);

    private static final String PAGE_HOME = "HOME";
    private static final String PAGE_MSG  = "MSG";
    private static final String PAGE_EXAM = "EXAM";

    // ===== Messages UI =====
    private ChatBubblePanel chatPanel;
    private JTextField msgInput;
    private JButton btnSend;

    // ===== Top buttons (để enable/disable) =====
    private JButton btnHome, btnMessages, btnExam, btnConnect, btnLogout;

    // ===== Local history file =====
    private final Path LOG_DIR = Paths.get("client_logs");
    private Path logFile;

    private String currentClientId = null;
    private String currentStudentName = null;

    private final Color BG = new Color(18, 18, 18);
    private final Color TOP = new Color(28, 28, 28);

    private final Color WHITE_BG = Color.WHITE;
    private final Color BLACK = new Color(25, 25, 25);

    // ===== State =====
    private boolean isOnMessagesPage = false;
    private boolean isLoadingHistory = false;

    private volatile boolean isConnected = false;

    public ClientMainFrame() {
        super("Classroom - Client");
        initUI();
    }

    public void attachController(ClientController controller) {
        this.controller = controller;
    }

    private void initUI() {
        setSize(980, 560);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG);
        setContentPane(root);

        // ===== TOP BAR =====
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(TOP);
        topBar.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        titleLabel = new JLabel("Classroom – Chưa đăng nhập");
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));

        statusLabel.setForeground(new Color(180, 180, 180));
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JPanel topLeft = new JPanel(new GridLayout(2, 1));
        topLeft.setOpaque(false);
        topLeft.add(titleLabel);
        topLeft.add(statusLabel);

        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        topRight.setOpaque(false);

        //  giữ reference để setEnabled
        btnHome     = createTopButton("Home");
        btnMessages = createTopButton("Tin nhắn");
        btnExam     = createTopButton("Làm bài thi");
        btnConnect  = createTopButton("Connect");
        btnLogout   = createTopButton("Đăng xuất");

        //  chặn thao tác nếu chưa connect
        btnHome.addActionListener(e -> {
            if (!isConnected) { showNeedConnect(); return; }
            showHome();
        });

        btnMessages.addActionListener(e -> {
            if (!isConnected) { showNeedConnect(); return; }
            openMessagesPage();
            reloadHistory();
        });

        btnExam.addActionListener(e -> {
            if (!isConnected) { showNeedConnect(); return; }
            showExam();
        });

        btnConnect.addActionListener(e -> showConnectDialog());

        btnLogout.addActionListener(e -> {
            if (!isConnected) { showNeedConnect(); return; }
            doLogout();
        });

        topRight.add(btnHome);
        topRight.add(btnMessages);
        topRight.add(btnExam);
        topRight.add(btnConnect);
        topRight.add(btnLogout);

        topBar.add(topLeft, BorderLayout.WEST);
        topBar.add(topRight, BorderLayout.EAST);

        root.add(topBar, BorderLayout.NORTH);

        // ===== CONTENT =====
        content.setBackground(BG);
        content.add(createHomePageEmpty(), PAGE_HOME);
        content.add(createMessagesPageMessenger(), PAGE_MSG);
        content.add(createExamPageWhite(), PAGE_EXAM);
        root.add(content, BorderLayout.CENTER);

        // ===== LOCK OVERLAY =====
        setGlassPane(lockPanel);
        lockPanel.setVisible(false);

        showHome();

        // ✅ start: chưa connect => khóa UI
        setUiConnected(false);
    }

    // ===================== PAGES =====================

    private JPanel createHomePageEmpty() {
        JPanel home = new JPanel(new BorderLayout());
        home.setBackground(BG);
        return home;
    }

    private JPanel createMessagesPageMessenger() {
        JPanel page = new JPanel(new BorderLayout(10, 10));
        page.setBackground(WHITE_BG);
        page.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel header = new JLabel("Tin nhắn với giáo viên");
        header.setForeground(BLACK);
        header.setFont(new Font("Segoe UI", Font.BOLD, 16));
        page.add(header, BorderLayout.NORTH);

        chatPanel = new ChatBubblePanel();
        page.add(chatPanel, BorderLayout.CENTER);

        JPanel inputPanel = new JPanel(new BorderLayout(10, 0));
        inputPanel.setBackground(WHITE_BG);
        inputPanel.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

        msgInput = new JTextField();
        msgInput.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        btnSend = new JButton("Gửi");
        btnSend.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnSend.setFocusPainted(false);
        btnSend.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        btnSend.addActionListener(e -> {
            if (!isConnected) { showNeedConnect(); return; }
            sendMessageToTeacher();
        });
        msgInput.addActionListener(e -> {
            if (!isConnected) { showNeedConnect(); return; }
            sendMessageToTeacher();
        });

        inputPanel.add(msgInput, BorderLayout.CENTER);
        inputPanel.add(btnSend, BorderLayout.EAST);

        page.add(inputPanel, BorderLayout.SOUTH);
        return page;
    }

    private JPanel createExamPageWhite() {
        JPanel page = new JPanel(new BorderLayout(12, 12));
        page.setBackground(WHITE_BG);
        page.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JLabel header = new JLabel("Làm bài thi");
        header.setForeground(BLACK);
        header.setFont(new Font("Segoe UI", Font.BOLD, 18));
        page.add(header, BorderLayout.NORTH);

        JTextArea info = new JTextArea();
        info.setEditable(false);
        info.setLineWrap(true);
        info.setWrapStyleWord(true);
        info.setBackground(new Color(245, 245, 245));
        info.setForeground(BLACK);
        info.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        info.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        info.setText(
                "• Nhấn 'Bắt đầu' để vào chế độ làm bài.\n" +
                "• Khi đang làm bài, giáo viên có thể khóa/mở khóa.\n" +
                "• Sau khi xong, nhấn 'Nộp bài'.\n\n" +
                "⚠ UI demo. Có thể nối đề thi + timer + nộp bài sau."
        );

        JScrollPane sp = new JScrollPane(info);
        sp.setBorder(BorderFactory.createLineBorder(new Color(220, 220, 220)));
        page.add(sp, BorderLayout.CENTER);

        return page;
    }

    // ===================== UI HELPERS =====================

    private JButton createTopButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private void showNeedConnect() {
        JOptionPane.showMessageDialog(
                this,
                "Bạn cần Connect thành công trước khi sử dụng chức năng này.",
                "Chưa kết nối",
                JOptionPane.WARNING_MESSAGE
        );
    }

    private void setUiConnected(boolean connected) {
        this.isConnected = connected;

        // chỉ cho bấm Connect khi chưa connect
        if (btnConnect != null) btnConnect.setEnabled(!connected);

        if (btnHome != null) btnHome.setEnabled(connected);
        if (btnMessages != null) btnMessages.setEnabled(connected);
        if (btnExam != null) btnExam.setEnabled(connected);
        if (btnLogout != null) btnLogout.setEnabled(connected);

        // input chat
        if (msgInput != null) msgInput.setEnabled(connected);
        if (btnSend != null) btnSend.setEnabled(connected);

        // Enter không được gửi khi chưa connect
        if (!connected) {
            getRootPane().setDefaultButton(null);
            showHome();
        } else {
            // nếu đang ở trang MSG thì Enter = gửi
            if (isOnMessagesPage && btnSend != null) getRootPane().setDefaultButton(btnSend);
        }
    }

    // ===================== NAV =====================

    private void showHome() {
        isOnMessagesPage = false;
        cardLayout.show(content, PAGE_HOME);
        getRootPane().setDefaultButton(null);
    }

    private void showExam() {
        isOnMessagesPage = false;
        cardLayout.show(content, PAGE_EXAM);
        getRootPane().setDefaultButton(null);
    }

    private void openMessagesPage() {
        isOnMessagesPage = true;
        cardLayout.show(content, PAGE_MSG);

        if (btnSend != null) getRootPane().setDefaultButton(btnSend);
        if (msgInput != null) msgInput.requestFocusInWindow();
    }

    private void reloadHistory() {
        if (isLoadingHistory) return;
        isLoadingHistory = true;
        try {
            if (chatPanel != null) chatPanel.clear();
            if (logFile == null || !Files.exists(logFile)) return;
            loadLocalHistoryToUI();
        } finally {
            isLoadingHistory = false;
        }
    }

    // ===================== CONNECT / LOGOUT =====================

    private void showConnectDialog() {
        JTextField tfId = new JTextField();
        JTextField tfName = new JTextField();

        JPanel p = new JPanel(new GridLayout(2, 2, 8, 8));
        p.add(new JLabel("Client ID:"));
        p.add(tfId);
        p.add(new JLabel("Tên SV:"));
        p.add(tfName);

        int r = JOptionPane.showConfirmDialog(this, p, "Kết nối đến Server", JOptionPane.OK_CANCEL_OPTION);
        if (r == JOptionPane.OK_OPTION) {
            if (controller == null) {
                JOptionPane.showMessageDialog(this, "Controller chưa attach!", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            controller.connect(tfId.getText().trim(), tfName.getText().trim());
        }
    }

    private void doLogout() {
        if (controller != null) controller.disconnect();

        currentClientId = null;
        currentStudentName = null;
        logFile = null;

        statusLabel.setText("Đã đăng xuất");
        titleLabel.setText("Classroom – Chưa đăng nhập");
        setTitle("Classroom - Client");

        setUiConnected(false);
        showHome();
    }

    // ===================== SEND CHAT =====================

    private void sendMessageToTeacher() {
        if (!isConnected) { showNeedConnect(); return; }
        if (msgInput == null) return;

        String text = msgInput.getText().trim();
        if (text.isEmpty()) return;
        if (controller == null) return;

        appendLocal("Bạn", text);
        msgInput.setText("");

        controller.sendMessageToTeacher(text);
    }

    // ===================== LOCAL HISTORY =====================

    private void ensureLogDir() {
        try { Files.createDirectories(LOG_DIR); } catch (Exception ignored) {}
    }

    private void setLogFile(String clientId) {
        ensureLogDir();
        logFile = LOG_DIR.resolve(clientId + ".txt");
    }

    private void appendLocal(String from, String text) {
        if (chatPanel == null) return;

        boolean isMe = from.equals("Bạn") || from.equalsIgnoreCase("CLIENT");
        chatPanel.addMessage(from, text, isMe);

        if (logFile != null) {
            try {
                Files.writeString(
                        logFile,
                        from + "|" + text.replace("\n", "\\n") + "\n",
                        StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.APPEND
                );
            } catch (Exception ignored) {}
        }
    }

    private void loadLocalHistoryToUI() {
        if (chatPanel == null) return;
        if (logFile == null || !Files.exists(logFile)) return;

        try {
            List<String> lines = Files.readAllLines(logFile, StandardCharsets.UTF_8);
            for (String line : lines) {
                String[] p = line.split("\\|", 2);
                if (p.length < 2) continue;

                String from = p[0];
                String text = p[1].replace("\\n", "\n");
                boolean isMe = from.equals("Bạn") || from.equalsIgnoreCase("CLIENT");
                chatPanel.addMessage(from, text, isMe);
            }
        } catch (Exception ignored) {}
    }

    // ===================== ClientUI IMPLEMENT =====================

    @Override public void onLock()   { SwingUtilities.invokeLater(() -> lockPanel.setVisible(true)); }
    @Override public void onUnlock() { SwingUtilities.invokeLater(() -> lockPanel.setVisible(false)); }

    @Override
    public void onConnected() {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText("Đã kết nối");
            setUiConnected(true);
        });
    }

    @Override
    public void onDisconnected() {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText("Mất kết nối");
            setUiConnected(false);
        });
    }

    @Override
    public void onShowPopup(String msg) {
        SwingUtilities.invokeLater(() -> {
            appendLocal("Teacher", msg);
            if (!isOnMessagesPage) statusLabel.setText("Có tin nhắn mới!");
        });
    }

    @Override
    public void onShutdown() {
        SwingUtilities.invokeLater(() -> {
            appendLocal("SYSTEM", "Máy sẽ tắt theo lệnh giáo viên!");
            JOptionPane.showMessageDialog(this, "Máy sẽ tắt!", "Shutdown", JOptionPane.WARNING_MESSAGE);
            System.exit(0);
        });
    }

    @Override
    public void onReceiveChat(String from, String msg) {
        SwingUtilities.invokeLater(() -> {
            appendLocal(from, msg);
            if (!isOnMessagesPage) statusLabel.setText("Có tin nhắn mới từ " + from);
        });
    }

    // ===== UPDATE TITLE =====
    public void updateTitle(String name, String id) {
        SwingUtilities.invokeLater(() -> {
            currentStudentName = name;
            currentClientId = id;
            setLogFile(id);

            setTitle("Classroom – " + name + " – " + id);
            titleLabel.setText("Classroom – " + name + " – " + id);
        });
    }
}
