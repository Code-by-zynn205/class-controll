package vn.vku.classroomcontrol.server.view;

import com.google.gson.*;
import com.google.gson.stream.JsonReader;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.Desktop;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class QuizBrowserDialog extends JDialog {

    private final Path quizzesDir;
    private final Consumer<String> onStartExam; // ✅ callback gửi đề

    private final DefaultListModel<Path> listModel = new DefaultListModel<>();
    private final JList<Path> fileList = new JList<>(listModel);

    private final JTextArea examArea = new JTextArea();
    private final JCheckBox chkShowAnswer = new JCheckBox("Hiện đáp án");

    private QuizData currentQuiz;
    private Path currentFile;

    public QuizBrowserDialog(Window owner, Path quizzesDir, Consumer<String> onStartExam) {
        super(owner, "Xem các đề đã tạo", ModalityType.APPLICATION_MODAL);
        this.quizzesDir = quizzesDir;
        this.onStartExam = onStartExam;

        initUI();
        loadFiles();
    }

    // ===================== UI =====================
    private void initUI() {
        setSize(1000, 650);
        setLocationRelativeTo(getOwner());
        setLayout(new BorderLayout(12, 12));
        ((JComponent) getContentPane()).setBorder(new EmptyBorder(12, 12, 12, 12));

        // LEFT: file list
        fileList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        fileList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                         boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Path p) lbl.setText(p.getFileName().toString());
                return lbl;
            }
        });

        fileList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                Path selected = fileList.getSelectedValue();
                if (selected != null) openAndRender(selected);
            }
        });

        JScrollPane leftScroll = new JScrollPane(fileList);
        leftScroll.setPreferredSize(new Dimension(330, 0));

        JPanel leftPanel = new JPanel(new BorderLayout(8, 8));
        leftPanel.add(new JLabel("Danh sách đề (generated_quizzes)"), BorderLayout.NORTH);
        leftPanel.add(leftScroll, BorderLayout.CENTER);

        // RIGHT: exam preview
        examArea.setEditable(false);
        examArea.setLineWrap(true);
        examArea.setWrapStyleWord(true);
        examArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));

        JScrollPane rightScroll = new JScrollPane(examArea);

        JButton btnReload = new JButton("Reload");
        JButton btnOpenFolder = new JButton("Open folder");
        JButton btnCopyPath = new JButton("Copy file path");
        JButton btnDelete = new JButton("Delete file");
        JButton btnStartExam = new JButton("Thi"); // ✅ NEW

        btnReload.addActionListener(e -> loadFiles());
        btnOpenFolder.addActionListener(e -> openFolder(quizzesDir));
        btnCopyPath.addActionListener(e -> copyCurrentPath());
        btnDelete.addActionListener(e -> deleteCurrentFile());
        btnStartExam.addActionListener(e -> startExam()); // ✅

        chkShowAnswer.addActionListener(e -> rerender());

        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        topRight.add(btnReload);
        topRight.add(btnOpenFolder);
        topRight.add(btnCopyPath);
        topRight.add(btnDelete);
        topRight.add(btnStartExam);
        topRight.add(chkShowAnswer);

        JPanel rightPanel = new JPanel(new BorderLayout(8, 8));
        rightPanel.add(topRight, BorderLayout.NORTH);
        rightPanel.add(rightScroll, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, rightPanel);
        split.setResizeWeight(0.33);

        add(split, BorderLayout.CENTER);

        JButton btnClose = new JButton("Close");
        btnClose.addActionListener(e -> dispose());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(btnClose);
        add(bottom, BorderLayout.SOUTH);
    }

    // ===================== Load files =====================
    private void loadFiles() {
        listModel.clear();
        currentQuiz = null;
        currentFile = null;

        try {
            if (!Files.exists(quizzesDir)) Files.createDirectories(quizzesDir);

            List<Path> files = Files.list(quizzesDir)
                    .filter(p -> p.getFileName().toString().toLowerCase().endsWith(".json"))
                    .sorted(Comparator.comparingLong(this::lastModifiedSafe).reversed())
                    .collect(Collectors.toList());

            for (Path p : files) listModel.addElement(p);

            if (!files.isEmpty()) {
                fileList.setSelectedIndex(0);
            } else {
                examArea.setText("Chưa có đề nào trong thư mục:\n" + quizzesDir.toAbsolutePath());
            }
        } catch (Exception ex) {
            examArea.setText("Không thể load danh sách đề:\n" + ex.getMessage());
        }
    }

    private long lastModifiedSafe(Path p) {
        try { return Files.getLastModifiedTime(p).toMillis(); }
        catch (Exception e) { return 0; }
    }

    // ===================== Open + Render =====================
    private void openAndRender(Path file) {
        currentFile = file;
        try {
            String raw = Files.readString(file, StandardCharsets.UTF_8);
            currentQuiz = QuizParser.parseFlexible(raw);
            rerender();
        } catch (Exception ex) {
            currentQuiz = null;
            examArea.setText("Không thể mở đề: " + file.getFileName() + "\n\n" + ex.getMessage());
        }
    }

    private void rerender() {
        if (currentQuiz == null) {
            examArea.setText("Không có dữ liệu đề.");
            return;
        }
        boolean showAnswer = chkShowAnswer.isSelected();
        examArea.setText(renderExam(currentQuiz, showAnswer));
        examArea.setCaretPosition(0);
    }

    private String renderExam(QuizData quiz, boolean showAnswer) {
        StringBuilder sb = new StringBuilder();

        sb.append("===== ĐỀ THI TRẮC NGHIỆM =====\n");
        if (quiz.title != null && !quiz.title.isBlank()) {
            sb.append("Chủ đề: ").append(quiz.title.trim()).append("\n");
        }
        sb.append("Số câu: ").append(quiz.questions.size()).append("\n");
        if (currentFile != null) {
            sb.append("File: ").append(currentFile.getFileName()).append("\n");
        }
        sb.append("\n");

        int i = 1;
        for (Question q : quiz.questions) {
            sb.append("Câu ").append(i).append(": ").append(nvl(q.text)).append("\n");

            for (String key : List.of("A", "B", "C", "D")) {
                String opt = q.options.get(key);
                if (opt != null && !opt.isBlank()) {
                    sb.append("  ").append(key).append(". ").append(opt.trim()).append("\n");
                }
            }

            if (showAnswer && q.answer != null && !q.answer.isBlank()) {
                sb.append("  → Đáp án: ").append(q.answer.trim()).append("\n");
            }
            if (showAnswer && q.explain != null && !q.explain.isBlank()) {
                sb.append("  Giải thích: ").append(q.explain.trim()).append("\n");
            }

            sb.append("\n");
            i++;
        }

        return sb.toString();
    }

    private String nvl(String s) { return s == null ? "" : s; }

    // ===================== START EXAM (send to clients) =====================
    private void startExam() {
        if (currentFile == null || !Files.exists(currentFile)) {
            JOptionPane.showMessageDialog(this, "Chưa chọn đề!", "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (onStartExam == null) {
            JOptionPane.showMessageDialog(this, "Chưa gắn callback gửi đề!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int c = JOptionPane.showConfirmDialog(
                this,
                "Gửi đề này để thi?\n" + currentFile.getFileName(),
                "Xác nhận",
                JOptionPane.YES_NO_OPTION
        );
        if (c != JOptionPane.YES_OPTION) return;

        try {
            String raw = Files.readString(currentFile, StandardCharsets.UTF_8);
            String cleanJson = QuizParser.sanitizeForSend(raw);
            onStartExam.accept(cleanJson);
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Không thể gửi đề: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ===================== Actions =====================
    private void copyCurrentPath() {
        if (currentFile == null) return;
        Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new StringSelection(currentFile.toAbsolutePath().toString()), null);
        JOptionPane.showMessageDialog(this, "✅ Đã copy đường dẫn file!", "OK", JOptionPane.INFORMATION_MESSAGE);
    }

    private void deleteCurrentFile() {
        if (currentFile == null) return;

        int c = JOptionPane.showConfirmDialog(
                this,
                "Xóa file?\n" + currentFile.getFileName(),
                "Confirm delete",
                JOptionPane.YES_NO_OPTION
        );
        if (c != JOptionPane.YES_OPTION) return;

        try {
            Files.deleteIfExists(currentFile);
            loadFiles();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Không thể xóa: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openFolder(Path folder) {
        try {
            if (!Files.exists(folder)) Files.createDirectories(folder);
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(folder.toFile());
            } else {
                JOptionPane.showMessageDialog(this, "Máy không hỗ trợ Desktop.open()", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Không thể mở folder: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ===================== Data model =====================
    public static class QuizData {
        public String title;
        public List<Question> questions = new ArrayList<>();
    }

    public static class Question {
        public String text;
        public Map<String, String> options = new LinkedHashMap<>();
        public String answer;   // A/B/C/D
        public String explain;  // optional
    }

    // ===================== Flexible JSON parser =====================
    public static class QuizParser {

        public static QuizData parseFlexible(String raw) {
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

            throw new IllegalArgumentException("JSON không đúng format câu hỏi (không tìm thấy danh sách questions).");
        }

        // ✅ public để gửi qua RMI
        public static String sanitizeForSend(String raw) {
            return sanitizeJson(raw);
        }

        private static String sanitizeJson(String s) {
            if (s == null) return "";

            s = s.replace("\uFEFF", "").trim();

            if (s.startsWith("```")) {
                int firstNewline = s.indexOf('\n');
                if (firstNewline >= 0) s = s.substring(firstNewline + 1);

                int lastFence = s.lastIndexOf("```");
                if (lastFence >= 0) s = s.substring(0, lastFence);

                s = s.trim();
            }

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
                    } catch (Exception ignored) { }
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
