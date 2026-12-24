ALTER TABLE vehicle ADD max_payload_kg INT NULL, compartment_length_cm INT NULL,
    compartment_width_cm INT NULL, compartment_height_cm INT NULL;
ALTER TABLE vehicle ADD CONSTRAINT ck_vehicle_load_dimensions CHECK (
    (max_payload_kg IS NULL OR max_payload_kg > 0) AND
    (compartment_length_cm IS NULL OR compartment_length_cm > 0) AND
    (compartment_width_cm IS NULL OR compartment_width_cm > 0) AND
    (compartment_height_cm IS NULL OR compartment_height_cm > 0)
);
