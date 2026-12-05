package vn.edu.uet.learning;

import java.time.*;
import java.util.*;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

// Seeds before the web server starts listening, so the first login after a fresh start cannot race the demo accounts.
@Component
class DemoData implements SmartInitializingSingleton {
    final TransactionTemplate tx;
    final LearningService service;
    final boolean enabled;
    final ProfileRepository profiles;
    final AccountRepository accounts;
    final CaregiverLinkRepository caregivers;
    final SchoolClassRepository classes;
    final ClassMemberRepository members;
    final PasswordEncoder encoder;
    final String demoPassword;
    final Catalog catalog;
    DemoData(LearningService service, ProfileRepository profiles, AccountRepository accounts, CaregiverLinkRepository caregivers,
             SchoolClassRepository classes, ClassMemberRepository members, PasswordEncoder encoder, Catalog catalog,
             PlatformTransactionManager transactions, @Value("${app.seed-demo}") boolean enabled, @Value("${app.demo-password}") String demoPassword) {
        this.service = service; this.profiles = profiles; this.accounts = accounts; this.caregivers = caregivers;
        this.classes = classes; this.members = members; this.encoder = encoder; this.catalog = catalog;
        this.tx = new TransactionTemplate(transactions); this.enabled = enabled; this.demoPassword = demoPassword;
    }
    @Override public void afterSingletonsInstantiated() { run(); }
    void run() {
        if (enabled) tx.executeWithoutResult(status -> seed());
    }
    private void seed() {
        // Checked per account, not with the profile check below: databases from before F02 already have profiles but no accounts.
        // The password applies only when an account is first created; changing DEMO_PASSWORD later does not reset it.
        account("parent", "Phụ huynh mẫu", Account.PARENT);
        account("other-parent", "Phụ huynh kiểm tra cách ly", Account.PARENT);
        account("teacher", "Giáo viên mẫu", Account.TEACHER);
        boolean fresh = profiles.count() == 0;
        if (fresh) profiles.saveAll(List.of(
            new Profile("new", "parent", "Bạn Mây", "Hồ sơ mới • chưa có dữ liệu"),
            new Profile("practice", "parent", "Bạn Sóc", "Dữ liệu mô phỏng • cần củng cố"),
            new Profile("advance", "parent", "Bạn Nắng", "Dữ liệu mô phỏng • có thể thử mức mở rộng"),
            new Profile("private", "other-parent", "Hồ sơ riêng", "Dùng kiểm tra phân quyền")));
        // Profiles from databases older than V3 had no accounts when the migration copied owners, so link them here.
        // Only profiles with no caregiver at all are touched; existing links are never changed.
        for (var p : profiles.findAll()) {
            if (!caregivers.existsByProfileId(p.id))
                accounts.findByUsername(p.owner).ifPresent(a -> caregivers.save(new CaregiverLink(a.id, p.id)));
        }
        if (fresh) {
            for (String id : List.of("practice", "advance")) {
                for (var lesson : catalog.activeLessons().stream().filter(l -> l.skill().equals("DETAIL") && l.level().equals("BASIC")).toList()) {
                    var choices = lesson.questions().stream().map(q -> new LearningService.Choice(q.id(), q.version(),
                        id.equals("advance") ? q.correctIndex() : (q.correctIndex() + 1) % q.options().size())).toList();
                    service.submit(id, "parent", new LearningService.SubmitRequest(UUID.randomUUID(), lesson.id(), LearningService.Mode.TEXT, LearningService.Assistance.NONE, choices));
                }
            }
        }
        if (classes.count() == 0) accounts.findByUsername("teacher").ifPresent(teacher -> {
            var demoClass = classes.save(new SchoolClass("Lớp 3A (mô phỏng)", teacher.id));
            for (String id : List.of("practice", "advance"))
                if (profiles.existsById(id)) members.save(new ClassMember(demoClass.id, id));
        });
    }
    private void account(String username, String displayName, String role) {
        if (accounts.findByUsername(username).isEmpty())
            accounts.save(new Account(username, encoder.encode(demoPassword), displayName, role));
    }
}
