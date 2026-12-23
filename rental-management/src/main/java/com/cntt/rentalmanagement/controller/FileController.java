package com.cntt.rentalmanagement.controller;

import com.cntt.rentalmanagement.domain.models.Room;
import com.cntt.rentalmanagement.repository.ContractRepository;
import com.cntt.rentalmanagement.repository.MaintenanceRepository;
import com.cntt.rentalmanagement.secruity.CurrentUser;
import com.cntt.rentalmanagement.secruity.UserPrincipal;
import com.cntt.rentalmanagement.services.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.apache.tika.Tika;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.util.Set;

@RestController
@RequiredArgsConstructor
public class FileController {
    private final FileStorageService storage;
    private final ContractRepository contracts;
    private final MaintenanceRepository maintenance;
    private final Tika tika = new Tika();

    @GetMapping("/document/contract/{id}")
    public ResponseEntity<Resource> contract(@PathVariable Long id, @CurrentUser UserPrincipal user) throws IOException {
        var item = contracts.findById(id).orElseThrow(FileController::notFound);
        return pdf(item.getRoom(), item.getFiles(), user);
    }

    @GetMapping("/document/maintenance/{id}")
    public ResponseEntity<Resource> maintenance(@PathVariable Long id, @CurrentUser UserPrincipal user) throws IOException {
        var item = maintenance.findById(id).orElseThrow(FileController::notFound);
        return pdf(item.getRoom(), item.getFiles(), user);
    }

    private ResponseEntity<Resource> pdf(Room room, String stored, UserPrincipal user) throws IOException {
        if (!room.getUser().getId().equals(user.getId()) || stored == null) throw notFound();
        // Older records contain an absolute URL. Only use its final filename.
        String filename = stored.substring(stored.lastIndexOf('/') + 1);
        Resource file = storage.loadFileAsResource(filename);
        if (!"application/pdf".equals(detect(file))) throw notFound();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_PDF).body(file);
    }

    @GetMapping("/image/{filename:.+}")
    public ResponseEntity<Resource> legacyImage(@PathVariable String filename) throws IOException {
        Resource file = storage.loadFileAsResource(filename);
        String type = detect(file);
        if (!Set.of("image/jpeg", "image/png", "image/webp", "image/gif").contains(type)) throw notFound();
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(type)).body(file);
    }

    private String detect(Resource file) throws IOException {
        try (InputStream in = file.getInputStream()) {
            return tika.detect(in);
        }
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
