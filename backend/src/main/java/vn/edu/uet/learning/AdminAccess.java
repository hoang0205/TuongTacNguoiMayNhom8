package vn.edu.uet.learning;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import static vn.edu.uet.learning.LearningService.error;

@Component
class AdminAccess {
    static final String ADMIN = "ADMIN";

    private final ProfileAccess access;

    AdminAccess(ProfileAccess access) { this.access = access; }

    void requireAdmin(String username) {
        Account account = access.account(username);
        if (!account.enabled || !ADMIN.equals(account.role)) {
            throw error(HttpStatus.FORBIDDEN, "Chức năng này dành cho quản trị viên.");
        }
    }
}
