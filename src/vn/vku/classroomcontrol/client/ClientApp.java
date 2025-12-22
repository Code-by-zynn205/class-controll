package vn.vku.classroomcontrol.client;

import javax.swing.*;

public class ClientApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ClientMainFrame frame = new ClientMainFrame();

            ClientController controller = new ClientController(
                    "localhost", 1099, "ClassroomServer", frame
            );
            frame.attachController(controller);

            frame.setVisible(true);
            System.out.println("Client đã chạy.");
        });
    }
}
