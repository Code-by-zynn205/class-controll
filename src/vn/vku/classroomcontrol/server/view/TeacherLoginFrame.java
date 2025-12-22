package vn.vku.classroomcontrol.server.view;

import vn.vku.classroomcontrol.server.controller.ServerController;

import javax.swing.*;
import java.awt.*;

public class TeacherLoginFrame extends JFrame {

    // ✅ demo account (bạn đổi tùy ý)
    private static final String USER = "teacher";
    private static final String PASS = "123";

    private final ServerController controller;

    private JTextField tfUser;
    private JPasswordField tfPass;

    public TeacherLoginFrame(ServerController controller) {
        super("Teacher Login");
        this.controller = controller;
        initUI();
    }

    private void initUI() {
        setSize(420, 260);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        Color bg = new Color(18, 18, 18);
        Color card = new Color(35, 35, 35);
        Color text = new Color(230, 230, 230);

        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(bg);
        setContentPane(root);

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(card);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(8, 8, 8, 8);
        g.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("Đăng nhập Giáo viên");
        title.setForeground(Color.WHITE);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2;
        panel.add(title, g);

        g.gridwidth = 1;

        JLabel lbUser = new JLabel("Tài khoản:");
        lbUser.setForeground(text);
        g.gridx = 0; g.gridy = 1;
        panel.add(lbUser, g);

        tfUser = new JTextField();
        g.gridx = 1; g.gridy = 1;
        panel.add(tfUser, g);

        JLabel lbPass = new JLabel("Mật khẩu:");
        lbPass.setForeground(text);
        g.gridx = 0; g.gridy = 2;
        panel.add(lbPass, g);

        tfPass = new JPasswordField();
        g.gridx = 1; g.gridy = 2;
        panel.add(tfPass, g);

        JButton btnLogin = new JButton("Đăng nhập");
        btnLogin.setFocusPainted(false);
        btnLogin.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JButton btnExit = new JButton("Thoát");
        btnExit.setFocusPainted(false);

        g.gridx = 0; g.gridy = 3;
        panel.add(btnExit, g);

        g.gridx = 1; g.gridy = 3;
        panel.add(btnLogin, g);

        btnLogin.addActionListener(e -> doLogin());
        tfPass.addActionListener(e -> doLogin());
        btnExit.addActionListener(e -> System.exit(0));

        root.add(panel);

        // ✅ focus cho tiện
        SwingUtilities.invokeLater(() -> tfUser.requestFocusInWindow());
    }

    private void doLogin() {
        String u = tfUser.getText().trim();
        String p = new String(tfPass.getPassword());

        if (USER.equals(u) && PASS.equals(p)) {
            ServerMainFrame main = new ServerMainFrame(controller);

            // ✅ callback logout: main logout -> quay lại login
            main.setOnLogout(() -> {
                main.dispose();
                this.setVisible(true);
                tfPass.setText("");
                tfUser.requestFocusInWindow();
            });

            this.setVisible(false);
            main.setVisible(true);
        } else {
            JOptionPane.showMessageDialog(
                    this,
                    "Sai tài khoản hoặc mật khẩu!",
                    "Login failed",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }
}
