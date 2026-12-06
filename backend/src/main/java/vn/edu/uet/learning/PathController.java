package vn.edu.uet.learning;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profiles/{id}")
class PathController {
    private final PathService paths;
    private final PathSummaryService summaries;

    PathController(PathService paths, PathSummaryService summaries) {
        this.paths = paths;
        this.summaries = summaries;
    }

    @GetMapping("/path-state")
    ResponseEntity<PathService.StateView> state(@PathVariable String id, Principal user) {
        return paths.state(id, user.getName()).map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping("/path-state")
    PathService.StateView saveState(@PathVariable String id, @RequestBody PathService.StateInput input, Principal user) {
        return paths.saveState(id, user.getName(), input);
    }

    @ExceptionHandler(PathService.StateConflict.class)
    ResponseEntity<?> stateConflict(PathService.StateConflict e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(new PathService.ConflictView("Lộ trình vừa được thay đổi ở nơi khác. Hãy gộp với bản hiện tại.", e.current));
    }

    @PostMapping("/path-results")
    Map<String, Integer> saveResults(@PathVariable String id, @RequestBody List<PathService.ResultInput> input, Principal user) {
        return Map.of("inserted", paths.saveResults(id, user.getName(), input));
    }

    @GetMapping("/path-summary")
    PathSummaryService.Summary summary(@PathVariable String id, @RequestParam(required = false) String scope,
                                      @RequestParam(defaultValue = "1") String chapter, Principal user) {
        return summaries.summary(id, user.getName(), scope, chapter);
    }
}
