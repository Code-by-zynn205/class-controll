package vn.vku.classroomcontrol.server.controller;

import vn.vku.classroomcontrol.server.view.ServerMainFrame;
import vn.vku.classroomcontrol.server.view.TeacherLoginFrame;

import javax.swing.*;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class ServerApp {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());

            System.out.println("📁 Project path: " + System.getProperty("user.dir"));

            // 1) RMI Controller
            ServerController controller = new ServerController();

            // 2) Registry
            Registry registry = LocateRegistry.createRegistry(1099);
            registry.rebind("ClassroomServer", controller);

            System.out.println("✅ RMI Server READY");
            System.out.println("   - Port : 1099");
            System.out.println("   - Name : ClassroomServer");

            SwingUtilities.invokeLater(() -> {
                TeacherLoginFrame login = new TeacherLoginFrame(controller);
                login.setVisible(true);
            });

        } catch (Exception e) {
            System.err.println("❌ Không thể khởi động Server!");
            e.printStackTrace();
        }
    }
}
