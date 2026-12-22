-- V5: cân nặng ngựa (kg) để gợi ý và kiểm tra kích thước chuồng. NULL với hồ sơ cũ.
ALTER TABLE horse ADD weight_kg INT NULL
    CONSTRAINT ck_horse_weight_kg CHECK (weight_kg IS NULL OR (weight_kg BETWEEN 150 AND 1200));
