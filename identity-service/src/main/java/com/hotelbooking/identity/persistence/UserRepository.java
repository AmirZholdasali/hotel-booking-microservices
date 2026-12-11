package com.hotelbooking.identity.persistence;

import com.hotelbooking.identity.domain.RoleName;
import com.hotelbooking.identity.domain.User;
import com.hotelbooking.identity.domain.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.domain.Pageable;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    boolean existsByEmail(String email);

    @EntityGraph(attributePaths = "role")
    Optional<User> findByEmail(String email);

    @Query(value = """
        select u from User u join fetch u.role r
        where (:role is null or r.name = :role)
          and (:status is null or u.status = :status)
          and lower(u.email) like :emailPattern
        """,
            countQuery = """
        select count(u) from User u join u.role r
        where (:role is null or r.name = :role)
          and (:status is null or u.status = :status)
          and lower(u.email) like :emailPattern
        """)
    Page<User> search(@Param("role") RoleName role,
                      @Param("status") UserStatus status,
                      @Param("emailPattern") String emailPattern,
                      Pageable pageable);
}
