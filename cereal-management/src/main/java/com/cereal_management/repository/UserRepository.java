package com.cereal_management.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cereal_management.model.User;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUserId(Long userId);
    Optional<User> findByUsername(String username);
    Optional<User> findByUsernameIgnoreCase(String username);
    Optional<User> findByPassword(String password);
    Optional<User> findByEmailIgnoreCase(String email);
}
