package vn.vku.classroomcontrol.client;

import vn.vku.classroomcontrol.common.rmi.RemoteClient;

import javax.swing.SwingUtilities;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;

public class RemoteClientImpl extends UnicastRemoteObject implements RemoteClient {

    private final ClientController controller;

    // ✅ export random port để tránh clash (nhiều client/VM)
    public RemoteClientImpl(ClientController controller) throws RemoteException {
        super(0);
        this.controller = controller;
    }

    @Override
    public void lock() throws RemoteException {
        SwingUtilities.invokeLater(controller::onLockCommand);
    }

    @Override
    public void unlock() throws RemoteException {
        SwingUtilities.invokeLater(controller::onUnlockCommand);
    }

    @Override
    public void showMessage(String msg) throws RemoteException {
        SwingUtilities.invokeLater(() -> controller.onShowMessage(msg));
    }

    @Override
    public void shutdown() throws RemoteException {
        SwingUtilities.invokeLater(controller::onShutdownCommand);
    }

    @Override
    public void receiveChat(String from, String msg) throws RemoteException {
        System.out.println("✅ [RemoteClientImpl] receiveChat() FROM=" + from + " MSG=" + msg);
        SwingUtilities.invokeLater(() -> controller.onChatFromTeacher(from, msg));
    }

    // ✅ NEW: nhận đề thi từ giáo viên
    @Override
    public void receiveExam(String quizJson) throws RemoteException {
        System.out.println("✅ [RemoteClientImpl] receiveExam() LEN=" + (quizJson == null ? 0 : quizJson.length()));
        SwingUtilities.invokeLater(() -> controller.onReceiveExam(quizJson));
    }
}
