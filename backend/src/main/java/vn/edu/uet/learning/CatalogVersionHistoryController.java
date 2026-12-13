package vn.edu.uet.learning;

import java.security.Principal;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
class CatalogVersionHistoryController {
    record Revision(int version, boolean archived) {}

    private final AdminAccess access;
    private final Catalog catalog;
    private final JdbcTemplate jdbc;

    CatalogVersionHistoryController(AdminAccess access, Catalog catalog, JdbcTemplate jdbc) {
        this.access = access;
        this.catalog = catalog;
        this.jdbc = jdbc;
    }

    @GetMapping("/api/admin/lessons/{id}/versions")
    List<Revision> list(@PathVariable String id, Principal user) {
        access.requireAdmin(user.getName());
        var versions = jdbc.query("""
            select edition, archived from lesson_catalog_revisions where lesson_id = ? order by edition desc
            """, (row, index) -> new Revision(row.getInt("edition"), row.getBoolean("archived")), id);
        if (versions.isEmpty() || versions.get(versions.size() - 1).version() != 1) {
            // The bundled first edition is resolved by Catalog and has no database row.
            var initial = catalog.edition(id, 1);
            versions.add(new Revision(initial.version(), initial.archived()));
        }
        return versions;
    }
}
