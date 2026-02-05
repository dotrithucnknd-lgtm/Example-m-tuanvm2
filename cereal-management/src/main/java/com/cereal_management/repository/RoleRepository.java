package com.cereal_management.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.cereal_management.model.Role;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {
    // Truy vấn lấy danh sách Role của một User bằng cách Join bảng Role và UserRole
    @Query("SELECT r FROM Role r JOIN UserRole ur ON r.roleId = ur.roleId WHERE ur.userId = :userId")
    List<Role> findRolesByUserId(@Param("userId") Long userId);
}
