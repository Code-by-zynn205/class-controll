package vn.vku.classroomcontrol.common.rmi;

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface RemoteClient extends Remote {

    void lock() throws RemoteException;

    void unlock() throws RemoteException;

    void showMessage(String msg) throws RemoteException;

    void shutdown() throws RemoteException;
    
    void receiveChat(String from, String msg) throws java.rmi.RemoteException; 
    void receiveExam(String quizJson) throws RemoteException;
 }
