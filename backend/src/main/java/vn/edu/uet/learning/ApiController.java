package vn.edu.uet.learning;

import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import org.springframework.dao.DataIntegrityViolationException;
import java.security.Principal;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class ApiController {
    record RegisterRequest(String username, String password, String displayName, String role) {}
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]{3,32}$");

    final LearningService service;
    final ProfileRepository profiles;
    final AccountRepository accounts;
    final ProfileAccess access;
    final ProfileService profileService;
    final Catalog catalog;
    final PasswordEncoder encoder;
    final AccountManagementService accountManagement;
    final PracticeLessonService practiceLessons;
    record RenameInput(String displayName) {}
    ApiController(LearningService service, ProfileRepository profiles, AccountRepository accounts, ProfileAccess access,
                  ProfileService profileService, Catalog catalog, PasswordEncoder encoder,
                  AccountManagementService accountManagement, PracticeLessonService practiceLessons) {
        this.service = service; this.profiles = profiles; this.accounts = accounts; this.access = access;
        this.profileService = profileService; this.catalog = catalog; this.encoder = encoder;
        this.accountManagement = accountManagement; this.practiceLessons = practiceLessons;
    }
    @GetMapping("/health") Map<String, String> health() { return Map.of("status", "UP", "service", "Learning Analytics"); }
    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    Map<String, String> register(@RequestBody RegisterRequest input) {
        String username = input.username() == null ? "" : input.username().strip();
        if (!USERNAME_PATTERN.matcher(username).matches())
            throw LearningService.error(HttpStatus.BAD_REQUEST, "Tên đăng nhập dài 3–32 ký tự, chỉ gồm chữ, số, dấu chấm, gạch dưới hoặc gạch nối.");
        String password = input.password() == null ? "" : input.password();
        if (password.length() < 6 || password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw LearningService.error(HttpStatus.BAD_REQUEST, "Mật khẩu cần ít nhất 6 ký tự và tối đa 72 byte UTF-8.");
        String displayName = input.displayName() == null ? "" : input.displayName().strip();
        if (displayName.length() > 40)
            throw LearningService.error(HttpStatus.BAD_REQUEST, "Tên hiển thị tối đa 40 ký tự.");
        String role = (input.role() == null || input.role().isBlank()) ? Account.PARENT : input.role().strip().toUpperCase(Locale.ROOT);
        if (!Account.PARENT.equals(role) && !Account.TEACHER.equals(role))
            throw LearningService.error(HttpStatus.BAD_REQUEST, "Vai trò chỉ chấp nhận phụ huynh hoặc giáo viên.");
        if (accounts.existsByUsernameIgnoreCase(username))
            throw LearningService.error(HttpStatus.CONFLICT, "Tên đăng nhập đã tồn tại. Hãy chọn tên khác.");
        try {
            var saved = accounts.saveAndFlush(new Account(username, encoder.encode(password), displayName.isEmpty() ? username : displayName, role));
            return Map.of("username", saved.username, "role", saved.role, "displayName", saved.displayName);
        } catch (DataIntegrityViolationException conflict) {
            throw LearningService.error(HttpStatus.CONFLICT, "Tên đăng nhập đã tồn tại. Hãy chọn tên khác.");
        }
    }
    @GetMapping("/me") Map<String, String> me(Principal user) {
        var a = accounts.findByUsername(user.getName()).orElseThrow();
        return Map.of("username", a.username, "role", a.role, "displayName", Objects.requireNonNullElse(a.displayName, a.username));
    }
    @PatchMapping("/me")
    AccountManagementService.AccountView rename(@RequestBody RenameInput input, Principal user) {
        return accountManagement.renameSelf(user.getName(), input.displayName());
    }
    @GetMapping("/profiles") List<Profile> profiles(Principal user) { return access.profilesOf(user.getName()); }
    @GetMapping("/profiles/archived") List<Profile> archivedProfiles(Principal user) { return profileService.archived(user.getName()); }
    @GetMapping("/profiles/{id}") Profile profile(@PathVariable String id, Principal user) { return profileService.detail(id, user.getName()); }
    @PostMapping("/profiles") @ResponseStatus(HttpStatus.CREATED)
    Profile createProfile(@RequestBody ProfileService.ProfileInput input, Principal user) { return profileService.create(user.getName(), input); }
    @PutMapping("/profiles/{id}")
    Profile updateProfile(@PathVariable String id, @RequestBody ProfileService.ProfileInput input, Principal user) { return profileService.update(id, user.getName(), input); }
    @DeleteMapping("/profiles/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void archiveProfile(@PathVariable String id, Principal user) { profileService.archive(id, user.getName()); }
    @PostMapping("/profiles/{id}/restore")
    Profile restoreProfile(@PathVariable String id, Principal user) { return profileService.restore(id, user.getName()); }
    @DeleteMapping("/profiles/{id}/purge") @ResponseStatus(HttpStatus.NO_CONTENT)
    void purgeProfile(@PathVariable String id, Principal user) { profileService.purge(id, user.getName()); }
    @GetMapping("/profiles/{id}/settings")
    ProfileSettings settings(@PathVariable String id, Principal user) { return profileService.settings(id, user.getName()); }
    @PutMapping("/profiles/{id}/settings")
    ProfileSettings updateSettings(@PathVariable String id, @RequestBody ProfileService.SettingsInput input, Principal user) {
        return profileService.updateSettings(id, user.getName(), input);
    }
    @PostMapping("/profiles/{id}/settings/reset")
    ProfileSettings resetSettings(@PathVariable String id, @RequestBody ProfileService.ResetSettingsInput input, Principal user) {
        return profileService.resetSettings(id, user.getName(), input);
    }
    @GetMapping("/classes") List<ProfileAccess.ClassSummary> classes(Principal user) { return access.classesOf(user.getName()); }
    @GetMapping("/classes/{id}/profiles") List<Profile> classProfiles(@PathVariable long id, Principal user) { return access.classProfiles(id, user.getName()); }
    @GetMapping("/classes/{id}/overview") LearningService.ClassOverview classOverview(@PathVariable long id, Principal user) { return service.classOverview(id, user.getName()); }
    @GetMapping("/lessons") List<Catalog.PublicLesson> lessons() { return catalog.activeLessons().stream().map(catalog::publicLesson).toList(); }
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
    PracticeLessonService.View assignPracticeLesson(@PathVariable String id, @PathVariable String lessonId,
            @RequestParam(required = false) Integer reviewedVersion, Principal user) {
        return practiceLessons.assign(id, user.getName(), lessonId, reviewedVersion);
    }
    @GetMapping("/profiles/{id}/progress") LearningService.Progress progress(@PathVariable String id, Principal user) { return service.progress(id, user.getName()); }
    @DeleteMapping("/profiles/{id}/progress") @ResponseStatus(HttpStatus.NO_CONTENT)
    void resetProgress(@PathVariable String id, Principal user) { service.resetProgress(id, user.getName()); }
    @PostMapping("/profiles/{id}/submissions") LearningService.SubmitResult submit(@PathVariable String id, @Valid @RequestBody LearningService.SubmitRequest request, Principal user) {
        return service.submit(id, user.getName(), request);
    }
}
