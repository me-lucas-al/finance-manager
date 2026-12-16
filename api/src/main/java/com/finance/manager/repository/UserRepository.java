package com.finance.manager.repository;

import com.finance.manager.entity.user.User;
import com.finance.manager.valueobject.Email;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmail(Email email);
    boolean existsByEmail(Email email);
}
