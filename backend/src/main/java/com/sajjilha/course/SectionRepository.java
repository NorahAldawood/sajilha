package com.sajjilha.course;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SectionRepository extends JpaRepository<Section, Long> {
    @Query("select s from Section s join fetch s.course c where s.id = :id and c.plan.owner.id = :ownerId")
    Optional<Section> findOwned(@Param("id") Long id, @Param("ownerId") Long ownerId);

    @Query("select s from Section s join fetch s.course c where s.id in :ids and c.plan.id = :planId")
    List<Section> findInPlan(@Param("ids") Collection<Long> ids, @Param("planId") Long planId);

    @Query("select count(s) from Section s where s.course.plan.id = :planId")
    long countByPlanId(@Param("planId") Long planId);
}
