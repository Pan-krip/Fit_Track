package org.example.fittrack.controller;

import org.example.fittrack.model.Appointment;
import org.example.fittrack.model.AppointmentStatus;
import org.example.fittrack.service.AppointmentService;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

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
            @RequestBody CreateAppointmentRequest request,
            Authentication authentication) {

        try {
            Appointment appointment =
                    appointmentService.createAppointment(
                            request.clientId(),
                            request.trainerId(),
                            request.startsAt(),
                            request.endsAt(),
                            authentication.getName()
                    );

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(toResponse(appointment));

        } catch (AccessDeniedException ex) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    ex.getMessage(),
                    ex
            );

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

    // GET VISIBLE APPOINTMENTS
    @GetMapping
    public List<AppointmentResponse> getAllAppointments(
            Authentication authentication) {

        return appointmentService
                .getVisibleAppointments(authentication.getName())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // CANCEL APPOINTMENT
    @PatchMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelAppointment(
            @PathVariable Long id,
            Authentication authentication) {

        try {
            appointmentService.cancelAppointment(
                    id,
                    authentication.getName()
            );

        } catch (NoSuchElementException ex) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    ex.getMessage(),
                    ex
            );

        } catch (AccessDeniedException ex) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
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

    // CONVERT ENTITY TO RESPONSE
    private AppointmentResponse toResponse(
            Appointment appointment) {

        return new AppointmentResponse(
                appointment.getId(),
                appointment.getClient().getId(),
                appointment.getTrainer().getId(),
                appointment.getStartsAt(),
                appointment.getEndsAt(),
                appointment.getStatus()
        );
    }

    // REQUEST BODY
    public record CreateAppointmentRequest(
            Long clientId,
            Long trainerId,
            LocalDateTime startsAt,
            LocalDateTime endsAt
    ) {}

    // RESPONSE BODY
    public record AppointmentResponse(
            Long id,
            Long clientId,
            Long trainerId,
            LocalDateTime startsAt,
            LocalDateTime endsAt,
            AppointmentStatus status
    ) {}
}
