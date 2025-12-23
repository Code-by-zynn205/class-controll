package vn.vku.classroomcontrol.server.ai;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class GeminiQuizService {

    // REST endpoint Gemini (GenerateContent)
    // Doc: https://ai.google.dev/gemini-api/docs/thinking  (REST generateContent)
    private static final String MODEL = "gemini-2.5-flash";
    private static final String API_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/" + MODEL + ":generateContent";

    /** lessonText = nội dung file bài học (.txt). Trả về JSON string đúng schema 20 câu */
    public static String generateQuizJson(String lessonText) throws Exception {
        String apiKey = System.getenv("GEMINI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("Thiếu GEMINI_API_KEY. Hãy set biến môi trường trước khi chạy.");
        }

        String prompt =
                "[INSTRUCTION]\n" +
                "Tạo đúng 20 câu trắc nghiệm 4 lựa chọn A,B,C,D.\n" +
                "Trả về DUY NHẤT 1 JSON hợp lệ theo schema:\n" +
                "{\n" +
                "  \"title\": \"...\",\n" +
                "  \"questions\":[\n" +
                "    {\"id\":1,\"question\":\"...\",\"choices\":[\"A..\",\"B..\",\"C..\",\"D..\"],\"answerIndex\":0,\"explain\":\"...\"}\n" +
                "  ]\n" +
                "}\n" +
                "Không thêm chữ ngoài JSON.\n\n" +
                "[LESSON]\n" +
                lessonText;

        // Request body (Gemini)
        String bodyJson =
                "{"
                        + "\"contents\":[{"
                        +   "\"parts\":[{\"text\":\"" + escapeJson(prompt) + "\"}]"
                        + "}],"
                        // ép model trả ra JSON "đúng mime" (vẫn nên giữ instruction)
                        + "\"generationConfig\":{"
                        +   "\"temperature\":0.2"
                        + "}"
                        + "}";

        String responseJson = postJson(apiKey, bodyJson);

        // Lấy text từ candidates[0].content.parts[*].text
        String text = extractGeminiText(responseJson);
        if (text == null || text.isBlank()) {
            throw new RuntimeException("Không đọc được text từ Gemini response: " + responseJson);
        }

        // text phải là JSON thuần theo prompt
        return text.trim();
    }

    private static String postJson(String apiKey, String body) throws Exception {
        URL url = new URL(API_URL);
        HttpURLConnection con = (HttpURLConnection) url.openConnection();
        con.setRequestMethod("POST");
        con.setDoOutput(true);
        con.setRequestProperty("x-goog-api-key", apiKey);
        con.setRequestProperty("Content-Type", "application/json; charset=utf-8");

        try (OutputStream os = con.getOutputStream()) {
            os.write(body.getBytes(StandardCharsets.UTF_8));
        }

        int code = con.getResponseCode();
        InputStream is = (code >= 200 && code < 300) ? con.getInputStream() : con.getErrorStream();
        String resp = new String(is.readAllBytes(), StandardCharsets.UTF_8);

        if (code < 200 || code >= 300) {
            throw new RuntimeException("Gemini API lỗi HTTP " + code + ": " + resp);
        }
        return resp;
    }

    /**
     * Parse thô: nối tất cả "text":"..." trong parts của candidate đầu tiên.
     * (Đủ dùng nhanh; nếu muốn chuẩn hơn mình sẽ đổi sang Gson/Jackson.)
     */
    private static String extractGeminiText(String json) {
        String key = "\"text\"";
        int idx = 0;
        StringBuilder out = new StringBuilder();

        while (true) {
            int k = json.indexOf(key, idx);
            if (k < 0) break;

            int colon = json.indexOf(':', k);
            if (colon < 0) break;

            int q1 = json.indexOf('"', colon + 1);
            if (q1 < 0) break;

            String s = readJsonString(json, q1);
            if (s != null && !s.isBlank()) {
                if (out.length() > 0) out.append("\n");
                out.append(s);
            }

            idx = q1 + 1;
        }

        return out.length() == 0 ? null : out.toString();
    }

    // đọc chuỗi JSON bắt đầu tại dấu quote "
    private static String readJsonString(String json, int quotePos) {
        StringBuilder sb = new StringBuilder();
        boolean esc = false;

        for (int i = quotePos + 1; i < json.length(); i++) {
            char c = json.charAt(i);

            if (esc) {
                switch (c) {
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    default -> sb.append(c);
                }
                esc = false;
                continue;
            }

            if (c == '\\') { esc = true; continue; }
            if (c == '"') return sb.toString();

            sb.append(c);
        }
        return null;
    }

    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
    }
}
