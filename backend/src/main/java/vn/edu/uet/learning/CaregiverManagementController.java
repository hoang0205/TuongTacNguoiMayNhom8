package vn.edu.uet.learning;

import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/profiles/{profileId}/caregivers")
class CaregiverManagementController {
    private final AdminAccess access;
    private final CaregiverManagementService caregivers;

    CaregiverManagementController(AdminAccess access, CaregiverManagementService caregivers) {
        this.access = access;
        this.caregivers = caregivers;
    }

    @GetMapping
    List<CaregiverManagementService.CaregiverView> list(@PathVariable String profileId, Principal user) {
        access.requireAdmin(user.getName());
        return caregivers.list(profileId);
    }

    @PutMapping("/{accountId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void link(@PathVariable String profileId, @PathVariable long accountId, Principal user) {
        access.requireAdmin(user.getName());
        caregivers.link(profileId, accountId);
    }

    @DeleteMapping("/{accountId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void unlink(@PathVariable String profileId, @PathVariable long accountId, Principal user) {
        access.requireAdmin(user.getName());
        caregivers.unlink(profileId, accountId);
    }
}
