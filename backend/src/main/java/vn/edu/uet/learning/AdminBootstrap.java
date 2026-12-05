package vn.edu.uet.learning;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class AdminBootstrap implements ApplicationRunner {
    private final AccountRepository accounts;
    private final PasswordEncoder encoder;
    private final String username;
    private final String password;

    AdminBootstrap(AccountRepository accounts, PasswordEncoder encoder,
                   @Value("${app.admin.username:}") String username,
                   @Value("${app.admin.password:}") String password) {
        this.accounts = accounts;
        this.encoder = encoder;
        this.username = username;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (username.isEmpty() && password.isEmpty()) return;
        String name = AccountInputs.username(username);
        Account existing = accounts.findByUsername(name).orElse(null);
        if (existing == null) {
            accounts.save(new Account(name, encoder.encode(AccountInputs.newPassword(password)), "Quản trị viên", AdminAccess.ADMIN));
        } else if (!AdminAccess.ADMIN.equals(existing.role)) {
            throw new IllegalStateException("Tên tài khoản quản trị đã được dùng cho vai trò khác.");
        }
    }
}
