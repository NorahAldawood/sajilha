package com.sajjilha.schedule;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SavedScheduleRepository extends JpaRepository<SavedSchedule, Long> {
    List<SavedSchedule> findByPlanIdOrderByCreatedAtDesc(Long planId);

    @Query("select s from SavedSchedule s where s.id = :id and s.plan.owner.id = :ownerId")
    Optional<SavedSchedule> findOwned(@Param("id") Long id, @Param("ownerId") Long ownerId);

    Optional<SavedSchedule> findByPlanIdAndSelectedTrue(Long planId);

    Optional<SavedSchedule> findFirstByPlanIdAndKindOrderByCreatedAtDesc(Long planId, SavedSchedule.Kind kind);

    List<SavedSchedule> findByPlanIdAndKind(Long planId, SavedSchedule.Kind kind);

    long countByPlanId(Long planId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update SavedSchedule s set s.selected = false where s.plan.id = :planId and s.selected = true")
    int clearSelection(@Param("planId") Long planId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            delete from SavedSchedule s
            where s.plan.id = :planId and s.kind = com.sajjilha.schedule.SavedSchedule.Kind.PLANNED
              and not exists (select 1 from RegistrationSession r where r.schedule = s)
            """)
    int deleteStalePlanned(@Param("planId") Long planId);
}
