package com.example.racetransport.horse.controller;

import com.example.racetransport.common.exception.BadRequestException;
import com.example.racetransport.common.exception.NotFoundException;
import com.example.racetransport.document.service.FileStorageService;
import com.example.racetransport.horse.entity.HorsePhoto;
import com.example.racetransport.horse.repository.HorsePhotoRepository;
import com.example.racetransport.horse.service.HorseService;
import com.example.racetransport.security.UserPrincipal;
import com.example.racetransport.user.repository.AppUserRepository;
import java.io.IOException;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/horses/{horseId}/photos")
public class HorsePhotoController {
    private final HorseService horses;
    private final HorsePhotoRepository photos;
    private final FileStorageService storage;
    private final AppUserRepository users;
    public HorsePhotoController(HorseService horses, HorsePhotoRepository photos, FileStorageService storage, AppUserRepository users) {
        this.horses = horses; this.photos = photos; this.storage = storage; this.users = users;
    }
    public record PhotoResponse(Long id, String fileName, String contentType) { }

    @GetMapping
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('CUSTOMER','LOGISTICS_MANAGER','TRANSPORT_SPECIALIST','FLEET_ROUTE_COORDINATOR')")
    public List<PhotoResponse> list(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long horseId) {
        horses.loadVisible(actor, horseId);
        return photos.findByHorseIdOrderByIdDesc(horseId).stream()
                .map(p -> new PhotoResponse(p.getId(), p.getFile().getOriginalFilename(), p.getFile().getContentType())).toList();
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    @PreAuthorize("hasRole('CUSTOMER')")
    public PhotoResponse upload(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long horseId,
                                @RequestParam("file") MultipartFile file) throws IOException {
        var horse = horses.loadOwned(actor, horseId);
        byte[] head;
        try (var input = file.getInputStream()) { head = input.readNBytes(12); }
        boolean jpeg = head.length >= 3 && (head[0] & 255) == 255 && (head[1] & 255) == 216 && (head[2] & 255) == 255;
        boolean png = head.length >= 8 && (head[0] & 255) == 137 && head[1] == 80 && head[2] == 78 && head[3] == 71 && head[4] == 13 && head[5] == 10 && head[6] == 26 && head[7] == 10;
        boolean webp = head.length >= 12 && head[0] == 82 && head[1] == 73 && head[2] == 70 && head[3] == 70 && head[8] == 87 && head[9] == 69 && head[10] == 66 && head[11] == 80;
        if (!jpeg && !png && !webp) throw new BadRequestException("Chỉ chấp nhận ảnh JPG, PNG hoặc WEBP");
        var stored = storage.store(file, users.getReferenceById(actor.getId()));
        HorsePhoto photo = new HorsePhoto(); photo.setHorse(horse); photo.setFile(stored);
        photos.save(photo);
        return new PhotoResponse(photo.getId(), stored.getOriginalFilename(), stored.getContentType());
    }

    @GetMapping("/{photoId}")
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('CUSTOMER','LOGISTICS_MANAGER','TRANSPORT_SPECIALIST','FLEET_ROUTE_COORDINATOR')")
    public ResponseEntity<Resource> get(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long horseId, @PathVariable Long photoId) {
        horses.loadVisible(actor, horseId);
        var photo = photos.findByIdAndHorseId(photoId, horseId).orElseThrow(() -> new NotFoundException("Không tìm thấy ảnh"));
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(photo.getFile().getContentType()))
                .header("X-Content-Type-Options", "nosniff").body(storage.open(photo.getFile()));
    }
}
