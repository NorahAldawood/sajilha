package com.sajjilha.plan;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PlanRepository extends JpaRepository<Plan, Long> {
    List<Plan> findByOwnerIdOrderByUpdatedAtDesc(Long ownerId);

    Optional<Plan> findByIdAndOwnerId(Long id, Long ownerId);

    long countByOwnerId(Long ownerId);

    List<Plan> findByOwnerIdAndSampleTrue(Long ownerId);

    @Modifying
    @Query("update Plan p set p.owner.id = :to where p.owner.id = :from")
    int transferAll(@Param("from") Long fromUserId, @Param("to") Long toUserId);
}
