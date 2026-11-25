package vn.edu.uet.learning;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;

interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByUsername(String username);
}
interface ProfileSettingsRepository extends JpaRepository<ProfileSettings, String> {}
interface CaregiverLinkRepository extends JpaRepository<CaregiverLink, Long> {
    @Query("select count(l) from CaregiverLink l, Profile p where l.profileId = p.id and l.accountId = :accountId and p.archived = false")
    long countActiveByAccountId(Long accountId);
    boolean existsByAccountIdAndProfileId(Long accountId, String profileId);
    boolean existsByProfileId(String profileId);
}
interface SchoolClassRepository extends JpaRepository<SchoolClass, Long> {
    List<SchoolClass> findByTeacherAccountIdOrderById(Long teacherAccountId);
}
interface ClassMemberRepository extends JpaRepository<ClassMember, Long> {
    @Query("select count(m) from ClassMember m, Profile p where m.profileId = p.id and m.classId = :classId and p.archived = false")
    long countActiveByClassId(Long classId);
    @Query("select count(m) > 0 from ClassMember m, SchoolClass c where m.classId = c.id and c.teacherAccountId = :teacherId and m.profileId = :profileId")
    boolean taughtBy(Long teacherId, String profileId);
}
interface ProfileRepository extends JpaRepository<Profile, String> {
    @Query("select p from Profile p, CaregiverLink l where l.profileId = p.id and l.accountId = :accountId and p.archived = false order by p.id")
    List<Profile> findForCaregiver(Long accountId);
    @Query("select p from Profile p, ClassMember m where m.profileId = p.id and m.classId = :classId and p.archived = false order by p.id")
    List<Profile> findInClass(Long classId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Profile p where p.id = :id and p.archived = false")
    Optional<Profile> lockById(String id);
}
interface SubmissionRepository extends JpaRepository<Submission, Long> {
    Optional<Submission> findByProfileIdAndRequestId(String profileId, String requestId);
    long countByProfileId(String profileId);
    // Submissions the server finished scoring, oldest first.
    List<Submission> findByProfileIdAndResultIsNotNullOrderByIdAsc(String profileId);
}
interface AnswerRepository extends JpaRepository<Answer, Long> {
    List<Answer> findByProfileIdOrderByCreatedAtAscIdAsc(String profileId);
}
