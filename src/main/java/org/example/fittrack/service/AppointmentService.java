package org.example.fittrack.service;

import org.example.fittrack.model.Appointment;
import org.example.fittrack.model.AppointmentStatus;
import org.example.fittrack.model.Role;
import org.example.fittrack.model.User;

import org.example.fittrack.repository.AppointmentRepository;
import org.example.fittrack.repository.TrainerAvailabilityRepository;
import org.example.fittrack.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final TrainerAvailabilityRepository availabilityRepository;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            UserRepository userRepository,
            TrainerAvailabilityRepository availabilityRepository) {

        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
        this.availabilityRepository = availabilityRepository;
    }

    // CREATE APPOINTMENT
    @Transactional
    public Appointment createAppointment(
            Long clientId,
            Long trainerId,
            LocalDateTime startsAt,
            LocalDateTime endsAt) {

        // Check required fields
        if (clientId == null || trainerId == null
                || startsAt == null || endsAt == null) {
            throw new IllegalArgumentException(
                    "All appointment fields are required");
        }

        // Validate appointment duration
        if (!startsAt.isBefore(endsAt)) {
            throw new IllegalArgumentException(
                    "End time must be after start time");
        }

        // Client and trainer must be different users
        if (clientId.equals(trainerId)) {
            throw new IllegalArgumentException(
                    "Client and trainer must be different");
        }

        // Find client
        User client = userRepository.findById(clientId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Client not found"));

        // Find trainer
        User trainer = userRepository.findById(trainerId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Trainer not found"));

        // Validate client role
        if (client.getRole() != Role.CLIENT) {
            throw new IllegalArgumentException(
                    "Selected client must have CLIENT role");
        }

        // Validate trainer role
        if (trainer.getRole() != Role.TRAINER) {
            throw new IllegalArgumentException(
                    "Selected trainer must have TRAINER role");
        }

        // Appointments must start and end on the same day
        if (!startsAt.toLocalDate().equals(endsAt.toLocalDate())) {
            throw new IllegalArgumentException(
                    "Appointments must be within the same day");
        }

        // Check trainer's weekly availability
        boolean available = availabilityRepository
                .existsCoveringAvailability(
                        trainerId,
                        startsAt.getDayOfWeek(),
                        startsAt.toLocalTime(),
                        endsAt.toLocalTime()
                );

        if (!available) {
            throw new IllegalStateException(
                    "Trainer is not available at this time");
        }

        // Check overlapping BOOKED appointments
        boolean conflict = appointmentRepository
                .existsOverlappingAppointment(
                        trainerId,
                        AppointmentStatus.BOOKED,
                        startsAt,
                        endsAt
                );

        if (conflict) {
            throw new IllegalStateException(
                    "Trainer already has an appointment at this time");
        }

        // Create and save appointment
        Appointment appointment = new Appointment(
                client, trainer, startsAt, endsAt);

        return appointmentRepository.save(appointment);
    }

    // GET ALL APPOINTMENTS
    @Transactional(readOnly = true)
    public List<Appointment> getAllAppointments() {
        return appointmentRepository.findAll()
                .stream()
                .sorted(
                        Comparator.comparing(Appointment::getStartsAt)
                                .thenComparing(Appointment::getId)
                )
                .toList();
    }

    // CANCEL APPOINTMENT
    @Transactional
    public void cancelAppointment(Long appointmentId) {

        Appointment appointment = appointmentRepository
                .findById(appointmentId)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Appointment not found")
                );

        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new IllegalStateException(
                    "Appointment is already cancelled");
        }

        // Hibernate automatically saves the status change
        // at the end of the transaction (dirty checking)
        appointment.cancel();
    }
}
