package org.example.fittrack.controller;

import org.example.fittrack.model.Appointment;
import org.example.fittrack.service.AppointmentService;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(
            AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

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

            AppointmentResponse response =
                    new AppointmentResponse(
                            appointment.getId(),
                            request.clientId(),
                            request.trainerId(),
                            appointment.getStartsAt(),
                            appointment.getEndsAt()
                    );

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(response);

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

    @GetMapping
    public List<AppointmentResponse> getAllAppointments() {

        return appointmentService.getAllAppointments()
                .stream()
                .map(appointment -> new AppointmentResponse(
                        appointment.getId(),
                        appointment.getClient().getId(),
                        appointment.getTrainer().getId(),
                        appointment.getStartsAt(),
                        appointment.getEndsAt()
                ))
                .toList();
    }


    public record CreateAppointmentRequest(
            Long clientId,
            Long trainerId,
            LocalDateTime startsAt,
            LocalDateTime endsAt
    ) {}

    public record AppointmentResponse(
            Long id,
            Long clientId,
            Long trainerId,
            LocalDateTime startsAt,
            LocalDateTime endsAt
    ) {}
}
