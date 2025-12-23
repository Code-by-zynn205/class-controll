package vn.vku.classroomcontrol.common.rmi;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;
import vn.vku.classroomcontrol.common.model.ClientInfo;

public interface RemoteServer extends Remote {

    void registerClient(String clientId, String studentName, RemoteClient clientStub) throws RemoteException;
    void unregisterClient(String clientId) throws RemoteException;

    List<ClientInfo> listClients() throws RemoteException;

    void lockAll() throws RemoteException;
    void unlockAll() throws RemoteException;

    void sendMessageToAll(String message) throws RemoteException;
    void shutdownAll() throws RemoteException;

    void lockClient(String clientId) throws RemoteException;
    void unlockClient(String clientId) throws RemoteException;
    void sendMessageToClient(String clientId, String message) throws RemoteException;
    void shutdownClient(String clientId) throws RemoteException;

    void sendMessageFromClient(String clientId, String msg) throws RemoteException;
    void kickClient(String clientId) throws RemoteException;

    void ping() throws RemoteException;

    // ✅ NEW: server phát đề thi cho tất cả client
    void sendExamToAll(String quizJson) throws RemoteException;
}
