package org.example.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 启动前检查必需的私密配置（数据库密码、JWT 密钥）。
 *
 * 这些值不允许写进仓库里的任何文件，只能来自环境变量或本机私有的 application-local.yml。
 * 缺少时给出明确的提示，而不是等到连接数据库、签发 token 时才报出难懂的错误。
 */
public class RequiredSecretsChecker implements EnvironmentPostProcessor {

    /** HS256 要求签名密钥至少 256 位，即 32 个字节 */
    static final int MIN_JWT_SECRET_BYTES = 32;

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        List<String> missing = new ArrayList<>();
        if (isBlank(environment.getProperty("DB_PASSWORD"))) {
            missing.add("DB_PASSWORD");
        }
        String jwtSecret = environment.getProperty("JWT_SECRET");
        if (isBlank(jwtSecret)) {
            missing.add("JWT_SECRET");
        } else if (jwtSecret.getBytes(StandardCharsets.UTF_8).length < MIN_JWT_SECRET_BYTES) {
            throw new IllegalStateException("JWT_SECRET 长度不足：HS256 要求至少 "
                    + MIN_JWT_SECRET_BYTES + " 个字符，当前只有 "
                    + jwtSecret.getBytes(StandardCharsets.UTF_8).length + " 个。");
        }
        if (!missing.isEmpty()) {
            throw new IllegalStateException("缺少必需的配置项：" + String.join("、", missing) + "。"
                    + "\n密码和密钥不能写在仓库里的文件中，请用下面任意一种方式提供："
                    + "\n  1) 在仓库根目录新建 application-local.yml（已被 .gitignore 忽略），按 .env.example 填写；"
                    + "\n  2) 启动前设置同名环境变量。"
                    + "\n具体步骤见 README「运行步骤」第 1 步。");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
