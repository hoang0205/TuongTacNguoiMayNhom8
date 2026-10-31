package vn.edu.uet.learning;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "answers")
public class Answer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public String profileId;
    public String questionId;
    public int version;
    public String skill;
    public String level;
    public String mode;
    public String assistance;
    public boolean correct;
    public Instant createdAt;
    public Long submissionId;
    protected Answer() {}
}
