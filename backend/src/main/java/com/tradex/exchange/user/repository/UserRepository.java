package com.tradex.exchange.user.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.model.UserRole;
import com.tradex.exchange.user.model.UserStatus;

import jakarta.persistence.LockModeType;


@Repository
public interface UserRepository

    extends JpaRepository<User, Long>,
            JpaSpecificationExecutor<User> {


    // ==========================================
    // EXISTING AUTHENTICATION METHODS
    // ==========================================

    Optional<User> findByEmail(String email);


    boolean existsByEmail(String email);


    // ==========================================
    // EXISTING USER LOCKING
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT u FROM User u
        WHERE u.id = :userId
        """)
    Optional<User> findByIdForUpdate(

        @Param("userId")
        Long userId

    );


    // ==========================================
    // ADMIN USER FILTERS
    // ==========================================

    Page<User> findByRole(

        UserRole role,

        Pageable pageable

    );


    Page<User> findByStatus(

        UserStatus status,

        Pageable pageable

    );


    Page<User> findByRoleAndStatus(

        UserRole role,

        UserStatus status,

        Pageable pageable

    );

}