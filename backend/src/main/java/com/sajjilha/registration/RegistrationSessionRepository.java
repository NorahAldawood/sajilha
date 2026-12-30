package com.sajjilha.registration;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RegistrationSessionRepository extends JpaRepository<RegistrationSession, Long> {
    @Query("select r from RegistrationSession r where r.id = :id and r.plan.owner.id = :ownerId")
    Optional<RegistrationSession> findOwned(@Param("id") Long id, @Param("ownerId") Long ownerId);

    Optional<RegistrationSession> findByPlanIdAndStatus(Long planId, RegistrationSession.Status status);

    List<RegistrationSession> findByPlanIdOrderByStartedAtDesc(Long planId);
}
