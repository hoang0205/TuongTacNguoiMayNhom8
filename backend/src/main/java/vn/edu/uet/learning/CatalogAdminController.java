package vn.edu.uet.learning;

import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/lessons")
class CatalogAdminController {
    record CreateInput(String id, Catalog.LessonInput lesson) {}
    record UpdateInput(Integer version, Catalog.LessonInput lesson) {}

    private final AdminAccess access;
    private final Catalog catalog;

    CatalogAdminController(AdminAccess access, Catalog catalog) {
        this.access = access;
        this.catalog = catalog;
    }

    @GetMapping
    List<Catalog.Edition> list(Principal user) {
        access.requireAdmin(user.getName());
        return catalog.latest();
    }

    @GetMapping("/{id}")
    Catalog.Edition detail(@PathVariable String id, Principal user) {
        access.requireAdmin(user.getName());
        return catalog.edition(id);
    }

    @GetMapping("/{id}/versions/{version}")
    Catalog.Edition version(@PathVariable String id, @PathVariable int version, Principal user) {
        access.requireAdmin(user.getName());
        return catalog.edition(id, version);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Catalog.Edition create(@RequestBody CreateInput input, Principal user) {
        access.requireAdmin(user.getName());
        return catalog.create(input.id(), input.lesson());
    }

    @PutMapping("/{id}")
    Catalog.Edition update(@PathVariable String id, @RequestBody UpdateInput input, Principal user) {
        access.requireAdmin(user.getName());
        return catalog.update(id, input.version(), input.lesson());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void archive(@PathVariable String id, @RequestParam Integer version, Principal user) {
        access.requireAdmin(user.getName());
        catalog.archive(id, version);
    }
}
