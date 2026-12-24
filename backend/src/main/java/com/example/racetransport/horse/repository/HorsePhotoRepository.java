package com.example.racetransport.horse.repository;

import com.example.racetransport.horse.entity.HorsePhoto;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HorsePhotoRepository extends JpaRepository<HorsePhoto, Long> {
    List<HorsePhoto> findByHorseIdOrderByIdDesc(Long horseId);
    Optional<HorsePhoto> findByIdAndHorseId(Long id, Long horseId);
}
