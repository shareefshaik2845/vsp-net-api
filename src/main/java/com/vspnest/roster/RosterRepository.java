package com.vspnest.roster;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface RosterRepository extends JpaRepository<Roster, Long> {

    List<Roster> findByUserIdOrderByShiftDateAsc(Long userId);

    List<Roster> findByShiftDate(LocalDate date);

    List<Roster> findByShiftDateBetween(LocalDate start, LocalDate end);
}
