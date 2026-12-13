package vn.edu.hcmute.uteshop;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class InitialData implements ApplicationRunner {
    private final RoleRepository roles;
    private final AccountRepository accounts;
    private final AccountMapper mapper;
    private final PasswordEncoder encoder;
    private final boolean demo;
    private final String adminEmail;
    private final String adminUsername;
    private final String adminPassword;

    InitialData(RoleRepository roles, AccountRepository accounts, AccountMapper mapper, PasswordEncoder encoder,
                @Value("${app.demo.enabled:false}") boolean demo,
                @Value("${app.admin.email}") String adminEmail,
                @Value("${app.admin.username}") String adminUsername,
                @Value("${app.admin.password}") String adminPassword) {
        this.roles = roles;
        this.accounts = accounts;
        this.mapper = mapper;
        this.encoder = encoder;
        this.demo = demo;
        this.adminEmail = adminEmail.strip().toLowerCase(Locale.ROOT);
        this.adminUsername = adminUsername.strip().toLowerCase(Locale.ROOT);
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        boolean firstRun = roles.count() == 0;
        Role user = role("ROLE_USER");
        Role admin = role("ROLE_ADMIN");
        if (demo && firstRun) {
            create(new Identity("admin", "admin@uteshop.test", "Quản trị viên", "/images/admin.png"),
                    "Demo@12345", admin);
            create(new Identity("user01", "user01@uteshop.test", "Người dùng mẫu", "/images/member.png"),
                    "Demo@12345", user);
        }
        if (!adminEmail.isBlank() && !accounts.existsByEmail(adminEmail)) {
            if (adminPassword.length() < 8 || adminPassword.getBytes(StandardCharsets.UTF_8).length > 72
                    || !adminUsername.matches("[a-z0-9._-]{3,50}") || !adminEmail.contains("@")) {
                throw new IllegalStateException("Kiểm tra ADMIN_EMAIL, ADMIN_USERNAME và ADMIN_PASSWORD (8 ký tự trở lên, tối đa 72 byte).");
            }
            create(new Identity(adminUsername, adminEmail, "Quản trị viên", null), adminPassword, admin);
        }
    }

    private Role role(String name) {
        return roles.findByName(name).orElseGet(() -> roles.save(new Role(name)));
    }

    private void create(Identity identity, String password, Role role) {
        if (!accounts.existsByEmail(identity.email())) {
            Account account = mapper.toEntity(identity);
            account.setEnabled(true);
            account.setRole(role);
            account.setPassword(encoder.encode(password));
            accounts.save(account);
        }
    }
}
