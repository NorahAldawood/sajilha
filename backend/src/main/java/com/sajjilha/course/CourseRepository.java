package com.sajjilha.course;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {
    List<Course> findByPlanIdOrderByCodeAsc(Long planId);

    @Query("select c from Course c where c.id = :id and c.plan.owner.id = :ownerId")
    Optional<Course> findOwned(@Param("id") Long id, @Param("ownerId") Long ownerId);

    boolean existsByPlanIdAndCodeIgnoreCase(Long planId, String code);

    boolean existsByPlanIdAndCodeIgnoreCaseAndIdNot(Long planId, String code, Long id);

    long countByPlanId(Long planId);

    List<Course> findByPlanIdAndIdIn(Long planId, Collection<Long> ids);
}
