package vn.vku.classroomcontrol.server.controller;

import vn.vku.classroomcontrol.common.model.ChatMessage;
import vn.vku.classroomcontrol.common.model.ClientInfo;
import vn.vku.classroomcontrol.common.rmi.RemoteClient;
import vn.vku.classroomcontrol.common.rmi.RemoteServer;

import javax.swing.SwingUtilities;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ServerController extends UnicastRemoteObject implements RemoteServer {

    private final Map<String, RemoteClient> clientStubs = new ConcurrentHashMap<>();
    private final Map<String, ClientInfo> clientInfos = new ConcurrentHashMap<>();

    // ===== CHAT HISTORY (RAM + FILE) =====
    private final Map<String, List<ChatMessage>> histories = new ConcurrentHashMap<>();
    private final Path CHAT_DIR = Paths.get("chat_logs");

    // =========================
    //  WHITELIST (ALLOWED IDS)
    // =========================
    private final Set<String> allowedIds = ConcurrentHashMap.newKeySet();
    private volatile boolean whitelistEnabled = true; // muốn cho connect hết thì set false

   /** Import file ID (txt/csv). Format: ID|Tên|Lớp  (hoặc chỉ ID) */
public synchronized int loadAllowedIdsFromFile(Path file) throws RemoteException {
    if (file == null) throw new RemoteException("File rỗng!");
    if (!Files.exists(file)) throw new RemoteException("Không thấy file: " + file.toAbsolutePath());

    try {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);

        allowedIds.clear();

        for (String raw : lines) {
            if (raw == null) continue;

            // Xoá BOM + trim
            String line = raw.replace("\uFEFF", "").trim();
            if (line.isEmpty()) continue;
            if (line.startsWith("#")) continue; // comment

            String id;
            if (line.contains("|")) {
                id = line.split("\\|", 2)[0].trim();   // lấy trước dấu |
            } else if (line.contains(",")) {
                id = line.split(",", 2)[0].trim();     
            } else {
                id = line.trim();                      
            }

            if (!id.isEmpty()) allowedIds.add(id);
        }

        System.out.println("✅ Loaded allowedIds = " + allowedIds.size());
        System.out.println("✅ First few IDs: " + allowedIds.stream().limit(5).toList());
        return allowedIds.size();

    } catch (Exception e) {
        e.printStackTrace();
        throw new RemoteException("Không đọc được file ID: " + e.getMessage());
    }
}


    public int getAllowedCount() {
        return allowedIds.size();
    }

    /** Bật/tắt whitelist (tuỳ chọn) */
    public void setWhitelistEnabled(boolean enabled) {
        this.whitelistEnabled = enabled;
    }

    /** Check ID có hợp lệ không */
    private boolean isAllowed(String clientId) {
        if (!whitelistEnabled) return true;           // tắt whitelist => ai cũng connect
        if (allowedIds.isEmpty()) return false;       // bật whitelist mà chưa import => chặn hết
        return allowedIds.contains(clientId);
    }

    // ===== REALTIME LISTENER =====
    public interface ServerChatListener {
        void onClientChat(String clientId, String from, String msg, long time);
    }
    private volatile ServerChatListener chatListener;

    public void setChatListener(ServerChatListener listener) {
        this.chatListener = listener;
    }

    public ServerController() throws RemoteException {
        super();
        ensureDir();
        System.out.println("ServerController khởi tạo xong");
    }

    // ===== PING =====
    @Override
    public void ping() throws RemoteException { }

    // ===== CLIENT REGISTER =====
    @Override
    public synchronized void registerClient(String clientId,
                                            String studentName,
                                            RemoteClient clientStub) throws RemoteException {

        // CHẶN CONNECT nếu ID không nằm trong file
        if (clientId == null || clientId.trim().isEmpty()) {
            throw new RemoteException("❌ Client ID không được để trống!");
        }
clientId = clientId.replace("\uFEFF", "").trim();

        if (!isAllowed(clientId)) {
            throw new RemoteException("❌ ID '" + clientId + "' không nằm trong danh sách cho phép!");
        }

        String host = "unknown";
        try {
            host = java.rmi.server.RemoteServer.getClientHost();
        } catch (Exception ignored) {}

        ClientInfo info = new ClientInfo(clientId, studentName, host, true);

        clientStubs.put(clientId, clientStub);
        clientInfos.put(clientId, info);

        System.out.println("Client đăng ký: " + clientId + " - " + studentName + " - " + host);
    }

    // ===== UNREGISTER =====
    @Override
    public synchronized void unregisterClient(String clientId) throws RemoteException {
        clientStubs.remove(clientId);
        clientInfos.remove(clientId);
        System.out.println("Client hủy đăng ký: " + clientId);
    }

    // ===== LIST =====
    @Override
    public synchronized List<ClientInfo> listClients() throws RemoteException {
        return new ArrayList<>(clientInfos.values());
    }

    // ===== KICK =====
    @Override
    public synchronized void kickClient(String clientId) throws RemoteException {
        try { shutdownClient(clientId); } catch (Exception ignored) {}
        unregisterClient(clientId);
    }

    // =========================
    // ===== ALL CLIENT ACTIONS
    // =========================

    @Override
    public synchronized void lockAll() throws RemoteException {
        List<String> dead = new ArrayList<>();
        for (Map.Entry<String, RemoteClient> entry : clientStubs.entrySet()) {
            String id = entry.getKey();
            try { entry.getValue().lock(); }
            catch (Exception ex) { dead.add(id); }
        }
        cleanupDead(dead);
    }

    @Override
    public synchronized void unlockAll() throws RemoteException {
        List<String> dead = new ArrayList<>();
        for (Map.Entry<String, RemoteClient> entry : clientStubs.entrySet()) {
            String id = entry.getKey();
            try { entry.getValue().unlock(); }
            catch (Exception ex) { dead.add(id); }
        }
        cleanupDead(dead);
    }

    @Override
    public synchronized void sendMessageToAll(String message) throws RemoteException {
        List<String> dead = new ArrayList<>();

        for (Map.Entry<String, RemoteClient> entry : clientStubs.entrySet()) {
            String clientId = entry.getKey();
            RemoteClient c = entry.getValue();
            try {
                c.showMessage(message);
                saveMessage(new ChatMessage(clientId, "TEACHER", message, System.currentTimeMillis()));
            } catch (Exception ex) {
                dead.add(clientId);
            }
        }

        cleanupDead(dead);
    }

    @Override
    public synchronized void shutdownAll() throws RemoteException {
        List<String> ids = new ArrayList<>(clientStubs.keySet());
        for (String id : ids) {
            try { shutdownClient(id); } catch (Exception ignored) {}
        }
        clientStubs.clear();
        clientInfos.clear();
    }

    // =========================
    // ===== SINGLE CLIENT ACTIONS
    // =========================

    @Override
    public synchronized void lockClient(String clientId) throws RemoteException {
        RemoteClient c = clientStubs.get(clientId);
        if (c == null) return;
        try { c.lock(); }
        catch (Exception ex) { cleanupDead(List.of(clientId)); }
    }

    @Override
    public synchronized void unlockClient(String clientId) throws RemoteException {
        RemoteClient c = clientStubs.get(clientId);
        if (c == null) return;
        try { c.unlock(); }
        catch (Exception ex) { cleanupDead(List.of(clientId)); }
    }

    @Override
    public synchronized void sendMessageToClient(String clientId, String message) throws RemoteException {
        RemoteClient c = clientStubs.get(clientId);
        if (c == null) return;

        try {
            c.receiveChat("TEACHER", message);
            saveMessage(new ChatMessage(clientId, "TEACHER", message, System.currentTimeMillis()));
        } catch (Exception ex) {
            System.out.println("❌ Callback to client failed: " + clientId);
            ex.printStackTrace();
            cleanupDead(List.of(clientId));
        }
    }

    @Override
    public synchronized void shutdownClient(String clientId) throws RemoteException {
        RemoteClient c = clientStubs.get(clientId);
        if (c == null) return;

        try { c.shutdown(); }
        catch (Exception ex) { cleanupDead(List.of(clientId)); }
    }

    // =========================
    // CHAT FROM CLIENT (REALTIME)
    // =========================
    @Override
    public void sendMessageFromClient(String clientId, String msg) throws RemoteException {
        long now = System.currentTimeMillis();
        System.out.println("MSG FROM " + clientId + ": " + msg);

        saveMessage(new ChatMessage(clientId, "CLIENT", msg, now));

        ServerChatListener l = chatListener;
        if (l != null) {
            SwingUtilities.invokeLater(() -> l.onClientChat(clientId, "CLIENT", msg, now));
        }
    }

    // =========================
    // ===== HISTORY API FOR UI
    // =========================
    public List<ChatMessage> getHistory(String clientId) {
        List<ChatMessage> list = histories.get(clientId);
        if (list != null) return new ArrayList<>(list);

        List<ChatMessage> loaded = loadHistoryFromFile(clientId);
        histories.put(clientId, loaded);
        return new ArrayList<>(loaded);
    }

    // =========================
    // ===== INTERNAL HELPERS
    // =========================

    private void cleanupDead(List<String> deadIds) {
        if (deadIds == null || deadIds.isEmpty()) return;
        for (String id : deadIds) {
            clientStubs.remove(id);
            clientInfos.remove(id);
        }
    }

    private void ensureDir() {
        try { Files.createDirectories(CHAT_DIR); } catch (Exception ignored) {}
    }

    private Path chatFile(String clientId) {
        return CHAT_DIR.resolve(clientId + ".txt");
    }

    private void saveMessage(ChatMessage m) {
        histories.computeIfAbsent(m.getClientId(), k -> Collections.synchronizedList(new ArrayList<>()))
                .add(m);
        appendToFile(m);
    }

    private void appendToFile(ChatMessage m) {
        ensureDir();
        String line = m.getTime() + "|" + m.getFrom() + "|" + escape(m.getText()) + "\n";
        try {
            Files.writeString(chatFile(m.getClientId()), line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private List<ChatMessage> loadHistoryFromFile(String clientId) {
        ensureDir();
        List<ChatMessage> list = new ArrayList<>();
        Path f = chatFile(clientId);

        if (!Files.exists(f)) return list;

        try {
            List<String> lines = Files.readAllLines(f, StandardCharsets.UTF_8);
            for (String line : lines) {
                String[] parts = line.split("\\|", 3);
                if (parts.length < 3) continue;

                long t = Long.parseLong(parts[0]);
                String from = parts[1];
                String text = unescape(parts[2]);

                list.add(new ChatMessage(clientId, from, text, t));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    private String escape(String s) {
        return s.replace("\n", "\\n").replace("\r", "\\r");
    }

    private String unescape(String s) {
        return s.replace("\\n", "\n").replace("\\r", "\r");
    }
 @Override
public void sendExamToAll(String quizJson) throws RemoteException {
    // nếu bạn đang lưu danh sách stub ở map clientStubs
    for (Map.Entry<String, RemoteClient> entry : clientStubs.entrySet()) {
        String clientId = entry.getKey();
        RemoteClient stub = entry.getValue();

        try {
            stub.receiveExam(quizJson); //  gửi đề xuống client
        } catch (RemoteException e) {
            // client chết/mất mạng => có thể remove khỏi map
            System.out.println(" Gửi đề thất bại tới " + clientId + ": " + e.getMessage());
            // tuỳ bạn: remove luôn
            // clientStubs.remove(clientId);  // (nếu dùng ConcurrentHashMap thì ok hơn)
        }
    }
}
}
