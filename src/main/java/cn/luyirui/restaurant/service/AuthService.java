package cn.luyirui.restaurant.service;

import cn.luyirui.restaurant.mapper.StaffMapper;
import cn.luyirui.restaurant.pojo.Staff;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * 登录校验。
 *
 * <p>库里存的是 SHA-256 十六进制，登录时把输入的明文同样算一遍再比对，
 * 明文密码不落库、也不进日志。
 *
 * <p>已知缺口：SHA-256 不加盐、算得快，抵抗不了彩虹表和暴力破解。
 * 生产环境应使用 bcrypt / Argon2。这里的选择是"够用且不误导"，
 * 而不是"安全"——README 的已知缺口里写明了这一点。
 */
@Service
public class AuthService {

    private final StaffMapper staffMapper;

    public AuthService(StaffMapper staffMapper) {
        this.staffMapper = staffMapper;
    }

    /** 校验通过返回员工对象，否则返回 null（不区分"用户不存在"和"密码错"）。 */
    public Staff login(String username, String rawPassword) {
        if (username == null || username.isEmpty() || rawPassword == null || rawPassword.isEmpty()) {
            return null;
        }
        Staff staff = staffMapper.findByUsername(username.trim());
        if (staff == null) {
            return null;
        }
        String hashed = sha256(rawPassword);
        if (hashed == null || !hashed.equalsIgnoreCase(staff.getPasswordHash())) {
            return null;
        }
        return staff;
    }

    static String sha256(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            return null;
        }
    }
}
