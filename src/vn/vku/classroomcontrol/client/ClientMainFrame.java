package vn.vku.classroomcontrol.client;

import com.google.gson.*;
import com.google.gson.stream.JsonReader;

import javax.swing.*;
import java.awt.*;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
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

    // ===== Top buttons =====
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

    // ===== EXAM STATE =====
    private volatile String currentExamJson = null;
    private ExamPanel examPanel;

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

        btnHome     = createTopButton("Home");
        btnMessages = createTopButton("Tin nhắn");
        btnExam     = createTopButton("Làm bài thi");
        btnConnect  = createTopButton("Connect");
        btnLogout   = createTopButton("Đăng xuất");

        btnHome.addActionListener(e -> { if (!isConnected) { showNeedConnect(); return; } showHome(); });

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
        content.add(createExamPage(), PAGE_EXAM);
        root.add(content, BorderLayout.CENTER);

        // ===== LOCK OVERLAY =====
        setGlassPane(lockPanel);
        lockPanel.setVisible(false);

        showHome();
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

        btnSend.addActionListener(e -> { if (!isConnected) { showNeedConnect(); return; } sendMessageToTeacher(); });
        msgInput.addActionListener(e -> { if (!isConnected) { showNeedConnect(); return; } sendMessageToTeacher(); });

        inputPanel.add(msgInput, BorderLayout.CENTER);
        inputPanel.add(btnSend, BorderLayout.EAST);

        page.add(inputPanel, BorderLayout.SOUTH);
        return page;
    }

    // ✅ NEW EXAM PAGE (làm bài thật)
    private JPanel createExamPage() {
        JPanel page = new JPanel(new BorderLayout(12, 12));
        page.setBackground(WHITE_BG);
        page.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JLabel header = new JLabel("Làm bài thi");
        header.setForeground(BLACK);
        header.setFont(new Font("Segoe UI", Font.BOLD, 18));
        page.add(header, BorderLayout.NORTH);

        examPanel = new ExamPanel();
        page.add(examPanel, BorderLayout.CENTER);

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

        if (btnConnect != null) btnConnect.setEnabled(!connected);
        if (btnHome != null) btnHome.setEnabled(connected);
        if (btnMessages != null) btnMessages.setEnabled(connected);
        if (btnExam != null) btnExam.setEnabled(connected);
        if (btnLogout != null) btnLogout.setEnabled(connected);

        if (msgInput != null) msgInput.setEnabled(connected);
        if (btnSend != null) btnSend.setEnabled(connected);

        if (!connected) {
            getRootPane().setDefaultButton(null);
            showHome();
        } else {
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

        // nếu chưa có đề
        if (examPanel != null) examPanel.showNoExam();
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

        currentExamJson = null;
        if (examPanel != null) examPanel.showNoExam();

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

    // ✅ NEW: nhận đề thi -> chuyển trang EXAM + render
    @Override
    public void onReceiveExam(String quizJson) {
        SwingUtilities.invokeLater(() -> {
            currentExamJson = quizJson;
            statusLabel.setText("📄 Đã nhận đề thi!");
            cardLayout.show(content, PAGE_EXAM);

            if (examPanel != null) {
                examPanel.loadExam(quizJson);
            }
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
    

    // ===================== EXAM PANEL =====================

    private class ExamPanel extends JPanel {
        private final JLabel lblInfo = new JLabel();
        private final JPanel questionsWrap = new JPanel();
        private final JScrollPane scroll;
        private final JButton btnSubmit = new JButton("Nộp bài");

        private QuizData quiz;
        private final List<ButtonGroup> groups = new ArrayList<>();

        ExamPanel() {
            super(new BorderLayout(10, 10));
            setBackground(WHITE_BG);

            lblInfo.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            lblInfo.setForeground(BLACK);

            questionsWrap.setLayout(new BoxLayout(questionsWrap, BoxLayout.Y_AXIS));
            questionsWrap.setBackground(WHITE_BG);

            scroll = new JScrollPane(questionsWrap);
            scroll.setBorder(BorderFactory.createLineBorder(new Color(220, 220, 220)));

            btnSubmit.setFont(new Font("Segoe UI", Font.BOLD, 13));
            btnSubmit.addActionListener(e -> submit());

            JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            bottom.setBackground(WHITE_BG);
            bottom.add(btnSubmit);

            add(lblInfo, BorderLayout.NORTH);
            add(scroll, BorderLayout.CENTER);
            add(bottom, BorderLayout.SOUTH);

            showNoExam();
        }

        void showNoExam() {
            lblInfo.setText("Chưa có đề thi. Chờ giáo viên gửi đề...");
            questionsWrap.removeAll();
            questionsWrap.add(new JLabel(" "));
            btnSubmit.setEnabled(false);
            revalidate();
            repaint();
        }

        void loadExam(String raw) {
            try {
                this.quiz = QuizParser.parseFlexible(raw);
                renderQuiz();
                btnSubmit.setEnabled(true);
            } catch (Exception ex) {
                lblInfo.setText("Không thể mở đề: " + ex.getMessage());
                questionsWrap.removeAll();
                btnSubmit.setEnabled(false);
                revalidate();
                repaint();
            }
        }

        private void renderQuiz() {
            groups.clear();
            questionsWrap.removeAll();

            lblInfo.setText("📌 " + (quiz.title == null ? "Đề thi trắc nghiệm" : quiz.title) + " — Số câu: " + quiz.questions.size());

            int i = 1;
            for (Question q : quiz.questions) {
                JPanel block = new JPanel();
                block.setBackground(WHITE_BG);
                block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));
                block.setBorder(BorderFactory.createEmptyBorder(10, 6, 10, 6));

                JLabel qText = new JLabel("<html><b>Câu " + i + ":</b> " + escapeHtml(q.text) + "</html>");
                qText.setFont(new Font("Segoe UI", Font.PLAIN, 14));
                qText.setForeground(BLACK);

                block.add(qText);
                block.add(Box.createVerticalStrut(6));

                ButtonGroup group = new ButtonGroup();
                groups.add(group);

                for (String key : List.of("A", "B", "C", "D")) {
                    String opt = q.options.get(key);
                    if (opt == null) continue;

                    JRadioButton rb = new JRadioButton(key + ". " + opt);
                    rb.setBackground(WHITE_BG);
                    rb.setForeground(BLACK);
                    rb.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                    rb.setActionCommand(key);
                    group.add(rb);
                    block.add(rb);
                }

                questionsWrap.add(block);
                questionsWrap.add(new JSeparator());
                i++;
            }

            revalidate();
            repaint();
            SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(0));
        }

        private void submit() {
            if (quiz == null) return;

            int total = quiz.questions.size();
            int correct = 0;

            for (int i = 0; i < quiz.questions.size(); i++) {
                Question q = quiz.questions.get(i);
                ButtonGroup g = groups.get(i);
                String chosen = (g.getSelection() == null) ? null : g.getSelection().getActionCommand();
                String ans = q.answer;

                if (chosen != null && ans != null && chosen.equalsIgnoreCase(ans.trim())) {
                    correct++;
                }
            }

            JOptionPane.showMessageDialog(
            ClientMainFrame.this,
            "✅ Nộp bài xong!\nĐiểm: " + correct + "/" + total,
            "Kết quả",
            JOptionPane.INFORMATION_MESSAGE
    );

    // ✅ sau khi bấm OK -> về HOME
    SwingUtilities.invokeLater(() -> {
        currentExamJson = null;
        quiz = null;
        groups.clear();
        showHome();
        statusLabel.setText("✅ Đã hoàn thành bài thi");
        if (examPanel != null) examPanel.showNoExam();
    });
}

        private String escapeHtml(String s) {
            if (s == null) return "";
            return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
        }
    }

    // ===================== QUIZ MODEL + PARSER (client) =====================

    private static class QuizData {
        String title;
        List<Question> questions = new ArrayList<>();
    }

    private static class Question {
        String text;
        Map<String, String> options = new LinkedHashMap<>();
        String answer;   // A/B/C/D
        String explain;
    }

    private static class QuizParser {

        static QuizData parseFlexible(String raw) {
            String json = sanitizeJson(raw);

            JsonReader reader = new JsonReader(new StringReader(json));
            reader.setLenient(true);
            JsonElement root = JsonParser.parseReader(reader);

            QuizData quiz = new QuizData();

            if (root.isJsonObject()) {
                JsonObject obj = root.getAsJsonObject();
                quiz.title = firstString(obj, "title", "subject", "topic", "name");

                JsonArray arr = firstArray(obj, "questions", "quiz", "items", "data");
                if (arr != null) {
                    quiz.questions = parseQuestionsArray(arr);
                    if (!quiz.questions.isEmpty()) return quiz;
                }
            }

            if (root.isJsonArray()) {
                quiz.questions = parseQuestionsArray(root.getAsJsonArray());
                return quiz;
            }

            throw new IllegalArgumentException("JSON không đúng format (không thấy questions).");
        }

        private static String sanitizeJson(String s) {
            if (s == null) return "";
            s = s.replace("\uFEFF", "").trim();

            // remove ```json fences
            if (s.startsWith("```")) {
                int firstNewline = s.indexOf('\n');
                if (firstNewline >= 0) s = s.substring(firstNewline + 1);
                int lastFence = s.lastIndexOf("```");
                if (lastFence >= 0) s = s.substring(0, lastFence);
                s = s.trim();
            }

            // cut before first { or [
            int obj = s.indexOf('{');
            int arr = s.indexOf('[');
            int start;
            if (obj >= 0 && arr >= 0) start = Math.min(obj, arr);
            else start = Math.max(obj, arr);
            if (start > 0) s = s.substring(start).trim();

            return s;
        }

        private static List<Question> parseQuestionsArray(JsonArray arr) {
            List<Question> list = new ArrayList<>();
            for (JsonElement el : arr) {
                if (!el.isJsonObject()) continue;
                JsonObject qObj = el.getAsJsonObject();

                Question q = new Question();
                q.text = firstString(qObj, "question", "q", "text", "content");

                Map<String, String> opts = new LinkedHashMap<>();

                JsonArray optArr = firstArray(qObj, "choices", "options", "answers");
                if (optArr != null && optArr.size() >= 2) {
                    opts.put("A", asString(optArr, 0));
                    opts.put("B", asString(optArr, 1));
                    if (optArr.size() > 2) opts.put("C", asString(optArr, 2));
                    if (optArr.size() > 3) opts.put("D", asString(optArr, 3));
                } else {
                    JsonObject optObj = firstObject(qObj, "options", "choices", "answers");
                    if (optObj != null) {
                        putIfPresent(opts, "A", optObj, "A", "a", "0");
                        putIfPresent(opts, "B", optObj, "B", "b", "1");
                        putIfPresent(opts, "C", optObj, "C", "c", "2");
                        putIfPresent(opts, "D", optObj, "D", "d", "3");
                    }
                }

                q.options = opts;

                q.answer = firstString(qObj, "correctAnswer", "answer", "correct", "key");
                if ((q.answer == null || q.answer.isBlank()) && qObj.has("answerIndex") && qObj.get("answerIndex").isJsonPrimitive()) {
                    try {
                        int idx = qObj.get("answerIndex").getAsInt();
                        q.answer = switch (idx) {
                            case 0 -> "A";
                            case 1 -> "B";
                            case 2 -> "C";
                            case 3 -> "D";
                            default -> null;
                        };
                    } catch (Exception ignored) {}
                }

                q.explain = firstString(qObj, "explain", "explanation", "reason");

                if (q.text != null && !q.text.isBlank() && !q.options.isEmpty()) {
                    list.add(q);
                }
            }
            return list;
        }

        private static String asString(JsonArray arr, int idx) {
            if (idx < 0 || idx >= arr.size()) return null;
            JsonElement e = arr.get(idx);
            if (e == null || e.isJsonNull()) return null;
            if (e.isJsonPrimitive()) return e.getAsString();
            return e.toString();
        }

        private static void putIfPresent(Map<String, String> out, String key, JsonObject obj, String... possibleKeys) {
            for (String k : possibleKeys) {
                if (obj.has(k) && obj.get(k) != null && obj.get(k).isJsonPrimitive()) {
                    out.put(key, obj.get(k).getAsString());
                    return;
                }
            }
        }

        private static String firstString(JsonObject obj, String... keys) {
            for (String k : keys) {
                if (obj.has(k) && obj.get(k) != null && obj.get(k).isJsonPrimitive()) {
                    return obj.get(k).getAsString();
                }
            }
            return null;
        }

        private static JsonArray firstArray(JsonObject obj, String... keys) {
            for (String k : keys) {
                if (obj.has(k) && obj.get(k) != null && obj.get(k).isJsonArray()) {
                    return obj.get(k).getAsJsonArray();
                }
            }
            return null;
        }
        

        private static JsonObject firstObject(JsonObject obj, String... keys) {
            for (String k : keys) {
                if (obj.has(k) && obj.get(k) != null && obj.get(k).isJsonObject()) {
                    return obj.get(k).getAsJsonObject();
                }
            }
            return null;
        }
    }
}
