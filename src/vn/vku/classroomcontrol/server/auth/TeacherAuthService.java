package vn.vku.classroomcontrol.server.auth;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;

public class TeacherAuthService {

    // File nằm ở root project (cùng cấp src/)
    private static final Path FILE = Paths.get("teacher_accounts.txt");

    /** kiểm tra file tồn tại */
    public static boolean fileExists() {
        return Files.exists(FILE);
    }

    /** lấy đường dẫn tuyệt đối để debug */
    public static String getFilePath() {
        return FILE.toAbsolutePath().toString();
    }

    /** login: đúng thì trả về fullName, sai thì trả null
     *  format mỗi dòng: username|password|fullName
     *  dòng trống hoặc bắt đầu bằng # sẽ bỏ qua
     */
    public static String loginReturnName(String username, String password) {
        if (!fileExists()) return null;

        try {
            List<String> lines = Files.readAllLines(FILE, StandardCharsets.UTF_8);

            for (String line : lines) {
                if (line == null) continue;

                String s = line.trim();
                if (s.isEmpty() || s.startsWith("#")) continue;

                String[] p = s.split("\\|");
                if (p.length < 3) continue;

                String u = p[0].trim();
                String pw = p[1].trim();
                String fullName = p[2].trim();

                if (u.equals(username) && pw.equals(password)) {
                    return fullName;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }
}
