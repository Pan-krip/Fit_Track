package org.example.fittrack.controller;

import org.example.fittrack.model.Appointment;
import org.example.fittrack.model.AppointmentStatus;
import org.example.fittrack.service.AppointmentService;

// Swagger / OpenAPI
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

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
@Tag(
        name = "Appointments",
        description = "Create, view and cancel trainer appointments"
)
@SecurityRequirement(name = "bearerAuth")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(
            AppointmentService appointmentService) {

        this.appointmentService = appointmentService;
    }

    // CREATE APPOINTMENT
    @Operation(
            summary = "Create an appointment",
            description = """
                    Allows an authenticated CLIENT to book
                    an available time slot with a TRAINER.

                    The client can only book for themselves.
                    The selected time must be covered by the
                    trainer's availability and must not overlap
                    another active appointment.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Appointment created successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = AppointmentResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid appointment details"
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Missing or invalid JWT"
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Client is not allowed to book for another user"
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Appointment slot is unavailable"
            )
    })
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
    @Operation(
            summary = "Get visible appointments",
            description = """
                    Returns appointments accessible to the
                    authenticated user.

                    CLIENT users see their own appointments.
                    TRAINER users see appointments assigned to them.
                    ADMIN users can view all appointments.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Appointments retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(
                                    schema = @Schema(
                                            implementation = AppointmentResponse.class
                                    )
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Missing or invalid JWT"
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Access denied"
            )
    })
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
    @Operation(
            summary = "Cancel an appointment",
            description = """
                    Cancels an existing appointment.

                    Only the appointment's CLIENT, assigned
                    TRAINER or an ADMIN can cancel it.

                    An already cancelled appointment cannot
                    be cancelled again.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "204",
                    description = "Appointment cancelled successfully"
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Missing or invalid JWT"
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "User cannot cancel this appointment"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Appointment not found"
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Appointment is already cancelled"
            )
    })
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

    // ENTITY TO DTO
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

    // CREATE REQUEST DTO
    @Schema(description = "Data required to book a trainer appointment")
    public record CreateAppointmentRequest(

            @Schema(description = "ID of the booking client", example = "3")
            Long clientId,

            @Schema(description = "ID of the selected trainer", example = "2")
            Long trainerId,

            @Schema(description = "Appointment starting date and time",
                    example = "2026-11-28T14:00:00")
            LocalDateTime startsAt,

            @Schema(description = "Appointment ending date and time",
                    example = "2026-11-28T15:00:00")
            LocalDateTime endsAt
    ) {}

    // RESPONSE DTO
    @Schema(description = "Appointment information returned by the API")
    public record AppointmentResponse(

            @Schema(description = "Appointment ID", example = "5")
            Long id,

            @Schema(description = "Client ID", example = "3")
            Long clientId,

            @Schema(description = "Trainer ID", example = "2")
            Long trainerId,

            @Schema(description = "Starting date and time",
                    example = "2026-11-28T14:00:00")
            LocalDateTime startsAt,

            @Schema(description = "Ending date and time",
                    example = "2026-11-28T15:00:00")
            LocalDateTime endsAt,

            @Schema(description = "Current appointment status",
                    example = "BOOKED")
            AppointmentStatus status
    ) {}
}
