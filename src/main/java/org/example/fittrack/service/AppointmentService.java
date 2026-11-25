package org.example.fittrack.service;

import org.example.fittrack.model.Appointment;
import org.example.fittrack.model.Role;
import org.example.fittrack.model.User;
import org.example.fittrack.repository.AppointmentRepository;
import org.example.fittrack.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

import java.time.LocalDateTime;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            UserRepository userRepository) {

        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Appointment createAppointment(
            Long clientId,
            Long trainerId,
            LocalDateTime startsAt,
            LocalDateTime endsAt) {

        if (clientId == null || trainerId == null
                || startsAt == null || endsAt == null) {
            throw new IllegalArgumentException(
                    "All appointment fields are required");
        }

        if (!startsAt.isBefore(endsAt)) {
            throw new IllegalArgumentException(
                    "End time must be after start time");
        }

        if (clientId.equals(trainerId)) {
            throw new IllegalArgumentException(
                    "Client and trainer must be different");
        }

        User client = userRepository.findById(clientId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Client not found"));

        User trainer = userRepository.findById(trainerId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Trainer not found"));

        if (client.getRole() != Role.CLIENT) {
            throw new IllegalArgumentException(
                    "Selected client must have CLIENT role");
        }

        if (trainer.getRole() != Role.TRAINER) {
            throw new IllegalArgumentException(
                    "Selected trainer must have TRAINER role");
        }

        boolean conflict = appointmentRepository
                .existsByTrainer_IdAndStartsAtLessThanAndEndsAtGreaterThan(
                        trainerId, endsAt, startsAt);

        if (conflict) {
            throw new IllegalStateException(
                    "Trainer already has an appointment at this time");
        }

        Appointment appointment = new Appointment(
                client, trainer, startsAt, endsAt);

        return appointmentRepository.save(appointment);
    }

    @Transactional(readOnly = true)
    public List<Appointment> getAllAppointments() {
        return appointmentRepository.findAll();
    }

}
