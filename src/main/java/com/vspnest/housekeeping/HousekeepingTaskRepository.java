package com.vspnest.housekeeping;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface HousekeepingTaskRepository extends JpaRepository<HousekeepingTask, Long> {

    List<HousekeepingTask> findByPropertyIdAndSuperAdminIdOrderByScheduledDateAsc(Long propertyId, Long superAdminId);

    List<HousekeepingTask> findByAssignedToIdAndSuperAdminIdOrderByScheduledDateAsc(Long userId, Long superAdminId);

    List<HousekeepingTask> findByStatusAndSuperAdminId(HousekeepingTask.TaskStatus status, Long superAdminId);

    List<HousekeepingTask> findByScheduledDateAndSuperAdminId(LocalDate date, Long superAdminId);

    @Query("SELECT ht FROM HousekeepingTask ht WHERE ht.scheduledDate BETWEEN :start AND :end AND ht.superAdminId = :superAdminId")
    List<HousekeepingTask> findByScheduledDateBetween(@Param("start") LocalDate start, @Param("end") LocalDate end, @Param("superAdminId") Long superAdminId);

    List<HousekeepingTask> findBySuperAdminId(Long superAdminId);

    long countBySuperAdminId(Long superAdminId);

    long countByStatusNotAndScheduledDateBeforeAndSuperAdminId(HousekeepingTask.TaskStatus status, LocalDate date, Long superAdminId);
}
