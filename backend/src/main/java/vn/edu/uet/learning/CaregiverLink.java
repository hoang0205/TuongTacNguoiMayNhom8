package vn.edu.uet.learning;

import jakarta.persistence.*;

// An account that cares for a learner profile; caregivers may read and write the profile's data.
@Entity
@Table(name = "caregiver_profiles")
public class CaregiverLink {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public Long accountId;
    @Column(nullable = false) public String profileId;
    protected CaregiverLink() {}
    CaregiverLink(Long accountId, String profileId) { this.accountId = accountId; this.profileId = profileId; }
}
