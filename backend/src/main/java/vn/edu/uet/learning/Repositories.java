package vn.edu.uet.learning;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;

interface ProfileRepository extends JpaRepository<Profile, String> {
    List<Profile> findByOwnerOrderById(String owner);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Profile p where p.id = :id")
    Optional<Profile> lockById(String id);
}
interface SubmissionRepository extends JpaRepository<Submission, Long> {
    Optional<Submission> findByProfileIdAndRequestId(String profileId, String requestId);
    long countByProfileId(String profileId);
}
interface AnswerRepository extends JpaRepository<Answer, Long> {
    List<Answer> findByProfileIdOrderByCreatedAtAscIdAsc(String profileId);
}
