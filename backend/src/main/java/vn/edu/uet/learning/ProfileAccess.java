package vn.edu.uet.learning;

import static vn.edu.uet.learning.LearningService.error;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

// Single place that decides who may read or change a learner profile (F03).
// Caregivers read and write; a teacher only reads profiles in the classes they teach.
@Component
class ProfileAccess {
    record ClassSummary(long id, String name, long profileCount) {}

    final AccountRepository accounts;
    final ProfileRepository profiles;
    final CaregiverLinkRepository caregivers;
    final SchoolClassRepository classes;
    final ClassMemberRepository members;
    ProfileAccess(AccountRepository accounts, ProfileRepository profiles, CaregiverLinkRepository caregivers,
                  SchoolClassRepository classes, ClassMemberRepository members) {
        this.accounts = accounts; this.profiles = profiles; this.caregivers = caregivers; this.classes = classes; this.members = members;
    }
    Account account(String username) {
        return accounts.findByUsername(username).orElseThrow(() -> error(HttpStatus.UNAUTHORIZED, "Tài khoản không còn tồn tại."));
    }
    void checkRead(String profileId, String username) {
        requireProfile(profileId);
        var a = account(username);
        if (isCaregiver(a, profileId) || teaches(a, profileId)) return;
        throw error(HttpStatus.FORBIDDEN, "Bạn không được truy cập hồ sơ này.");
    }
    void checkWrite(String profileId, String username) {
        requireProfile(profileId);
        var a = account(username);
        if (isCaregiver(a, profileId)) return;
        if (teaches(a, profileId)) throw error(HttpStatus.FORBIDDEN, "Giáo viên chỉ xem tiến độ, không làm bài hay sửa hồ sơ của học sinh.");
        throw error(HttpStatus.FORBIDDEN, "Bạn không được truy cập hồ sơ này.");
    }
    List<Profile> profilesOf(String username) { return profiles.findForCaregiver(account(username).id); }
    List<ClassSummary> classesOf(String username) {
        return classes.findByTeacherAccountIdOrderById(account(username).id).stream()
            .map(c -> new ClassSummary(c.id, c.name, members.countActiveByClassId(c.id))).toList();
    }
    SchoolClass requireClass(long classId, String username) {
        var c = classes.findById(classId).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy lớp."));
        if (!c.teacherAccountId.equals(account(username).id)) throw error(HttpStatus.FORBIDDEN, "Bạn không phụ trách lớp này.");
        return c;
    }
    List<Profile> classProfiles(long classId, String username) {
        requireClass(classId, username);
        return profiles.findInClass(classId);
    }
    private boolean isCaregiver(Account a, String profileId) { return caregivers.existsByAccountIdAndProfileId(a.id, profileId); }
    private boolean teaches(Account a, String profileId) { return Account.TEACHER.equals(a.role) && members.taughtBy(a.id, profileId); }
    private void requireProfile(String profileId) {
        var p = profiles.findById(profileId).filter(it -> !it.archived);
        if (p.isEmpty()) throw error(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ.");
    }
}
