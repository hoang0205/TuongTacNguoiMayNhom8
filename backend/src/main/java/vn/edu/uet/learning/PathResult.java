package vn.edu.uet.learning;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "path_results")
class PathResult {
    enum Step { REVIEW, FOCUS, STORY }
    enum Strand { M1, M2, M3, M4, M5 }
    enum Observation { YES, HELP, NO }
    enum ErrorType { TONE, ONSET, RHYME, SENTENCE, STORY }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false)
    String profileId;

    @Column(nullable = false, length = 128)
    String clientId;

    @Column(nullable = false, length = 160)
    String itemId;

    int sessionIndex;
    Integer sessionBaseNumber;
    Boolean sessionInserted;

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR) @Column(nullable = false, length = 10)
    Step step;

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR) @Column(nullable = false, length = 2)
    Strand strand;

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR) @Column(nullable = false, length = 4)
    Observation observation;

    boolean transfer;

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR) @Column(length = 10)
    ErrorType errorType;

    @Column(length = 160)
    String example;

    int fluencyScore;
    @Column(name = "`day`")
    long day;

    @Column(nullable = false)
    Instant createdAt;
}
