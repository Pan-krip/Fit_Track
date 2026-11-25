package org.example.fittrack.controller;

import org.example.fittrack.model.Appointment;
import org.example.fittrack.service.AppointmentService;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(
            AppointmentService appointmentService) {

        this.appointmentService = appointmentService;
    }

    // CREATE APPOINTMENT
    @PostMapping
    public ResponseEntity<AppointmentResponse> createAppointment(
            @RequestBody CreateAppointmentRequest request) {

        try {
            Appointment appointment =
                    appointmentService.createAppointment(
                            request.clientId(),
                            request.trainerId(),
                            request.startsAt(),
                            request.endsAt()
                    );

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(toResponse(appointment));

        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    ex.getMessage(),
                    ex
            );

        } catch (IllegalStateException |
                 DataIntegrityViolationException ex) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Appointment slot is unavailable",
                    ex
            );
        }
    }

    // GET ALL APPOINTMENTS
    @GetMapping
    public List<AppointmentResponse> getAllAppointments() {

        return appointmentService.getAllAppointments()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // CANCEL APPOINTMENT
    @PatchMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelAppointment(@PathVariable Long id) {

        try {
            appointmentService.cancelAppointment(id);

        } catch (NoSuchElementException ex) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    ex.getMessage(),
                    ex
            );

        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    ex.getMessage(),
                    ex
            );
        }
    }

    // Convert entity to API response
    private AppointmentResponse toResponse(Appointment appointment) {

        return new AppointmentResponse(
                appointment.getId(),
                appointment.getClient().getId(),
                appointment.getTrainer().getId(),
                appointment.getStartsAt(),
                appointment.getEndsAt(),
                appointment.getStatus()
        );
    }

    // Request data
    public record CreateAppointmentRequest(
            Long clientId,
            Long trainerId,
            LocalDateTime startsAt,
            LocalDateTime endsAt
    ) {}

    // Response data
    public record AppointmentResponse(
            Long id,
            Long clientId,
            Long trainerId,
            LocalDateTime startsAt,
            LocalDateTime endsAt,
            org.example.fittrack.model.AppointmentStatus status
    ) {}
}
