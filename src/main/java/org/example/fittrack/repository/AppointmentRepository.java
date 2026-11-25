package org.example.fittrack.repository;

import org.example.fittrack.model.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentRepository
        extends JpaRepository<Appointment, Long> {

    // Η προηγούμενη μέθοδός μας
    boolean existsByTrainer_IdAndStartsAtLessThanAndEndsAtGreaterThan(
            Long trainerId,
            LocalDateTime endsAt,
            LocalDateTime startsAt
    );

    // Η νέα μέθοδος που προσθέτουμε
    @Override
    @EntityGraph(attributePaths = {"client", "trainer"})
    List<Appointment> findAll();
}
