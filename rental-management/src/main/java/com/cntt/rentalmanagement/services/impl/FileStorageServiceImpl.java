package com.cntt.rentalmanagement.services.impl;


import com.cntt.rentalmanagement.config.FileStorageProperties;
import com.cntt.rentalmanagement.exception.FileStorageException;
import com.cntt.rentalmanagement.exception.MyFileNotFoundException;
import com.cntt.rentalmanagement.services.FileStorageService;
import org.apache.tika.Tika;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class FileStorageServiceImpl implements FileStorageService {
    private final Path fileStorageLocation;
    private final Tika tika = new Tika();

    public FileStorageServiceImpl(FileStorageProperties fileStorageProperties) {
        this.fileStorageLocation = Paths.get(fileStorageProperties.getUploadDir())
                .toAbsolutePath().normalize();

        try {
            Files.createDirectories(this.fileStorageLocation);
        } catch (Exception ex) {
            throw new FileStorageException("Invalid");
        }
    }

    @Override
    public String storePdf(MultipartFile file) {
        try {
            try (InputStream input = file.getInputStream()) {
                if (!"application/pdf".equals(tika.detect(input))) {
                    throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Chỉ hỗ trợ tài liệu PDF.");
                }
            }
            String fileName = UUID.randomUUID() + ".pdf";
            file.transferTo(fileStorageLocation.resolve(fileName).toFile());
            return fileName;
        } catch (IOException ex) {
            throw new FileStorageException("Không lưu được tài liệu PDF.");
        }
    }

    @Override
    public Resource loadFileAsResource(String fileName) {
        try {
            Path filePath = this.fileStorageLocation.resolve(fileName).normalize();
            if (!fileStorageLocation.equals(filePath.getParent()) || Files.isSymbolicLink(filePath)
                    || !Files.isRegularFile(filePath)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            Resource resource = new UrlResource(filePath.toUri());
            if(resource.exists()) {
                return resource;
            } else {
                throw new MyFileNotFoundException("Not found!!!");
            }
        } catch (MalformedURLException ex) {
            throw new MyFileNotFoundException("Not found!!!");
        }
    }
}
