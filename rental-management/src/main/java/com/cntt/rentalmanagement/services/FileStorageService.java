package com.cntt.rentalmanagement.services;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {
    String storePdf(MultipartFile file);
    Resource loadFileAsResource(String fileName);
}
