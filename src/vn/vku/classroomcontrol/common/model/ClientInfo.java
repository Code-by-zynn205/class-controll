package vn.vku.classroomcontrol.common.model;

import java.io.Serializable;

public class ClientInfo implements Serializable {
    private String clientId;
    private String studentName;
    private String host;
    private boolean online;

    public ClientInfo(String clientId, String studentName, String host, boolean online) {
        this.clientId = clientId;
        this.studentName = studentName;
        this.host = host;
        this.online = online;
    }

    public String getClientId() {
        return clientId;
    }

    public String getStudentName() {
        return studentName;
    }

    public String getHost() {
        return host;
    }

    public boolean isOnline() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }
}
