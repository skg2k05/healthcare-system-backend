ALTER TABLE doctors
    ADD COLUMN start_hour integer NOT NULL DEFAULT 9,
    ADD COLUMN end_hour integer NOT NULL DEFAULT 17,
    ADD COLUMN accepting boolean NOT NULL DEFAULT true,
    ADD CONSTRAINT valid_shift CHECK (0 <= start_hour AND start_hour < end_hour AND end_hour <= 24);
