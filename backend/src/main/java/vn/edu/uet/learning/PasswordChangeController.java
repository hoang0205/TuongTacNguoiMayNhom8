package vn.edu.uet.learning;

import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/me/password")
class PasswordChangeController {
    record Input(String currentPassword, String newPassword) {}

    private final PasswordChangeService passwords;

    PasswordChangeController(PasswordChangeService passwords) { this.passwords = passwords; }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void change(@RequestBody Input input, Principal user) {
        passwords.change(user.getName(), input.currentPassword(), input.newPassword());
    }
}
