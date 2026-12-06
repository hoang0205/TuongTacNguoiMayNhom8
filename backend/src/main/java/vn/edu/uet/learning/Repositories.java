package vn.edu.uet.learning;

import java.time.Instant;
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
interface PracticeLessonRepository extends JpaRepository<PracticeLesson, String> {
    List<PracticeLesson> findByProfileIdOrderByCreatedAtDescId(String profileId);
    Optional<PracticeLesson> findByIdAndProfileId(String id, String profileId);
    @Modifying
    @Query("delete from PracticeLesson p where p.profileId = :profileId")
    void deleteByProfileId(String profileId);
}
interface PathStateRepository extends JpaRepository<PathState, String> {}
interface PathResultRepository extends JpaRepository<PathResult, Long> {
    @Modifying
    @Query("delete from PathResult r where r.profileId = :profileId")
    void deleteByProfileId(String profileId);
    @Query("select r.clientId from PathResult r where r.profileId = :profileId and r.clientId in :clientIds")
    List<String> existingClientIds(String profileId, Collection<String> clientIds);

    @Query("""
        select distinct r.sessionBaseNumber from PathResult r
        where r.profileId = :profileId and r.sessionInserted = true and r.sessionBaseNumber between 1 and 8
        """)
    List<Integer> insertedSessions(String profileId);

    List<PathResult> findByProfileIdAndDayBetweenOrderByDayAscIdAsc(String profileId, long from, long to);

    @Query("""
        select r from PathResult r where r.profileId = :profileId and
          (r.sessionBaseNumber between 1 and 8 or (r.sessionBaseNumber is null and r.sessionIndex < :sessionCount))
        order by r.day, r.id
        """)
    List<PathResult> chapterOne(String profileId, int sessionCount);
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
    List<Submission> findByProfileIdAndResultIsNotNullOrderByIdAsc(String profileId);
    interface LessonAttempts {
        String getLessonId();
        long getLatestId();
        long getAttempts();
    }

    interface ScoredSubmission {
        long getId();
        String getResult();
    }

    @Query("""
        select s.lessonId as lessonId, max(s.id) as latestId, count(s) as attempts
        from Submission s
        where s.profileId = :profileId and s.result is not null
        group by s.lessonId
        order by min(s.id)
        """)
    List<LessonAttempts> lessonAttempts(String profileId);

    @Query("""
        select s.createdAt from Submission s
        where s.profileId = :profileId and s.createdAt >= :start and s.createdAt < :end
          and s.result is not null
        """)
    List<Instant> completionTimes(String profileId, Instant start, Instant end);

    @Query("select s.id as id, s.result as result from Submission s where s.id in :ids")
    List<ScoredSubmission> scoredSubmissions(Collection<Long> ids);
}

interface AnswerRepository extends JpaRepository<Answer, Long> {
    @Modifying
    @Query("delete from Answer a where a.profileId = :profileId")
    void deleteByProfileId(String profileId);
    List<Answer> findByProfileIdOrderByCreatedAtAscIdAsc(String profileId);
    long countByProfileId(String profileId);

    interface AssistanceCount {
        String getAssistance();
        long getTotal();
        long getCorrect();
    }

    interface MetricCount {
        String getSkill();
        String getLevel();
        String getMode();
        long getTotal();
        long getCorrect();
    }

    @Query("""
        select a.assistance as assistance, count(a) as total,
               sum(case when a.correct = true then 1 else 0 end) as correct
        from Answer a
        where a.profileId = :profileId
        group by a.assistance
        """)
    List<AssistanceCount> countByAssistance(String profileId);

    // An older answer of any assistance level excludes a retry, even if the older answer is outside the window.
    @Query("""
        select a.skill as skill, a.level as level, a.mode as mode,
               count(a) as total, sum(case when a.correct = true then 1 else 0 end) as correct
        from Answer a
        where a.profileId = :profileId and a.assistance = 'NONE' and a.createdAt >= :since
          and not exists (
            select 1 from Answer earlier
            where earlier.profileId = a.profileId and earlier.questionId = a.questionId and earlier.version = a.version
              and (earlier.createdAt < a.createdAt or (earlier.createdAt = a.createdAt and earlier.id < a.id))
          )
        group by a.skill, a.level, a.mode
        order by a.skill, a.level, a.mode
        """)
    List<MetricCount> countEligibleFirstAnswers(String profileId, Instant since);
}
