package org.example.fittrack.service;

import org.example.fittrack.model.Appointment;
import org.example.fittrack.model.AppointmentStatus;
import org.example.fittrack.model.Role;
import org.example.fittrack.model.User;

import org.example.fittrack.repository.AppointmentRepository;
import org.example.fittrack.repository.TrainerAvailabilityRepository;
import org.example.fittrack.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.access.AccessDeniedException;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TrainerAvailabilityRepository availabilityRepository;

    @InjectMocks
    private AppointmentService appointmentService;

    // TEST 1: Client cannot book for another client
    @Test
    void clientCannotBookAppointmentForAnotherClient() {

        User currentUser = mock(User.class);

        when(currentUser.getRole()).thenReturn(Role.CLIENT);
        when(currentUser.getId()).thenReturn(3L);

        when(userRepository.findByEmailIgnoreCase(
                "test.registration@example.com"
        )).thenReturn(Optional.of(currentUser));

        LocalDateTime start =
                LocalDateTime.of(2026, 11, 30, 10, 0);

        LocalDateTime end =
                LocalDateTime.of(2026, 11, 30, 11, 0);

        assertThrows(
                AccessDeniedException.class,
                () -> appointmentService.createAppointment(
                        1L,
                        2L,
                        start,
                        end,
                        "test.registration@example.com"
                )
        );

        verify(appointmentRepository, never())
                .save(any(Appointment.class));
    }

    // TEST 2: Overlapping appointments are rejected
    @Test
    void cannotBookOverlappingAppointment() {

        User client = mock(User.class);
        when(client.getId()).thenReturn(3L);
        when(client.getRole()).thenReturn(Role.CLIENT);

        User trainer = mock(User.class);
        when(trainer.getRole()).thenReturn(Role.TRAINER);

        when(userRepository.findByEmailIgnoreCase(
                "test.registration@example.com"
        )).thenReturn(Optional.of(client));

        when(userRepository.findById(3L))
                .thenReturn(Optional.of(client));

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(trainer));

        LocalDateTime start =
                LocalDateTime.of(2026, 11, 30, 10, 30);

        LocalDateTime end =
                LocalDateTime.of(2026, 11, 30, 11, 30);

        when(availabilityRepository.existsCoveringAvailability(
                2L,
                DayOfWeek.MONDAY,
                LocalTime.of(10, 30),
                LocalTime.of(11, 30)
        )).thenReturn(true);

        when(appointmentRepository.existsOverlappingAppointment(
                2L,
                AppointmentStatus.BOOKED,
                start,
                end
        )).thenReturn(true);

        assertThrows(
                IllegalStateException.class,
                () -> appointmentService.createAppointment(
                        3L,
                        2L,
                        start,
                        end,
                        "test.registration@example.com"
                )
        );

        verify(appointmentRepository, never())
                .save(any(Appointment.class));
    }

    // TEST 3: A valid appointment is created successfully
    @Test
    void validAppointmentIsCreatedSuccessfully() {

        // Simulate the client
        User client = mock(User.class);
        when(client.getId()).thenReturn(3L);
        when(client.getRole()).thenReturn(Role.CLIENT);

        // Simulate the trainer
        User trainer = mock(User.class);
        when(trainer.getRole()).thenReturn(Role.TRAINER);

        // Simulate database lookups
        when(userRepository.findByEmailIgnoreCase(
                "test.registration@example.com"
        )).thenReturn(Optional.of(client));

        when(userRepository.findById(3L))
                .thenReturn(Optional.of(client));

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(trainer));

        // Monday, 12:00 - 13:00
        LocalDateTime start =
                LocalDateTime.of(2026, 11, 30, 12, 0);

        LocalDateTime end =
                LocalDateTime.of(2026, 11, 30, 13, 0);

        // Trainer is available
        when(availabilityRepository.existsCoveringAvailability(
                2L,
                DayOfWeek.MONDAY,
                LocalTime.of(12, 0),
                LocalTime.of(13, 0)
        )).thenReturn(true);

        // No overlap: Mockito returns false by default
        // Simulate saving the appointment
        when(appointmentRepository.save(any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Create the appointment
        Appointment created = appointmentService.createAppointment(
                3L,
                2L,
                start,
                end,
                "test.registration@example.com"
        );

        // Verify the created appointment
        assertNotNull(created);
        assertSame(client, created.getClient());
        assertSame(trainer, created.getTrainer());
        assertEquals(start, created.getStartsAt());
        assertEquals(end, created.getEndsAt());
        assertEquals(AppointmentStatus.BOOKED, created.getStatus());

        // Verify overlap was checked
        verify(appointmentRepository).existsOverlappingAppointment(
                2L,
                AppointmentStatus.BOOKED,
                start,
                end
        );

        // Verify the appointment was saved
        verify(appointmentRepository, times(1))
                .save(any(Appointment.class));
    }
}
