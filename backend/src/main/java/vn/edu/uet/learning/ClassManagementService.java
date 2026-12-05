package vn.edu.uet.learning;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import static vn.edu.uet.learning.LearningService.error;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
class ClassManagementService {
    record Input(String name, Long teacherAccountId) {}
    record ClassView(long id, String name, long teacherAccountId, List<String> profileIds) {}

    private final EntityManager entities;
    private final SchoolClassRepository classes;
    private final ClassMemberRepository members;
    private final ProfileRepository profiles;

    ClassManagementService(EntityManager entities, SchoolClassRepository classes, ClassMemberRepository members,
                           ProfileRepository profiles) {
        this.entities = entities;
        this.classes = classes;
        this.members = members;
        this.profiles = profiles;
    }

    public List<ClassView> list() {
        return classes.findAll(Sort.by("id")).stream().map(this::view).toList();
    }

    public ClassView detail(long id) {
        return view(classes.findById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy lớp.")));
    }

    public ClassView create(Input input) {
        String name = className(input.name());
        Account teacher = activeTeacher(input.teacherAccountId());
        return view(classes.save(new SchoolClass(name, teacher.id)));
    }

    public ClassView update(long id, Input input) {
        String name = className(input.name());
        Account teacher = activeTeacher(input.teacherAccountId());
        SchoolClass row = lockClass(id);
        row.name = name;
        row.teacherAccountId = teacher.id;
        return view(row);
    }

    public void delete(long id) {
        SchoolClass row = lockClass(id);
        entities.createQuery("delete from ClassMember m where m.classId = :id")
            .setParameter("id", id).executeUpdate();
        classes.delete(row);
    }

    public void addMember(long id, String profileId) {
        lockClass(id);
        profiles.lockById(profileId).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ."));
        if (!memberIds(id).contains(profileId)) members.save(new ClassMember(id, profileId));
    }

    public void removeMember(long id, String profileId) {
        lockClass(id);
        entities.createQuery("delete from ClassMember m where m.classId = :id and m.profileId = :profileId")
            .setParameter("id", id).setParameter("profileId", profileId).executeUpdate();
    }

    private SchoolClass lockClass(long id) {
        SchoolClass row = entities.find(SchoolClass.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (row == null) throw error(HttpStatus.NOT_FOUND, "Không tìm thấy lớp.");
        return row;
    }

    private Account activeTeacher(Long id) {
        if (id == null) throw error(HttpStatus.BAD_REQUEST, "Cần chọn giáo viên phụ trách.");
        Account teacher = entities.find(Account.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (teacher == null || !Account.TEACHER.equals(teacher.role) || !teacher.enabled) {
            throw error(HttpStatus.BAD_REQUEST, "Tài khoản phụ trách phải là giáo viên đang hoạt động.");
        }
        return teacher;
    }

    private List<String> memberIds(long id) {
        return entities.createQuery("select m.profileId from ClassMember m where m.classId = :id order by m.profileId", String.class)
            .setParameter("id", id).getResultList();
    }

    private ClassView view(SchoolClass row) {
        return new ClassView(row.id, row.name, row.teacherAccountId, memberIds(row.id));
    }

    private static String className(String value) {
        String name = value == null ? "" : value.strip();
        if (name.isEmpty() || name.length() > 100) {
            throw error(HttpStatus.BAD_REQUEST, "Tên lớp cần từ 1 đến 100 ký tự.");
        }
        return name;
    }
}
