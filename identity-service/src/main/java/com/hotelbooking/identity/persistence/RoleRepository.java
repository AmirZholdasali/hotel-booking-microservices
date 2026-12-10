package com.hotelbooking.identity.persistence;

import com.hotelbooking.identity.domain.Role;
import com.hotelbooking.identity.domain.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Short> {
    Optional<Role> findByName(RoleName name);
}