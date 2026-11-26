package org.example.fittrack.controller;

import org.example.fittrack.model.TrainerAvailability;
import org.example.fittrack.service.TrainerAvailabilityService;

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

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/trainers/{trainerId}/availability")
@Tag(
        name = "Trainer Availability",
        description = "View and manage trainer working schedules"
)
@SecurityRequirement(name = "bearerAuth")
public class TrainerAvailabilityController {

    private final TrainerAvailabilityService availabilityService;

    public TrainerAvailabilityController(
            TrainerAvailabilityService availabilityService) {

        this.availabilityService = availabilityService;
    }

    // ADD TRAINER AVAILABILITY
    @Operation(
            summary = "Add trainer availability",
            description = """
                    Adds a weekly availability period for a trainer.

                    Only the trainer who owns the schedule
                    or an ADMIN can add availability.

                    The start time must be before the end time.
                    Overlapping availability periods are rejected.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Availability created successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = AvailabilityResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid availability details"
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Missing or invalid JWT"
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "User cannot modify this trainer's schedule"
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Availability period overlaps with another"
            )
    })
    @PostMapping
    public ResponseEntity<AvailabilityResponse> addAvailability(
            @PathVariable Long trainerId,
            @RequestBody CreateAvailabilityRequest request,
            Authentication authentication) {

        try {
            TrainerAvailability availability =
                    availabilityService.addAvailability(
                            trainerId,
                            request.dayOfWeek(),
                            request.startTime(),
                            request.endTime(),
                            authentication.getName()
                    );

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(toResponse(availability, trainerId));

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
                    "Availability period overlaps with another",
                    ex
            );
        }
    }

    // GET TRAINER AVAILABILITY
    @Operation(
            summary = "Get trainer availability",
            description = """
                    Returns the weekly availability periods
                    of a selected trainer.

                    Availability periods are ordered by
                    day of week and starting time.

                    An authenticated user can view the schedule.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Availability retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(
                                    schema = @Schema(
                                            implementation = AvailabilityResponse.class
                                    )
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Missing or invalid JWT"
            )
    })
    @GetMapping
    public List<AvailabilityResponse> getAvailability(
            @PathVariable Long trainerId) {

        return availabilityService
                .getTrainerAvailability(trainerId)
                .stream()
                .map(a -> toResponse(a, trainerId))
                .toList();
    }

    // ENTITY TO RESPONSE DTO
    private AvailabilityResponse toResponse(
            TrainerAvailability availability,
            Long trainerId) {

        return new AvailabilityResponse(
                availability.getId(),
                trainerId,
                availability.getDayOfWeek(),
                availability.getStartTime(),
                availability.getEndTime()
        );
    }

    // CREATE REQUEST DTO
    @Schema(description = "Data required to add weekly trainer availability")
    public record CreateAvailabilityRequest(

            @Schema(
                    description = "Day of the week",
                    example = "MONDAY"
            )
            DayOfWeek dayOfWeek,

            @Schema(
                    description = "Availability starting time",
                    example = "09:00:00"
            )
            LocalTime startTime,

            @Schema(
                    description = "Availability ending time",
                    example = "17:00:00"
            )
            LocalTime endTime
    ) {}

    // RESPONSE DTO
    @Schema(description = "Trainer availability information")
    public record AvailabilityResponse(

            @Schema(
                    description = "Availability ID",
                    example = "2"
            )
            Long id,

            @Schema(
                    description = "Trainer ID",
                    example = "4"
            )
            Long trainerId,

            @Schema(
                    description = "Day of the week",
                    example = "MONDAY"
            )
            DayOfWeek dayOfWeek,

            @Schema(
                    description = "Starting time",
                    example = "09:00:00"
            )
            LocalTime startTime,

            @Schema(
                    description = "Ending time",
                    example = "17:00:00"
            )
            LocalTime endTime
    ) {}
}
