package vn.edu.uet.learning;

import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/classes")
class ClassManagementController {
    private final AdminAccess access;
    private final ClassManagementService classes;

    ClassManagementController(AdminAccess access, ClassManagementService classes) {
        this.access = access;
        this.classes = classes;
    }

    @GetMapping
    List<ClassManagementService.ClassView> list(Principal user) {
        access.requireAdmin(user.getName());
        return classes.list();
    }

    @GetMapping("/{id}")
    ClassManagementService.ClassView detail(@PathVariable long id, Principal user) {
        access.requireAdmin(user.getName());
        return classes.detail(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ClassManagementService.ClassView create(@RequestBody ClassManagementService.Input input, Principal user) {
        access.requireAdmin(user.getName());
        return classes.create(input);
    }

    @PutMapping("/{id}")
    ClassManagementService.ClassView update(@PathVariable long id, @RequestBody ClassManagementService.Input input, Principal user) {
        access.requireAdmin(user.getName());
        return classes.update(id, input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id, Principal user) {
        access.requireAdmin(user.getName());
        classes.delete(id);
    }

    @PutMapping("/{id}/profiles/{profileId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void addMember(@PathVariable long id, @PathVariable String profileId, Principal user) {
        access.requireAdmin(user.getName());
        classes.addMember(id, profileId);
    }

    @DeleteMapping("/{id}/profiles/{profileId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeMember(@PathVariable long id, @PathVariable String profileId, Principal user) {
        access.requireAdmin(user.getName());
        classes.removeMember(id, profileId);
    }
}
