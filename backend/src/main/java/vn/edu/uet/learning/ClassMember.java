package vn.edu.uet.learning;

import jakarta.persistence.*;

@Entity
@Table(name = "class_members")
public class ClassMember {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public Long classId;
    @Column(nullable = false) public String profileId;
    protected ClassMember() {}
    ClassMember(Long classId, String profileId) { this.classId = classId; this.profileId = profileId; }
}
