package com.smartteaching.repository;

import com.smartteaching.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    List<User> findByRole(User.UserRole role);

    Optional<User> findByStudentId(String studentId);

    Optional<User> findByTeacherId(String teacherId);

    boolean existsByUsername(String username);

    boolean existsByStudentId(String studentId);

    boolean existsByTeacherId(String teacherId);

    boolean existsByUsernameAndIdNot(String username, Long id);

    // 批量检查用户名或工号是否存在
    @Query("SELECT CASE WHEN COUNT(u) > 0 THEN true ELSE false END FROM User u WHERE u.username = :username OR (:teacherId IS NOT NULL AND u.teacherId = :teacherId)")
    boolean existsByUsernameOrTeacherId(String username, String teacherId);

    // 模糊搜索用户名
    List<User> findByUsernameContaining(String username);

    // 按角色 + 用户名模糊搜索（保留你原本的功能）
    List<User> findByRoleAndUsernameContaining(User.UserRole role, String username);

    /**
     * 查询未分班的学生（核心）
     */
    @Query("select u from User u " +
           "where u.role = 'STUDENT' " +
           "and u.id not in (" +
           "    select s.id from SchoolClass c join c.students s" +
           ")")
    List<User> findUnassignedStudents();
    
    /**
     * 查询被锁定的用户
     */
    List<User> findByLocked(Boolean locked);
}







