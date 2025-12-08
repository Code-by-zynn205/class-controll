package vn.vku.classroomcontrol.server.controller;

import vn.vku.classroomcontrol.common.model.ClientInfo;
import vn.vku.classroomcontrol.common.rmi.RemoteClient;
import vn.vku.classroomcontrol.common.rmi.RemoteServer;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;

public class ServerController extends UnicastRemoteObject implements RemoteServer {

    
    private final Map<String, RemoteClient> clientStubs = new HashMap<>();
    
    private final Map<String, ClientInfo> clientInfos = new LinkedHashMap<>();

    public ServerController() throws RemoteException {
        super();
        System.out.println("ServerController khởi tạo xong");
    }


    @Override
    public synchronized void registerClient(String clientId,
            String studentName,
            RemoteClient clientStub) throws RemoteException {
        String host = ""; 
        ClientInfo info = new ClientInfo(clientId, studentName, host, true);

        clientStubs.put(clientId, clientStub);
        clientInfos.put(clientId, info);

        System.out.println("Client đăng ký: " + clientId + " - " + studentName);
    }

    @Override
    public synchronized void unregisterClient(String clientId) throws RemoteException {
        clientStubs.remove(clientId);
        ClientInfo info = clientInfos.get(clientId);
        if (info != null) {
            info.setOnline(false);
        }
        System.out.println("Client hủy đăng ký: " + clientId);
    }

    @Override
    public synchronized List<ClientInfo> listClients() throws RemoteException {
        return new ArrayList<>(clientInfos.values());
    }

    @Override
    public synchronized void lockAll() throws RemoteException {
        System.out.println("LOCK ALL");
        for (RemoteClient c : clientStubs.values()) {
            try {
                c.lock();
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public synchronized void unlockAll() throws RemoteException {
        System.out.println("UNLOCK ALL");
        for (RemoteClient c : clientStubs.values()) {
            try {
                c.unlock();
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public synchronized void sendMessageToAll(String message) throws RemoteException {
        System.out.println("SEND MESSAGE ALL: " + message);
        for (RemoteClient c : clientStubs.values()) {
            try {
                c.showMessage(message);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public synchronized void shutdownAll() throws RemoteException {
        System.out.println("SHUTDOWN ALL");
        for (RemoteClient c : clientStubs.values()) {
            try {
                c.shutdown();
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
    }


    @Override
    public synchronized void lockClient(String clientId) throws RemoteException {
        RemoteClient c = clientStubs.get(clientId);
        if (c != null)
            c.lock();
    }

    @Override
    public synchronized void unlockClient(String clientId) throws RemoteException {
        RemoteClient c = clientStubs.get(clientId);
        if (c != null)
            c.unlock();
    }

    @Override
    public synchronized void sendMessageToClient(String clientId, String message) throws RemoteException {
        RemoteClient c = clientStubs.get(clientId);
        if (c != null)
            c.showMessage(message);
    }

    @Override
    public synchronized void shutdownClient(String clientId) throws RemoteException {
        RemoteClient c = clientStubs.get(clientId);
        if (c != null)
            c.shutdown();
    }

    

    public synchronized List<ClientInfo> getClientListForUI() {
        return new ArrayList<>(clientInfos.values());
    }


	@Override
	public void sendMessageFromClient(String clientId, String msg) throws RemoteException {
		// TODO Auto-generated method stub
		
	}
}
