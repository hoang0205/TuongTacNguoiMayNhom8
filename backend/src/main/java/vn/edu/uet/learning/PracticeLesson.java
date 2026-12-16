package vn.edu.uet.learning;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.hibernate.Length;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "practice_lessons")
class PracticeLesson {
    enum Status { DRAFT, ASSIGNED, DONE }

    @Id String id;

    @Column(nullable = false)
    String profileId;

    @Column(nullable = false)
    Instant createdAt;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    Status status;

    @Column(length = 40)
    String focusTag;

    Instant assignedAt;

    @Column(nullable = false)
    Instant updatedAt;

    @Lob
    @Column(nullable = false, length = Length.LONG32)
    String contentJson;

    // Null for traditional lessons. The server sets these fields, never the request body.
    @Column(length = 40)
    String aiRequest;

    @Lob
    @Column(length = Length.LONG32)
    String aiHints;

    Integer reviewedVersion;
    Instant reviewedAt;
    String reviewedBy;

    protected PracticeLesson() {}

    PracticeLesson(String id, String profileId, String contentJson, Status status, String focusTag) {
        this.id = id;
        this.profileId = profileId;
        this.contentJson = contentJson;
        this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        this.updatedAt = createdAt;
        this.status = status;
        this.focusTag = focusTag;
        if (status != Status.DRAFT) this.assignedAt = createdAt;
    }
}
