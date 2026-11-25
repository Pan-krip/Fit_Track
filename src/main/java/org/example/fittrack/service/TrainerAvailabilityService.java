package org.example.fittrack.service;

import org.example.fittrack.model.Role;
import org.example.fittrack.model.TrainerAvailability;
import org.example.fittrack.model.User;

import org.example.fittrack.repository.TrainerAvailabilityRepository;
import org.example.fittrack.repository.UserRepository;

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

    // Add a trainer's availability period
    @Transactional
    public TrainerAvailability addAvailability(
            Long trainerId,
            DayOfWeek dayOfWeek,
            LocalTime startTime,
            LocalTime endTime) {

        if (trainerId == null || dayOfWeek == null
                || startTime == null || endTime == null) {

            throw new IllegalArgumentException(
                    "All availability fields are required");
        }

        if (!startTime.isBefore(endTime)) {
            throw new IllegalArgumentException(
                    "End time must be after start time");
        }

        User trainer = userRepository.findById(trainerId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Trainer not found"));

        if (trainer.getRole() != Role.TRAINER) {
            throw new IllegalArgumentException(
                    "User must have TRAINER role");
        }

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

        TrainerAvailability availability =
                new TrainerAvailability(
                        trainer,
                        dayOfWeek,
                        startTime,
                        endTime
                );

        return availabilityRepository.save(availability);
    }

    // Get trainer's weekly schedule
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
