package vn.vku.classroomcontrol.server.view;

import vn.vku.classroomcontrol.common.model.ChatMessage;
import vn.vku.classroomcontrol.common.model.ClientInfo;
import vn.vku.classroomcontrol.server.controller.ServerController;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.util.List;

public class ManageClientsFrame extends JFrame {

    private final ServerController controller;
    private final Frame parent;

    // ===== Left (clients) =====
    private JTable table;
    private DefaultTableModel model;

    // ===== Right (chat) =====
    private JLabel chatTitle;
    private ServerChatBubblePanel chatPanel; // ✅ bubble panel
    private JTextField inputField;
    private JButton btnSend;

    private String selectedClientId = null;
    private String selectedClientName = null;

    // ===== Colors =====
    private final Color BG = new Color(18, 18, 18);
    private final Color CARD = new Color(35, 35, 35);
    private final Color TEXT = new Color(230, 230, 230);
    private final Color BTN_RED = new Color(220, 53, 69);
    private final Color BTN_BLUE = new Color(0, 123, 255);
    private final Color BTN_GRAY = new Color(90, 90, 90);

    public ManageClientsFrame(Frame parent, ServerController controller) {
        super("Manage Clients");
        this.parent = parent;
        this.controller = controller;

        setSize(980, 540);
        setLocationRelativeTo(parent);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        initUI();
        hookRealtime();     // ✅ realtime ở đây
        loadClients();
        disableChat();
    }

    // ✅ Realtime: Client -> Server hiện liền
    private void hookRealtime() {
        controller.setChatListener((clientId, from, msg, time) -> {
            // chỉ append nếu đúng client đang mở
            if (selectedClientId != null && selectedClientId.equals(clientId)) {
                chatPanel.addMessage(selectedClientName != null ? selectedClientName : clientId, msg, false);
            } else {
                // nếu đang chat client khác -> báo trên title
                if (selectedClientId != null) {
                    chatTitle.setText("🔔 Có tin nhắn mới từ " + clientId + " (chọn để xem)");
                }
            }
        });
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        root.setBackground(BG);
        setContentPane(root);

        // ===== TOP BAR =====
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(BG);

        JButton btnBack = createButton("← Back", BTN_GRAY);
        btnBack.addActionListener(e -> {
            dispose();
            if (parent != null) parent.setVisible(true);
        });

        JLabel title = new JLabel("Quản lý client & Chat");
        title.setForeground(TEXT);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setHorizontalAlignment(SwingConstants.CENTER);

        topBar.add(btnBack, BorderLayout.WEST);
        topBar.add(title, BorderLayout.CENTER);

        root.add(topBar, BorderLayout.NORTH);

        createClientTable();

        JSplitPane split = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                createLeftPanel(),
                createRightChatPanel()
        );
        split.setDividerLocation(380);
        split.setBorder(null);

        root.add(split, BorderLayout.CENTER);
    }

    // ================= LEFT PANEL =================

    private void createClientTable() {
        model = new DefaultTableModel(new Object[]{"Client ID", "Tên", "Host"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        table = new JTable(model);
        table.setRowHeight(28);
        table.setBackground(CARD);
        table.setForeground(TEXT);
        table.setSelectionBackground(new Color(70, 70, 70));
        table.setSelectionForeground(Color.WHITE);

        JTableHeader header = table.getTableHeader();
        header.setBackground(new Color(50, 50, 50));
        header.setForeground(Color.WHITE);
        header.setFont(header.getFont().deriveFont(Font.BOLD));

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) onClientSelected();
        });
    }

    private JPanel createLeftPanel() {
        JPanel left = new JPanel(new BorderLayout(10, 10));
        left.setBackground(BG);

        JLabel lbl = new JLabel("Danh sách client");
        lbl.setForeground(TEXT);
        lbl.setFont(lbl.getFont().deriveFont(Font.BOLD, 16f));

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        left.add(lbl, BorderLayout.NORTH);
        left.add(scroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setBackground(BG);

        JButton btnRefresh = createButton("⟳ Refresh", BTN_GRAY);
        JButton btnKick = createButton("⛔ Tắt client", BTN_RED);

        btnRefresh.addActionListener(e -> loadClients());
        btnKick.addActionListener(e -> kickClient());

        actions.add(btnRefresh);
        actions.add(btnKick);

        left.add(actions, BorderLayout.SOUTH);

        return left;
    }

    // ================= RIGHT CHAT PANEL =================

    private JPanel createRightChatPanel() {
        JPanel right = new JPanel(new BorderLayout(10, 10));
        right.setBackground(BG);

        chatTitle = new JLabel("Chat (chưa chọn client)");
        chatTitle.setForeground(TEXT);
        chatTitle.setFont(chatTitle.getFont().deriveFont(Font.BOLD, 16f));
        right.add(chatTitle, BorderLayout.NORTH);

        // ✅ bubble panel (messenger style)
        chatPanel = new ServerChatBubblePanel();
        JPanel chatWrap = new JPanel(new BorderLayout());
        chatWrap.setBackground(BG);
        chatWrap.setBorder(BorderFactory.createLineBorder(new Color(55, 55, 55)));
        chatWrap.add(chatPanel, BorderLayout.CENTER);

        right.add(chatWrap, BorderLayout.CENTER);

        JPanel inputPanel = new JPanel(new BorderLayout(8, 0));
        inputPanel.setBackground(BG);

        inputField = new JTextField();
        inputField.setBackground(Color.WHITE);
        inputField.setForeground(Color.BLACK);

        btnSend = createButton("Send", BTN_BLUE);
        btnSend.addActionListener(e -> sendChatMessage());
        inputField.addActionListener(e -> sendChatMessage());

        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(btnSend, BorderLayout.EAST);

        right.add(inputPanel, BorderLayout.SOUTH);

        return right;
    }

    private void disableChat() {
        selectedClientId = null;
        selectedClientName = null;

        chatTitle.setText("Chat (chưa chọn client)");
        chatPanel.clear();
        chatPanel.addMessage("SYSTEM", "👉 Hãy chọn 1 client bên trái để bắt đầu chat.", false);

        inputField.setEnabled(false);
        btnSend.setEnabled(false);
    }

    private void enableChat() {
        inputField.setEnabled(true);
        btnSend.setEnabled(true);
        inputField.requestFocus();
    }

    // ================= DATA =================

    private void loadClients() {
        model.setRowCount(0);
        try {
            List<ClientInfo> clients = controller.listClients();

            if (clients == null || clients.isEmpty()) {
                disableChat();
                return;
            }

            for (ClientInfo c : clients) {
                model.addRow(new Object[]{ c.getClientId(), c.getStudentName(), c.getHost() });
            }

            if (selectedClientId != null && !existsClientInTable(selectedClientId)) {
                disableChat();
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Không load được client", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private boolean existsClientInTable(String clientId) {
        for (int i = 0; i < model.getRowCount(); i++) {
            if (clientId.equals(String.valueOf(model.getValueAt(i, 0)))) return true;
        }
        return false;
    }

    private void onClientSelected() {
        int row = table.getSelectedRow();
        if (row < 0) return;

        selectedClientId = model.getValueAt(row, 0).toString();
        selectedClientName = model.getValueAt(row, 1).toString();

        chatTitle.setText("Chat với: " + selectedClientName + " (" + selectedClientId + ")");
        chatPanel.clear();

        try {
            List<ChatMessage> history = controller.getHistory(selectedClientId);

            if (history == null || history.isEmpty()) {
                chatPanel.addMessage("SYSTEM", "Chưa có tin nhắn nào.", false);
            } else {
                for (ChatMessage m : history) {
                    boolean isMe = !"CLIENT".equalsIgnoreCase(m.getFrom()); // TEACHER = bên phải
                    String fromName = isMe ? "Bạn" : selectedClientName;
                    chatPanel.addMessage(fromName, m.getText(), isMe);
                }
            }
        } catch (Exception ex) {
            chatPanel.addMessage("SYSTEM", "⚠ Không load được lịch sử chat.", false);
        }

        enableChat();
    }

    private void sendChatMessage() {
        if (selectedClientId == null) {
            JOptionPane.showMessageDialog(this, "Chọn 1 client trước đã.");
            return;
        }

        String msg = inputField.getText().trim();
        if (msg.isEmpty()) return;

        try {
            controller.sendMessageToClient(selectedClientId, msg);

            // ✅ append bubble bên phải ngay
            chatPanel.addMessage("Bạn", msg, true);
            inputField.setText("");

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Không gửi được", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ================= ACTIONS =================

    private void kickClient() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Chọn 1 client trước đã.");
            return;
        }

        String id = model.getValueAt(row, 0).toString();
        String name = model.getValueAt(row, 1).toString();

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "⚠ TẮT CLIENT NÀY?\n\n" + name + " (" + id + ")",
                "Xác nhận",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            controller.kickClient(id);
            loadClients();

            if (id.equals(selectedClientId)) {
                disableChat();
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Không tắt được client", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ================= UI HELPER =================

    private JButton createButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        return btn;
    }
}
