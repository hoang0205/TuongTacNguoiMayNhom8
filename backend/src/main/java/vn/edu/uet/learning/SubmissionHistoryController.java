package vn.edu.uet.learning;

import java.security.Principal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profiles/{id}/submissions")
class SubmissionHistoryController {
    private final SubmissionHistoryService history;

    SubmissionHistoryController(SubmissionHistoryService history) {
        this.history = history;
    }

    @GetMapping
    HistoryPage<SubmissionHistoryService.Entry> list(
        @PathVariable String id, Principal user,
        @RequestParam(required = false) String lessonId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return history.list(id, user.getName(), lessonId, from, to, page, size);
    }

    @GetMapping("/{submissionId}")
    SubmissionHistoryService.Detail detail(@PathVariable String id, @PathVariable long submissionId, Principal user) {
        return history.detail(id, user.getName(), submissionId);
    }
}
