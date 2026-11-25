ALTER TABLE appointments
    ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'BOOKED';

ALTER TABLE appointments
    ADD CONSTRAINT appointments_status_check
        CHECK (status IN ('BOOKED', 'CANCELLED'));

-- Remove old constraints
ALTER TABLE appointments
DROP CONSTRAINT no_overlapping_trainer_appointments;

ALTER TABLE appointments
DROP CONSTRAINT unique_trainer_start;

-- Prevent overlaps only for active bookings
ALTER TABLE appointments
    ADD CONSTRAINT no_overlapping_trainer_appointments
    EXCLUDE USING gist (
    trainer_id WITH =,
    tsrange(starts_at, ends_at, '[)') WITH &&
)
WHERE (status = 'BOOKED');
