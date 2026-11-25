CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE appointments
    ADD CONSTRAINT no_overlapping_trainer_appointments
    EXCLUDE USING gist (
    trainer_id WITH =,
    tsrange(starts_at, ends_at, '[)') WITH &&
);
