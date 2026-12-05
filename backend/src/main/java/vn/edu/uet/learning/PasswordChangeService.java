package vn.edu.uet.learning;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static vn.edu.uet.learning.LearningService.error;

@Service
class PasswordChangeService {
    private final EntityManager entities;
    private final PasswordEncoder encoder;

    PasswordChangeService(EntityManager entities, PasswordEncoder encoder) {
        this.entities = entities;
        this.encoder = encoder;
    }

    @Transactional
    public void change(String username, String currentPassword, String newPassword) {
        String accepted = AccountInputs.newPassword(newPassword);
        Account account = entities.createQuery("select a from Account a where a.username = :username", Account.class)
            .setParameter("username", username).setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList().stream()
            .filter(a -> a.enabled).findFirst()
            .orElseThrow(() -> error(HttpStatus.UNAUTHORIZED, "Tài khoản không còn hoạt động."));
        if (currentPassword == null || currentPassword.getBytes(StandardCharsets.UTF_8).length > 72
                || !encoder.matches(currentPassword, account.passwordHash)) {
            throw error(HttpStatus.BAD_REQUEST, "Mật khẩu hiện tại không chính xác.");
        }
        account.passwordHash = encoder.encode(accepted);
    }
}
