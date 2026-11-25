package org.example.fittrack.controller;

import org.example.fittrack.model.TrainerAvailability;
import org.example.fittrack.service.TrainerAvailabilityService;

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
public class TrainerAvailabilityController {

    private final TrainerAvailabilityService availabilityService;

    public TrainerAvailabilityController(
            TrainerAvailabilityService availabilityService) {

        this.availabilityService = availabilityService;
    }

    // ADD TRAINER AVAILABILITY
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
    @GetMapping
    public List<AvailabilityResponse> getAvailability(
            @PathVariable Long trainerId) {

        return availabilityService
                .getTrainerAvailability(trainerId)
                .stream()
                .map(a -> toResponse(a, trainerId))
                .toList();
    }

    // CONVERT ENTITY TO RESPONSE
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

    // REQUEST BODY
    public record CreateAvailabilityRequest(
            DayOfWeek dayOfWeek,
            LocalTime startTime,
            LocalTime endTime
    ) {}

    // RESPONSE BODY
    public record AvailabilityResponse(
            Long id,
            Long trainerId,
            DayOfWeek dayOfWeek,
            LocalTime startTime,
            LocalTime endTime
    ) {}
}
