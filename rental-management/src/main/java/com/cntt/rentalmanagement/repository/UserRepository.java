package com.cntt.rentalmanagement.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cntt.rentalmanagement.domain.models.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> , UserRepositoryCustom{

    Optional<User> findByEmail(String email);

    boolean existsByRoles_Name(com.cntt.rentalmanagement.domain.enums.RoleName name);

    @Query("select u from User u join u.roles r where r.name = com.cntt.rentalmanagement.domain.enums.RoleName.ROLE_RENTALER and u.isConfirmed = true and u.isLocked = false")
    org.springframework.data.domain.Page<User> publicOwners(org.springframework.data.domain.Pageable pageable);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<User> findByEmailTokenHash(String emailTokenHash);

    Optional<User> findByPhone(String phone);

    Boolean existsByEmail(String email);
    
    List<User> findByNameIgnoreCase(String name);

    long countByIsLocked(Boolean isLocked);

    long count();

}
