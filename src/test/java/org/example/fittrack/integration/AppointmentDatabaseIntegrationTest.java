
package org.example.fittrack.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(properties = {
        "app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "spring.datasource.password=unused"
})
@Testcontainers
@Transactional
class AppointmentDatabaseIntegrationTest {

    @Container
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:17");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {

        registry.add(
                "spring.datasource.url",
                postgres::getJdbcUrl
        );

        registry.add(
                "spring.datasource.username",
                postgres::getUsername
        );

        registry.add(
                "spring.datasource.password",
                postgres::getPassword
        );
    }


    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void postgresRejectsOverlappingAppointments() {

        // Unique emails for test users
        String suffix = UUID.randomUUID().toString();

        // Create test client
        Long clientId = jdbcTemplate.queryForObject(
                """
                INSERT INTO users (full_name, email, role)
                VALUES (?, ?, 'CLIENT')
                RETURNING id
                """,
                Long.class,
                "Integration Client",
                "client-" + suffix + "@example.test"
        );

        // Create test trainer
        Long trainerId = jdbcTemplate.queryForObject(
                """
                INSERT INTO users (full_name, email, role)
                VALUES (?, ?, 'TRAINER')
                RETURNING id
                """,
                Long.class,
                "Integration Trainer",
                "trainer-" + suffix + "@example.test"
        );

        // First appointment: 10:00 - 11:00
        LocalDateTime firstStart =
                LocalDateTime.of(2026, 12, 7, 10, 0);

        LocalDateTime firstEnd =
                LocalDateTime.of(2026, 12, 7, 11, 0);

        jdbcTemplate.update(
                """
                INSERT INTO appointments
                    (client_id, trainer_id, starts_at, ends_at, status)
                VALUES (?, ?, ?, ?, 'BOOKED')
                """,
                clientId,
                trainerId,
                Timestamp.valueOf(firstStart),
                Timestamp.valueOf(firstEnd)
        );

        // Second appointment: 10:30 - 11:30
        LocalDateTime secondStart =
                LocalDateTime.of(2026, 12, 7, 10, 30);

        LocalDateTime secondEnd =
                LocalDateTime.of(2026, 12, 7, 11, 30);

        // PostgreSQL must reject the overlap
        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        """
                        INSERT INTO appointments
                            (client_id, trainer_id,
                             starts_at, ends_at, status)
                        VALUES (?, ?, ?, ?, 'BOOKED')
                        """,
                        clientId,
                        trainerId,
                        Timestamp.valueOf(secondStart),
                        Timestamp.valueOf(secondEnd)
                )
        );
    }
}
