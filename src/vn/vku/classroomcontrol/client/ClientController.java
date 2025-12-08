package vn.vku.classroomcontrol.client;

import vn.vku.classroomcontrol.common.rmi.RemoteServer;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class ClientController {

    private final String serverHost;
    private final int serverPort;
    private final String serverName;

    private String clientId;
    private String studentName;

    private RemoteServer serverStub;
    private RemoteClientImpl clientStub;

    private final ClientUI ui;

    public interface ClientUI {
        void onConnected();
        void onDisconnected();

        // ⭐ Thay vì lock ngay → dùng yêu cầu
        void onLockRequest();
        void onUnlockRequest();

        void onLock();
        void onUnlock();

        void onShowPopup(String msg);
        void onShutdown();
        void onReceiveChat(String from, String msg);
    }

    public ClientController(String host, int port, String name, ClientUI ui) {
        this.serverHost = host;
        this.serverPort = port;
        this.serverName = name;
        this.ui = ui;
    }

    public boolean connect(String clientId, String studentName) {
        try {
            this.clientId = clientId;
            this.studentName = studentName;

            Registry registry = LocateRegistry.getRegistry(serverHost, serverPort);
            serverStub = (RemoteServer) registry.lookup(serverName);

            clientStub = new RemoteClientImpl(this);

            serverStub.registerClient(clientId, studentName, clientStub);

            ui.onConnected();

            if (ui instanceof ClientMainFrame frame) {
                frame.updateTitle(studentName, clientId);
            }

            return true;
        } catch (Exception e) {
            ui.onDisconnected();
            e.printStackTrace();
            return false;
        }
    }

    public void disconnect() {
        try {
            if (serverStub != null)
                serverStub.unregisterClient(clientId);
        } catch (Exception ignored) {}

        ui.onDisconnected();
    }

    public void sendMessageToTeacher(String msg) {
        try {
            if (serverStub != null) {
                serverStub.sendMessageFromClient(clientId, msg);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ------------- HANDLER từ RemoteClientImpl ----------------
    // ⭐ đổi thành yêu cầu có xác nhận
    public void onLockCommand()     { ui.onLockRequest(); }
    public void onUnlockCommand()   { ui.onUnlockRequest(); }

    public void onShowMessage(String msg) { ui.onShowPopup(msg); }
    public void onShutdownCommand() { ui.onShutdown(); }
    public void onChatFromTeacher(String from, String msg) { ui.onReceiveChat(from, msg); }
}
