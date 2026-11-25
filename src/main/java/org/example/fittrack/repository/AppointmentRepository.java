package org.example.fittrack.repository;

import org.example.fittrack.model.Appointment;
import org.example.fittrack.model.AppointmentStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentRepository
        extends JpaRepository<Appointment, Long> {

    // Check for overlapping active appointments
    @Query("""
        SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END
        FROM Appointment a
        WHERE a.trainer.id = :trainerId
          AND a.status = :status
          AND a.startsAt < :endsAt
          AND a.endsAt > :startsAt
        """)
    boolean existsOverlappingAppointment(
            @Param("trainerId") Long trainerId,
            @Param("status") AppointmentStatus status,
            @Param("startsAt") LocalDateTime startsAt,
            @Param("endsAt") LocalDateTime endsAt
    );

    // Load appointments together with their clients and trainers
    @Override
    @EntityGraph(attributePaths = {"client", "trainer"})
    List<Appointment> findAll();

    // Find appointments belonging to a client or trainer
    @EntityGraph(attributePaths = {"client", "trainer"})
    List<Appointment> findByClient_IdOrTrainer_Id(
            Long clientId,
            Long trainerId
    );

}
