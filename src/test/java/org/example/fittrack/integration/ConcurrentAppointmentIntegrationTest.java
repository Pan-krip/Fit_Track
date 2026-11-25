package org.example.fittrack.integration;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="
})
@Testcontainers
class ConcurrentAppointmentIntegrationTest {

    @Container
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:17");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void onlyOneConcurrentBookingSucceeds() throws Exception {

        String suffix = UUID.randomUUID().toString();

        // Create two clients
        Long clientA = createUser(
                "Client A",
                "client-a-" + suffix + "@example.test",
                "CLIENT"
        );

        Long clientB = createUser(
                "Client B",
                "client-b-" + suffix + "@example.test",
                "CLIENT"
        );

        // Both clients want the same trainer
        Long trainerId = createUser(
                "Test Trainer",
                "trainer-" + suffix + "@example.test",
                "TRAINER"
        );

        LocalDateTime start =
                LocalDateTime.of(2026, 12, 14, 10, 0);

        LocalDateTime end =
                LocalDateTime.of(2026, 12, 14, 11, 0);

        // Run two booking attempts in parallel
        ExecutorService executor = Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);

        try {
            Future<Boolean> resultA = executor.submit(
                    () -> attemptBooking(
                            clientA, trainerId, start, end, ready, go
                    )
            );

            Future<Boolean> resultB = executor.submit(
                    () -> attemptBooking(
                            clientB, trainerId, start, end, ready, go
                    )
            );

            // Wait until both clients are ready
            assertTrue(ready.await(20, TimeUnit.SECONDS));

            // Allow both booking attempts to start
            go.countDown();

            boolean successA = resultA.get(30, TimeUnit.SECONDS);
            boolean successB = resultB.get(30, TimeUnit.SECONDS);

            // Exactly one client must succeed
            int successfulBookings =
                    (successA ? 1 : 0) + (successB ? 1 : 0);

            assertEquals(1, successfulBookings);

            // Database must contain exactly one booking
            Integer savedBookings = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM appointments
                    WHERE trainer_id = ?
                      AND status = 'BOOKED'
                    """,
                    Integer.class,
                    trainerId
            );

            assertEquals(1, savedBookings);

        } finally {
            go.countDown();
            executor.shutdownNow();
        }
    }

    // Create a test user in PostgreSQL
    private Long createUser(
            String name,
            String email,
            String role) {

        return jdbcTemplate.queryForObject(
                """
                INSERT INTO users (full_name, email, role)
                VALUES (?, ?, ?)
                RETURNING id
                """,
                Long.class,
                name,
                email,
                role
        );
    }

    // Try to create a booking
    private boolean attemptBooking(
            Long clientId,
            Long trainerId,
            LocalDateTime start,
            LocalDateTime end,
            CountDownLatch ready,
            CountDownLatch go) throws InterruptedException {

        ready.countDown();

        if (!go.await(20, TimeUnit.SECONDS)) {
            throw new IllegalStateException(
                    "Booking start signal timed out"
            );
        }

        try {
            jdbcTemplate.update(
                    """
                    INSERT INTO appointments
                        (client_id, trainer_id,
                         starts_at, ends_at, status)
                    VALUES (?, ?, ?, ?, 'BOOKED')
                    """,
                    clientId,
                    trainerId,
                    Timestamp.valueOf(start),
                    Timestamp.valueOf(end)
            );

            return true;

        } catch (DataIntegrityViolationException ex) {
            // PostgreSQL rejected the overlapping booking
            return false;
        }
    }
}
