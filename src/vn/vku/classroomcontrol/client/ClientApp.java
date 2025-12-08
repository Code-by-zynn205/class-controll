package vn.vku.classroomcontrol.client;

public class ClientApp {

    public static void main(String[] args) {

        // tạo cửa sổ chính
        ClientMainFrame frame = new ClientMainFrame();

        // controller cho UI
        ClientController controller = new ClientController(
                "localhost",
                1099,              
                "ClassroomServer",
                frame
        );

        frame.attachController(controller);
        frame.setVisible(true);

        System.out.println("Client đã chạy.");
    }
}
