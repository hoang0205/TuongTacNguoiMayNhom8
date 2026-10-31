package vn.edu.uet.learning;

import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class DemoData implements CommandLineRunner {
    final LearningService service;
    final boolean enabled;
    final ProfileRepository profiles;
    final Catalog catalog;
    DemoData(LearningService service, ProfileRepository profiles, Catalog catalog, @Value("${app.seed-demo}") boolean enabled) {
        this.service = service; this.profiles = profiles; this.catalog = catalog; this.enabled = enabled;
    }
    @Override @Transactional
    public void run(String... args) {
        if (!enabled || profiles.count() > 0) return;
        profiles.saveAll(List.of(
            new Profile("new", "parent", "Bạn Mây", "Hồ sơ mới • chưa có dữ liệu"),
            new Profile("practice", "parent", "Bạn Sóc", "Dữ liệu mô phỏng • cần củng cố"),
            new Profile("advance", "parent", "Bạn Nắng", "Dữ liệu mô phỏng • có thể thử mức mở rộng"),
            new Profile("private", "other-parent", "Hồ sơ riêng", "Dùng kiểm tra phân quyền")));
        for (String id : List.of("practice", "advance")) {
            for (var lesson : catalog.lessons.stream().filter(l -> l.skill().equals("DETAIL") && l.level().equals("BASIC")).toList()) {
                var choices = lesson.questions().stream().map(q -> new LearningService.Choice(q.id(), q.version(),
                    id.equals("advance") ? q.correctIndex() : (q.correctIndex() + 1) % q.options().size())).toList();
                service.submit(id, "parent", new LearningService.SubmitRequest(UUID.randomUUID(), lesson.id(), LearningService.Mode.TEXT, LearningService.Assistance.NONE, choices));
            }
        }
    }
}
