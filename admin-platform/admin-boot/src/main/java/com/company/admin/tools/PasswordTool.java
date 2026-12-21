package com.company.admin.tools;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 密码工具：生成 BCrypt 密文，用于初始化数据或重置密码。
 *
 * <pre>
 * cd admin-platform
 * mvn -q -pl admin-boot exec:java -Dexec.mainClass=com.company.admin.tools.PasswordTool -Dexec.args=admin123
 * </pre>
 */
public final class PasswordTool {

    private PasswordTool() {
    }

    public static void main(String[] args) {
        String raw = args.length > 0 ? args[0] : "admin123";
        String encoded = new BCryptPasswordEncoder().encode(raw);
        System.out.println("明文: " + raw);
        System.out.println("密文: " + encoded);
    }
}
