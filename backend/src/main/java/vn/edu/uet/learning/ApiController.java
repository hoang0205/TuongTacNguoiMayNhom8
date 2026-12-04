package vn.edu.uet.learning;

import jakarta.validation.Valid;
import java.security.Principal;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class ApiController {
    final LearningService service;
    final ProfileRepository profiles;
    final AccountRepository accounts;
    final ProfileAccess access;
    final ProfileService profileService;
    final Catalog catalog;
    final PracticeLessonService practiceLessons;
    ApiController(LearningService service, ProfileRepository profiles, AccountRepository accounts, ProfileAccess access,
                  ProfileService profileService, Catalog catalog, PracticeLessonService practiceLessons) {
        this.service = service; this.profiles = profiles; this.accounts = accounts; this.access = access;
        this.profileService = profileService; this.catalog = catalog; this.practiceLessons = practiceLessons;
    }
    @GetMapping("/health") Map<String, String> health() { return Map.of("status", "UP", "service", "Learning Analytics"); }
    @GetMapping("/me") Map<String, String> me(Principal user) {
        var a = accounts.findByUsername(user.getName()).orElseThrow();
        return Map.of("username", a.username, "role", a.role, "displayName", Objects.requireNonNullElse(a.displayName, a.username));
    }
    @GetMapping("/profiles") List<Profile> profiles(Principal user) { return access.profilesOf(user.getName()); }
    @PostMapping("/profiles") @ResponseStatus(HttpStatus.CREATED)
    Profile createProfile(@RequestBody ProfileService.ProfileInput input, Principal user) { return profileService.create(user.getName(), input); }
    @PutMapping("/profiles/{id}")
    Profile updateProfile(@PathVariable String id, @RequestBody ProfileService.ProfileInput input, Principal user) { return profileService.update(id, user.getName(), input); }
    @GetMapping("/profiles/{id}/settings")
    ProfileSettings settings(@PathVariable String id, Principal user) { return profileService.settings(id, user.getName()); }
    @PutMapping("/profiles/{id}/settings")
    ProfileSettings updateSettings(@PathVariable String id, @RequestBody ProfileService.SettingsInput input, Principal user) {
        return profileService.updateSettings(id, user.getName(), input);
    }
    @GetMapping("/classes") List<ProfileAccess.ClassSummary> classes(Principal user) { return access.classesOf(user.getName()); }
    @GetMapping("/classes/{id}/profiles") List<Profile> classProfiles(@PathVariable long id, Principal user) { return access.classProfiles(id, user.getName()); }
    @GetMapping("/lessons") List<Catalog.PublicLesson> lessons() { return catalog.lessons.stream().map(catalog::publicLesson).toList(); }
    @GetMapping("/lessons/{id}") Catalog.PublicLesson lesson(@PathVariable String id) { return catalog.publicLesson(catalog.get(id)); }
    @GetMapping("/profiles/{id}/practice-lessons")
    List<PracticeLessonService.View> practiceLessons(@PathVariable String id,
            @RequestParam(defaultValue = "false") boolean authoring, Principal user) {
        return practiceLessons.list(id, user.getName(), authoring);
    }
    @PostMapping("/profiles/{id}/practice-lessons") @ResponseStatus(HttpStatus.CREATED)
    PracticeLessonService.View createPracticeLesson(@PathVariable String id,
            @RequestBody PracticeLessonService.Input input, Principal user) {
        return practiceLessons.create(id, user.getName(), input);
    }
    @PutMapping("/profiles/{id}/practice-lessons/{lessonId}")
    PracticeLessonService.View updatePracticeLesson(@PathVariable String id, @PathVariable String lessonId,
            @RequestBody PracticeLessonService.Edit input, Principal user) {
        return practiceLessons.update(id, user.getName(), lessonId, input);
    }
    @PostMapping("/profiles/{id}/practice-lessons/{lessonId}/assign")
    PracticeLessonService.View assignPracticeLesson(@PathVariable String id, @PathVariable String lessonId, Principal user) {
        return practiceLessons.assign(id, user.getName(), lessonId);
    }
    @GetMapping("/profiles/{id}/progress") LearningService.Progress progress(@PathVariable String id, Principal user) { return service.progress(id, user.getName()); }
    @PostMapping("/profiles/{id}/submissions") LearningService.SubmitResult submit(@PathVariable String id, @Valid @RequestBody LearningService.SubmitRequest request, Principal user) {
        return service.submit(id, user.getName(), request);
    }
}
