package vn.edu.uet.learning;

import jakarta.validation.Valid;
import java.security.Principal;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class ApiController {
    final LearningService service;
    final ProfileRepository profiles;
    final Catalog catalog;
    ApiController(LearningService service, ProfileRepository profiles, Catalog catalog) {
        this.service = service; this.profiles = profiles; this.catalog = catalog;
    }
    @GetMapping("/health") Map<String, String> health() { return Map.of("status", "UP", "service", "Learning Analytics"); }
    @GetMapping("/me") Map<String, String> me(Principal user) { return Map.of("username", user.getName(), "role", "PARENT"); }
    @GetMapping("/profiles") List<Profile> profiles(Principal user) { return profiles.findByOwnerOrderById(user.getName()); }
    @GetMapping("/lessons") List<Catalog.PublicLesson> lessons() { return catalog.lessons.stream().map(catalog::publicLesson).toList(); }
    @GetMapping("/lessons/{id}") Catalog.PublicLesson lesson(@PathVariable String id) { return catalog.publicLesson(catalog.get(id)); }
    @GetMapping("/profiles/{id}/progress") LearningService.Progress progress(@PathVariable String id, Principal user) { return service.progress(id, user.getName()); }
    @PostMapping("/profiles/{id}/submissions") LearningService.SubmitResult submit(@PathVariable String id, @Valid @RequestBody LearningService.SubmitRequest request, Principal user) {
        return service.submit(id, user.getName(), request);
    }
}
