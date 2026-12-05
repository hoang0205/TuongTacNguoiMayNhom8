package vn.edu.uet.learning;

import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/accounts")
class AccountManagementController {
    private final AdminAccess access;
    private final AccountManagementService accounts;

    AccountManagementController(AdminAccess access, AccountManagementService accounts) {
        this.access = access;
        this.accounts = accounts;
    }

    @GetMapping
    List<AccountManagementService.AccountView> list(Principal user) {
        access.requireAdmin(user.getName());
        return accounts.list();
    }

    @GetMapping("/{id}")
    AccountManagementService.AccountView detail(@PathVariable long id, Principal user) {
        access.requireAdmin(user.getName());
        return accounts.detail(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    AccountManagementService.AccountView create(@RequestBody AccountManagementService.CreateInput input, Principal user) {
        access.requireAdmin(user.getName());
        return accounts.create(input);
    }

    @PatchMapping("/{id}")
    AccountManagementService.AccountView update(@PathVariable long id, @RequestBody AccountManagementService.UpdateInput input,
                                                 Principal user) {
        access.requireAdmin(user.getName());
        return accounts.update(id, input);
    }
}
