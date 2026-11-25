package org.example.fittrack.service;

import org.example.fittrack.model.Role;
import org.example.fittrack.model.TrainerAvailability;
import org.example.fittrack.model.User;

import org.example.fittrack.repository.TrainerAvailabilityRepository;
import org.example.fittrack.repository.UserRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

@Service
public class TrainerAvailabilityService {

    private final TrainerAvailabilityRepository availabilityRepository;
    private final UserRepository userRepository;

    public TrainerAvailabilityService(
            TrainerAvailabilityRepository availabilityRepository,
            UserRepository userRepository) {

        this.availabilityRepository = availabilityRepository;
        this.userRepository = userRepository;
    }

    // ADD TRAINER AVAILABILITY
    @Transactional
    public TrainerAvailability addAvailability(
            Long trainerId,
            DayOfWeek dayOfWeek,
            LocalTime startTime,
            LocalTime endTime,
            String currentUserEmail) {

        // Find authenticated user
        User currentUser = userRepository
                .findByEmailIgnoreCase(currentUserEmail)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Authenticated user not found")
                );

        // Check ownership
        boolean isAdmin = currentUser.getRole() == Role.ADMIN;

        boolean isOwnSchedule =
                currentUser.getRole() == Role.TRAINER
                        && currentUser.getId().equals(trainerId);

        if (!isAdmin && !isOwnSchedule) {
            throw new AccessDeniedException(
                    "You cannot modify this trainer's availability");
        }

        // Validate required fields
        if (trainerId == null || dayOfWeek == null
                || startTime == null || endTime == null) {

            throw new IllegalArgumentException(
                    "All availability fields are required");
        }

        // Validate time range
        if (!startTime.isBefore(endTime)) {
            throw new IllegalArgumentException(
                    "End time must be after start time");
        }

        // Find trainer
        User trainer = userRepository.findById(trainerId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Trainer not found")
                );

        // Validate trainer role
        if (trainer.getRole() != Role.TRAINER) {
            throw new IllegalArgumentException(
                    "User must have TRAINER role");
        }

        // Check overlapping availability periods
        boolean conflict = availabilityRepository
                .existsOverlappingAvailability(
                        trainerId,
                        dayOfWeek,
                        startTime,
                        endTime
                );

        if (conflict) {
            throw new IllegalStateException(
                    "Availability period overlaps with another");
        }

        // Create and save availability
        TrainerAvailability availability =
                new TrainerAvailability(
                        trainer,
                        dayOfWeek,
                        startTime,
                        endTime
                );

        return availabilityRepository.save(availability);
    }

    // GET TRAINER AVAILABILITY
    @Transactional(readOnly = true)
    public List<TrainerAvailability> getTrainerAvailability(
            Long trainerId) {

        return availabilityRepository.findByTrainer_Id(trainerId)
                .stream()
                .sorted(
                        Comparator.comparing(
                                        TrainerAvailability::getDayOfWeek)
                                .thenComparing(
                                        TrainerAvailability::getStartTime)
                )
                .toList();
    }
}
