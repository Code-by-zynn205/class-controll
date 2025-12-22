package vn.vku.classroomcontrol.client;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class ChatBubblePanel extends JPanel {

    private final JPanel container;
    private final JScrollPane scroll;

    private static final double MAX_RATIO = 0.55;
    private static final int MAX_PX_CAP = 520;   
    private static final int MIN_PX = 80;

    public ChatBubblePanel() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        container = new JPanel();
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBackground(Color.WHITE);

        scroll = new JScrollPane(container);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(Color.WHITE);

        add(scroll, BorderLayout.CENTER);
    }

    /** Thêm tin nhắn */
    public void addMessage(String from, String text, boolean isMe) {
        JPanel line = new JPanel(new BorderLayout());
        line.setOpaque(false);
        line.setBorder(new EmptyBorder(4, 10, 4, 10));

        int viewportW = scroll.getViewport().getWidth();
        if (viewportW <= 0) viewportW = 900; // fallback
        int maxBubbleW = (int) (viewportW * MAX_RATIO);
        maxBubbleW = Math.min(maxBubbleW, MAX_PX_CAP);
        maxBubbleW = Math.max(maxBubbleW, MIN_PX);

        JPanel wrap = new JPanel();
        wrap.setLayout(new BoxLayout(wrap, BoxLayout.Y_AXIS));
        wrap.setOpaque(false);

        if (!isMe) {
            JLabel name = new JLabel(from);
            name.setFont(new Font("Segoe UI", Font.BOLD, 12));
            name.setForeground(new Color(120, 120, 120));
            name.setBorder(new EmptyBorder(0, 2, 2, 2));
            name.setAlignmentX(0.0f);
            wrap.add(name);
        }

        Bubble bubble = new Bubble(text, isMe, maxBubbleW);
        bubble.setAlignmentX(isMe ? 1.0f : 0.0f);
        wrap.add(bubble);

        JLabel time = new JLabel(timeNow());
        time.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        time.setForeground(Color.GRAY);
        time.setBorder(new EmptyBorder(2, 2, 0, 2));
        time.setAlignmentX(isMe ? 1.0f : 0.0f);
        wrap.add(time);

        if (isMe) line.add(wrap, BorderLayout.EAST);
        else line.add(wrap, BorderLayout.WEST);

        container.add(line);
        container.add(Box.createVerticalStrut(8));

        container.revalidate();
        container.repaint();

        SwingUtilities.invokeLater(() -> {
            JScrollBar bar = scroll.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }

    public void clear() {
        container.removeAll();
        container.revalidate();
        container.repaint();
    }

    private String timeNow() {
        return new SimpleDateFormat("HH:mm").format(new Date());
    }

    // ================= BUBBLE =================
    private static class Bubble extends JPanel {

        private static final Color ME_BG = new Color(0, 132, 255);      // #0084FF
        private static final Color OTHER_BG = new Color(235, 235, 235); // xám nhạt

        private final Color bg;
        private final JLabel lbl;
        private final int maxWidth;

        public Bubble(String text, boolean isMe, int maxWidth) {
            this.maxWidth = maxWidth;

            setLayout(new BorderLayout());
            setBorder(new EmptyBorder(10, 12, 10, 12));
            setOpaque(false);

            bg = isMe ? ME_BG : OTHER_BG;
            Color fg = isMe ? Color.WHITE : Color.BLACK;

            lbl = new JLabel();
            lbl.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            lbl.setForeground(fg);

            int innerW = Math.max(60, maxWidth - 24);
            lbl.setText(toHtml(text, innerW));

            add(lbl, BorderLayout.CENTER);

            setMaximumSize(new Dimension(maxWidth, Integer.MAX_VALUE));
        }

        @Override
        public Dimension getPreferredSize() {
            Insets in = getInsets();
            Dimension d = lbl.getPreferredSize();

            int w = Math.min(d.width + in.left + in.right, maxWidth);
            int h = d.height + in.top + in.bottom;

            return new Dimension(w, h);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);

            g2.dispose();
        }

        private static String toHtml(String s, int maxW) {
            String esc = s.replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\n", "<br>");
            // max-width dùng style; label sẽ tự co theo nội dung
            return "<html><div style='max-width:" + maxW + "px;'>" + esc + "</div></html>";
        }
    }
}
