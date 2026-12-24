-- Measurements are optional for existing horse records.
ALTER TABLE horse ADD body_length_cm INT NULL, body_width_cm INT NULL, size_category VARCHAR(20) NULL;
ALTER TABLE horse ADD CONSTRAINT ck_horse_body_dimensions CHECK (
    (body_length_cm IS NULL OR body_length_cm > 0) AND
    (body_width_cm IS NULL OR body_width_cm > 0)
);
ALTER TABLE horse ADD CONSTRAINT ck_horse_size_category CHECK (
    size_category IS NULL OR size_category IN ('SMALL', 'MEDIUM', 'LARGE', 'EXTRA_LARGE')
);
