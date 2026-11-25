package org.example.fittrack.repository;

import org.example.fittrack.model.TrainerAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

public interface TrainerAvailabilityRepository
        extends JpaRepository<TrainerAvailability, Long> {

    // Find all availability periods for a trainer
    List<TrainerAvailability> findByTrainer_Id(Long trainerId);

    // Check for overlapping availability periods
    @Query("""
        SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END
        FROM TrainerAvailability a
        WHERE a.trainer.id = :trainerId
          AND a.dayOfWeek = :dayOfWeek
          AND a.startTime < :endTime
          AND a.endTime > :startTime
        """)
    boolean existsOverlappingAvailability(
            @Param("trainerId") Long trainerId,
            @Param("dayOfWeek") DayOfWeek dayOfWeek,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime
    );

    @Query("""
    SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END
    FROM TrainerAvailability a
    WHERE a.trainer.id = :trainerId
      AND a.dayOfWeek = :dayOfWeek
      AND a.startTime <= :startTime
      AND a.endTime >= :endTime
    """)
    boolean existsCoveringAvailability(
            @Param("trainerId") Long trainerId,
            @Param("dayOfWeek") DayOfWeek dayOfWeek,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime
    );

}
