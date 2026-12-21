package com.example.customer_service.repository;

import com.example.customer_service.entity.User;
import com.example.customer_service.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    List<User> findByRole(UserRole role);

    List<User> findByActiveTrue();

    List<User> findByActiveFalse();
}
