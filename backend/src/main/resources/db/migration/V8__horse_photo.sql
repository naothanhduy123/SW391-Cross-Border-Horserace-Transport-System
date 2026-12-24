CREATE TABLE horse_photo (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    horse_id BIGINT NOT NULL,
    file_id BIGINT NOT NULL,
    CONSTRAINT fk_horse_photo_horse FOREIGN KEY (horse_id) REFERENCES horse(id),
    CONSTRAINT fk_horse_photo_file FOREIGN KEY (file_id) REFERENCES stored_file(id),
    CONSTRAINT uq_horse_photo_file UNIQUE (file_id)
);
CREATE INDEX ix_horse_photo_horse ON horse_photo(horse_id);
