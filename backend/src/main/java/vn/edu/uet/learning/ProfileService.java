package vn.edu.uet.learning;

import static vn.edu.uet.learning.LearningService.error;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Creating and editing learner profiles and their settings (F04, F05). Access checks go through ProfileAccess.
@Service
class ProfileService {
    record ProfileInput(String name, String avatar, String ageGroup) {}
    record SettingsInput(String textSize, Boolean largeText, Boolean ttsEnabled, String goalSkill, String goalLevel,
                         Integer version, String readingSpeed, JsonNode voice, String sessionLength, JsonNode adultUnlockMinutes) {}

    static final int MAX_PROFILES = 10, MAX_NAME = 40;
    static final Set<String> AVATARS = Set.of("LILAC", "MINT", "PEACH", "PINK", "SKY", "SUN");
    static final Set<String> READING_SPEEDS = Set.of("SLOW", "NORMAL", "FAST");
    static final Set<String> SESSION_LENGTHS = Set.of("FULL", "SHORT");
    static final Set<Integer> UNLOCK_MINUTES = Set.of(5, 10, 30);
    static final Map<String, String> AGE_GROUPS = Map.of("6-7", "6–7 tuổi", "8-9", "8–9 tuổi", "10-11", "10–11 tuổi");
    static final Set<String> TEXT_SIZES = Set.of("SMALL", "MEDIUM", "LARGE");
    static final Set<String> SKILLS = Set.of("DETAIL", "SEQUENCE", "MAIN_IDEA"), LEVELS = Set.of("BASIC", "EXTENDED");

    final ProfileRepository profiles;
    final ProfileSettingsRepository settings;
    final CaregiverLinkRepository caregivers;
    final ProfileAccess access;
    ProfileService(ProfileRepository profiles, ProfileSettingsRepository settings, CaregiverLinkRepository caregivers, ProfileAccess access) {
        this.profiles = profiles; this.settings = settings; this.caregivers = caregivers; this.access = access;
    }

    @Transactional
    public Profile create(String username, ProfileInput in) {
        var account = access.account(username);
        if (!Account.PARENT.equals(account.role)) throw error(HttpStatus.FORBIDDEN, "Chỉ người chăm sóc mới tạo được hồ sơ cho trẻ.");
        if (caregivers.countByAccountId(account.id) >= MAX_PROFILES)
            throw error(HttpStatus.BAD_REQUEST, "Mỗi tài khoản có tối đa " + MAX_PROFILES + " hồ sơ.");
        var p = new Profile(UUID.randomUUID().toString(), username, null, null);
        p.simulated = false; p.createdAt = Instant.now();
        apply(p, in);
        profiles.save(p);
        caregivers.save(new CaregiverLink(account.id, p.id));
        settings.save(new ProfileSettings(p.id));
        return p;
    }
    @Transactional
    public Profile update(String profileId, String username, ProfileInput in) {
        access.checkWrite(profileId, username);
        var p = profiles.findById(profileId).orElseThrow();
        apply(p, in);
        return profiles.save(p);
    }
    @Transactional
    public ProfileSettings settings(String profileId, String username) {
        access.checkRead(profileId, username);
        return current(profileId);
    }
    @Transactional
    public ProfileSettings updateSettings(String profileId, String username, SettingsInput in) {
        access.checkWrite(profileId, username);
        if ((in.textSize() == null && in.largeText() == null) || in.ttsEnabled() == null || in.version() == null)
            throw error(HttpStatus.BAD_REQUEST, "Thiếu cỡ chữ, nghe đọc hoặc phiên bản cấu hình.");
        if (in.textSize() != null && !TEXT_SIZES.contains(in.textSize())) throw error(HttpStatus.BAD_REQUEST, "Cỡ chữ không hợp lệ.");
        if (in.goalSkill() != null && !SKILLS.contains(in.goalSkill())) throw error(HttpStatus.BAD_REQUEST, "Kỹ năng mục tiêu không hợp lệ.");
        if (in.goalLevel() != null && !LEVELS.contains(in.goalLevel())) throw error(HttpStatus.BAD_REQUEST, "Mức bài mục tiêu không hợp lệ.");
        if (in.readingSpeed() != null && !READING_SPEEDS.contains(in.readingSpeed()))
            throw error(HttpStatus.BAD_REQUEST, "Tốc độ đọc phải là SLOW, NORMAL hoặc FAST.");
        if (in.voice() != null && !in.voice().isNull() && (!in.voice().isTextual() || in.voice().textValue().length() > 80))
            throw error(HttpStatus.BAD_REQUEST, "Giọng đọc phải là chuỗi tối đa 80 ký tự hoặc null.");
        if (in.sessionLength() != null && !SESSION_LENGTHS.contains(in.sessionLength()))
            throw error(HttpStatus.BAD_REQUEST, "Độ dài buổi học phải là FULL hoặc SHORT.");
        var minutes = in.adultUnlockMinutes();
        if (minutes != null && (!minutes.isIntegralNumber() || !minutes.canConvertToInt() || !UNLOCK_MINUTES.contains(minutes.intValue())))
            throw error(HttpStatus.BAD_REQUEST, "Thời gian mở khóa người lớn phải là 5, 10 hoặc 30 phút.");
        var s = current(profileId);
        if (s.version != in.version()) throw error(HttpStatus.CONFLICT, "Cấu hình vừa được thay đổi ở nơi khác. Hãy tải lại rồi lưu lại.");
        // An older app sends only largeText: turning it off from LARGE means MEDIUM, otherwise the size is kept.
        s.textSize = in.textSize() != null ? in.textSize() : in.largeText() ? "LARGE" : "LARGE".equals(s.textSize) ? "MEDIUM" : s.textSize;
        s.largeText = "LARGE".equals(s.textSize); s.ttsEnabled = in.ttsEnabled(); s.goalSkill = in.goalSkill(); s.goalLevel = in.goalLevel();
        if (in.readingSpeed() != null) s.readingSpeed = in.readingSpeed();
        if (in.voice() != null) s.voice = in.voice().textValue();
        if (in.sessionLength() != null) s.sessionLength = in.sessionLength();
        if (minutes != null) s.adultUnlockMinutes = minutes.intValue();
        s.updatedAt = Instant.now();
        return settings.saveAndFlush(s);
    }
    // Profiles created after V4 always have settings; demo profiles seeded on a fresh database get defaults on first read.
    private ProfileSettings current(String profileId) {
        return settings.findById(profileId).orElseGet(() -> settings.save(new ProfileSettings(profileId)));
    }
    private void apply(Profile p, ProfileInput in) {
        String name = in.name() == null ? "" : in.name().strip();
        if (name.isEmpty() || name.length() > MAX_NAME) throw error(HttpStatus.BAD_REQUEST, "Tên gọi cần từ 1 đến " + MAX_NAME + " ký tự.");
        if (in.avatar() != null && !AVATARS.contains(in.avatar())) throw error(HttpStatus.BAD_REQUEST, "Biểu tượng không hợp lệ.");
        if (in.ageGroup() != null && !AGE_GROUPS.containsKey(in.ageGroup())) throw error(HttpStatus.BAD_REQUEST, "Nhóm tuổi không hợp lệ.");
        p.name = name; p.avatar = in.avatar(); p.ageGroup = in.ageGroup();
        // Demo profiles keep their explanatory description; real ones describe the age band.
        if (!p.simulated) p.description = in.ageGroup() == null ? "Hồ sơ học tập" : AGE_GROUPS.get(in.ageGroup());
    }
}
