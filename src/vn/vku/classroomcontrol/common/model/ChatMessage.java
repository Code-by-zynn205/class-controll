package vn.vku.classroomcontrol.common.model;

import java.io.Serializable;

public class ChatMessage implements Serializable {
    private final String clientId;
    private final String from;      // "TEACHER" hoặc "CLIENT"
    private final String text;
    private final long time;

    public ChatMessage(String clientId, String from, String text, long time) {
        this.clientId = clientId;
        this.from = from;
        this.text = text;
        this.time = time;
    }

    public String getClientId() { return clientId; }
    public String getFrom() { return from; }
    public String getText() { return text; }
    public long getTime() { return time; }
}
