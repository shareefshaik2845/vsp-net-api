package com.vspnest.housekeeping;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface HousekeepingTaskRepository extends JpaRepository<HousekeepingTask, Long> {

    List<HousekeepingTask> findByPropertyIdOrderByScheduledDateAsc(Long propertyId);

    List<HousekeepingTask> findByAssignedToIdOrderByScheduledDateAsc(Long userId);

    List<HousekeepingTask> findByStatus(HousekeepingTask.TaskStatus status);

    List<HousekeepingTask> findByScheduledDate(LocalDate date);

    List<HousekeepingTask> findByScheduledDateBetween(LocalDate start, LocalDate end);
}
