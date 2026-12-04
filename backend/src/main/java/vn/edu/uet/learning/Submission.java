package vn.edu.uet.learning;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.Length;

@Entity
@Table(name = "submissions", uniqueConstraints = @UniqueConstraint(columnNames = {"profileId", "requestId"}))
public class Submission {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public String profileId;
    @Column(nullable = false) public String requestId;
    public String lessonId;
    public String mode;
    public String assistance;
    public Instant createdAt;
    @Lob @Column(length = Length.LONG32) public String payload;
    @Lob @Column(length = Length.LONG32) public String result;
    protected Submission() {}
}
