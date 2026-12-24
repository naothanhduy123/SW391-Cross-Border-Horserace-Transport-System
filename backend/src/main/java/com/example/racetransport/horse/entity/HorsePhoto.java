package com.example.racetransport.horse.entity;

import com.example.racetransport.document.entity.StoredFile;
import jakarta.persistence.*;

@Entity
@Table(name = "horse_photo")
public class HorsePhoto {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "horse_id", nullable = false)
    private Horse horse;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "file_id", nullable = false, unique = true)
    private StoredFile file;
    public Long getId() { return id; }
    public Horse getHorse() { return horse; }
    public void setHorse(Horse horse) { this.horse = horse; }
    public StoredFile getFile() { return file; }
    public void setFile(StoredFile file) { this.file = file; }
}
