package vn.vku.classroomcontrol.client;

import vn.vku.classroomcontrol.common.rmi.RemoteClient;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;

public class RemoteClientImpl extends UnicastRemoteObject implements RemoteClient {

    private final ClientController controller;

    public RemoteClientImpl(ClientController controller) throws RemoteException {
        super();
        this.controller = controller;
    }

    @Override
    public void lock() throws RemoteException {
        controller.onLockCommand();
    }

    @Override
    public void unlock() throws RemoteException {
        controller.onUnlockCommand();
    }

    @Override
    public void showMessage(String msg) throws RemoteException {
        controller.onShowMessage(msg);
    }

    @Override
    public void shutdown() throws RemoteException {
        controller.onShutdownCommand();
    }

    @Override
    public void receiveChat(String from, String msg) throws RemoteException {
        controller.onChatFromTeacher(from, msg);
    }
}
