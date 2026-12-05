package vn.edu.uet.learning;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;

interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByUsername(String username);
    boolean existsByUsernameIgnoreCase(String username);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.username = :username")
    Optional<Account> lockByUsername(String username);
}
interface ProfileSettingsRepository extends JpaRepository<ProfileSettings, String> {}
interface CaregiverLinkRepository extends JpaRepository<CaregiverLink, Long> {
    @Query("select count(l) from CaregiverLink l, Profile p where l.profileId = p.id and l.accountId = :accountId and p.archived = false")
    long countActiveByAccountId(Long accountId);
    boolean existsByAccountIdAndProfileId(Long accountId, String profileId);
    boolean existsByProfileId(String profileId);
    boolean existsByAccountId(Long accountId);
    void deleteByProfileId(String profileId);
}
interface SchoolClassRepository extends JpaRepository<SchoolClass, Long> {
    List<SchoolClass> findByTeacherAccountIdOrderById(Long teacherAccountId);
}
interface ClassMemberRepository extends JpaRepository<ClassMember, Long> {
    void deleteByProfileId(String profileId);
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
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Profile p where p.id = :id")
    Optional<Profile> lockIncludingArchived(String id);
    List<Profile> findByOwnerAndArchivedTrueOrderById(String owner);
    boolean existsByOwner(String owner);
}
interface SubmissionRepository extends JpaRepository<Submission, Long> {
    @Modifying
    @Query("delete from Submission s where s.profileId = :profileId")
    void deleteByProfileId(String profileId);
    @Modifying
    @Query(value = """
        insert into retired_submission_requests (profile_id, request_id)
        select profile_id, request_id from submissions where profile_id = :profileId
        """, nativeQuery = true)
    void retireRequests(String profileId);
    @Query(value = """
        select count(*) from retired_submission_requests where profile_id = :profileId and request_id = :requestId
        """, nativeQuery = true)
    long countRetiredRequest(String profileId, String requestId);
    Optional<Submission> findByProfileIdAndRequestId(String profileId, String requestId);
    long countByProfileId(String profileId);
    // Submissions the server finished scoring, oldest first.
    List<Submission> findByProfileIdAndResultIsNotNullOrderByIdAsc(String profileId);
}
interface AnswerRepository extends JpaRepository<Answer, Long> {
    @Modifying
    @Query("delete from Answer a where a.profileId = :profileId")
    void deleteByProfileId(String profileId);
    List<Answer> findByProfileIdOrderByCreatedAtAscIdAsc(String profileId);
}
