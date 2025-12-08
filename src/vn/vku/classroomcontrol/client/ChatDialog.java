package vn.vku.classroomcontrol.client;

import javax.swing.*;
import java.awt.*;

public class ChatDialog extends JDialog {

    private JTextArea chatArea;
    private JTextField inputField;

    private final ClientController controller;

    public ChatDialog(Frame parent, ClientController controller) {
        super(parent, "Chat với giáo viên", true);
        this.controller = controller;

        setSize(400, 350);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout());

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        add(new JScrollPane(chatArea), BorderLayout.CENTER);

        inputField = new JTextField();
        inputField.addActionListener(e -> send());
        add(inputField, BorderLayout.SOUTH);
    }

    private void send() {
        String text = inputField.getText().trim();
        if (!text.isEmpty()) {
            controller.sendMessageToTeacher(text);
            addMessage("Bạn: " + text);
            inputField.setText("");
        }
    }

    public void addMessage(String msg) {
        chatArea.append(msg + "\n");
    }
}
