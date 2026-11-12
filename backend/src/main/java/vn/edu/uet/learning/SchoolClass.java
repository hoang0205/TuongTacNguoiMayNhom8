package vn.edu.uet.learning;

import jakarta.persistence.*;
import java.time.Instant;

// A class taught by one teacher account; members are listed in ClassMember.
@Entity
@Table(name = "classes")
public class SchoolClass {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public String name;
    @Column(nullable = false) public Long teacherAccountId;
    @Column(nullable = false) public Instant createdAt;
    protected SchoolClass() {}
    SchoolClass(String name, Long teacherAccountId) { this.name = name; this.teacherAccountId = teacherAccountId; this.createdAt = Instant.now(); }
}
