package com.sajjilha.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface UserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByEmail(String email);

    boolean existsByEmail(String email);

    @Modifying
    @Query("delete from AppUser u where u.role = com.sajjilha.user.Role.GUEST and u.lastActiveAt < :cutoff")
    int deleteGuestsInactiveSince(@Param("cutoff") Instant cutoff);

    @Modifying
    @Query("update AppUser u set u.lastActiveAt = :now where u.id = :id")
    void touch(@Param("id") Long id, @Param("now") Instant now);
}
