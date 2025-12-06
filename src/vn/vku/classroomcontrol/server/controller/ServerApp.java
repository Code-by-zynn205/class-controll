package vn.vku.classroomcontrol.server.controller;

import vn.vku.classroomcontrol.server.view.ServerMainFrame;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class ServerApp {

    public static void main(String[] args) {
        try {
            System.out.println("Project path: " + System.getProperty("user.dir"));

            // Cùng package nên chỉ cần tên class
            ServerController controller = new ServerController();

            Registry registry = LocateRegistry.createRegistry(1099);
            registry.rebind("ClassroomServer", controller);

            System.out.println("RMI Server đã sẵn sàng tại cổng 1099, tên: ClassroomServer");

            javax.swing.SwingUtilities.invokeLater(() -> {
                ServerMainFrame frame = new ServerMainFrame(controller);
                frame.setVisible(true);
            });

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
