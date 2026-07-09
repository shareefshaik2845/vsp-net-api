package com.vspnest.roster;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface RosterRepository extends JpaRepository<Roster, Long> {

    List<Roster> findByUserIdAndSuperAdminIdOrderByShiftDateAsc(Long userId, Long superAdminId);

    @Query("SELECT r FROM Roster r WHERE r.shiftDate = :date AND r.superAdminId = :superAdminId")
    List<Roster> findByShiftDate(@Param("date") LocalDate date, @Param("superAdminId") Long superAdminId);

    @Query("SELECT r FROM Roster r WHERE r.shiftDate BETWEEN :start AND :end AND r.superAdminId = :superAdminId")
    List<Roster> findByShiftDateBetween(@Param("start") LocalDate start, @Param("end") LocalDate end, @Param("superAdminId") Long superAdminId);
}
