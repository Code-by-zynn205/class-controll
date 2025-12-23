package vn.vku.classroomcontrol.client;

import vn.vku.classroomcontrol.common.rmi.RemoteServer;

import javax.swing.*;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.Timer;
import java.util.TimerTask;

public class ClientController {

    private final String serverHost;
    private final int serverPort;
    private final String serverName;

    private String clientId;
    private String studentName;

    private RemoteServer serverStub;
    private RemoteClientImpl clientStub;

    private final ClientUI ui;

    // ===== Heartbeat (chạy nền) =====
    private Timer pingTimer;
    private volatile boolean connected = false; // chặn gọi serverDown nhiều lần

    public interface ClientUI {
        void onConnected();
        void onDisconnected();

        void onLock();
        void onUnlock();

        void onShowPopup(String msg);
        void onShutdown();
        void onReceiveChat(String from, String msg);

        // ✅ NEW: nhận đề thi từ giáo viên (json string)
        void onReceiveExam(String quizJson);
    }

    public ClientController(String host, int port, String name, ClientUI ui) {
        this.serverHost = host;
        this.serverPort = port;
        this.serverName = name;
        this.ui = ui;
    }

    // ================= CONNECT =================
    public synchronized boolean connect(String clientId, String studentName) {
        try {
            this.clientId = clientId;
            this.studentName = studentName;

            Registry registry = LocateRegistry.getRegistry(serverHost, serverPort);
            serverStub = (RemoteServer) registry.lookup(serverName);

            // export client stub (callback)
            clientStub = new RemoteClientImpl(this);

            serverStub.registerClient(clientId, studentName, clientStub);

            connected = true;

            SwingUtilities.invokeLater(() -> {
                ui.onConnected();
                if (ui instanceof ClientMainFrame frame) {
                    frame.updateTitle(studentName, clientId);
                }
            });

            startPing();
            return true;

        } catch (java.rmi.RemoteException ex) {
            connected = false;
            stopPing();
            serverStub = null;

            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(
                        null,
                        ex.getMessage(),
                        "Không thể kết nối",
                        JOptionPane.ERROR_MESSAGE
                );
                ui.onDisconnected();
            });
            return false;

        } catch (Exception e) {
            connected = false;
            stopPing();
            serverStub = null;

            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(
                        null,
                        "Không thể kết nối đến server!\n" + e.getMessage(),
                        "Lỗi kết nối",
                        JOptionPane.ERROR_MESSAGE
                );
                ui.onDisconnected();
            });
            e.printStackTrace();
            return false;
        }
    }

    // ================= DISCONNECT (logout) =================
    public synchronized void disconnect() {
        connected = false;
        stopPing();
        disconnectFromServerSafely();
        serverStub = null;

        SwingUtilities.invokeLater(ui::onDisconnected);
    }

    private void disconnectFromServerSafely() {
        try {
            if (serverStub != null && clientId != null) {
                serverStub.unregisterClient(clientId);
            }
        } catch (Exception ignored) {}
    }

    // ================= SEND CHAT TO TEACHER =================
    public void sendMessageToTeacher(String msg) {
        try {
            RemoteServer s = serverStub; // local snapshot
            if (s != null && clientId != null) {
                s.sendMessageFromClient(clientId, msg);
            }
        } catch (Exception e) {
            onServerDown();
        }
    }

    // ================= HEARTBEAT =================
    private synchronized void startPing() {
        stopPing();

        pingTimer = new Timer("ping-timer", true);
        pingTimer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                try {
                    RemoteServer s = serverStub; // snapshot
                    if (s != null) s.ping();
                } catch (Exception ex) {
                    onServerDown();
                }
            }
        }, 2000, 2000);
    }

    private synchronized void stopPing() {
        if (pingTimer != null) {
            pingTimer.cancel();
            pingTimer = null;
        }
    }

    private void onServerDown() {
        // chặn gọi nhiều lần
        if (!connected) return;
        connected = false;

        stopPing();
        serverStub = null;

        SwingUtilities.invokeLater(() -> {
            ui.onShowPopup("⚠ Server đã tắt hoặc mất kết nối!");
            ui.onDisconnected();
        });
    }

    // ================= HANDLER từ RemoteClientImpl =================

    public void onLockCommand() {
        SwingUtilities.invokeLater(ui::onLock);
    }

    public void onUnlockCommand() {
        SwingUtilities.invokeLater(ui::onUnlock);
    }

    public void onShowMessage(String msg) {
        SwingUtilities.invokeLater(() -> ui.onShowPopup(msg));
    }

    public void onShutdownCommand() {
        SwingUtilities.invokeLater(() -> {
            try {
                ui.onShutdown();
            } finally {
                connected = false;
                stopPing();
                disconnectFromServerSafely();
                System.exit(0);
            }
        });
    }

    public void onChatFromTeacher(String from, String msg) {
        System.out.println("✅ [ClientController] onChatFromTeacher() FROM=" + from + " MSG=" + msg);

        SwingUtilities.invokeLater(() -> {
            System.out.println("✅ [EDT] calling ui.onReceiveChat()");
            ui.onReceiveChat(from, msg);
        });
    }

    // ✅ NEW: handler nhận đề thi (json) từ server
    public void onReceiveExam(String quizJson) {
        System.out.println("✅ [ClientController] onReceiveExam() LEN=" + (quizJson == null ? 0 : quizJson.length()));
        SwingUtilities.invokeLater(() -> ui.onReceiveExam(quizJson));
    }
}
