package com.cntt.rentalmanagement;

import com.cloudinary.Cloudinary;
import com.cntt.rentalmanagement.config.CloudinaryConfig;
import com.cntt.rentalmanagement.config.FileStorageProperties;
import com.cntt.rentalmanagement.services.CloudinaryImageService;
import com.cntt.rentalmanagement.services.impl.FileStorageServiceImpl;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static java.nio.charset.StandardCharsets.*;
import static org.junit.jupiter.api.Assertions.*;

class CloudinaryImageServiceTest {
    private final Cloudinary client = new CloudinaryConfig().cloudinary("test", "test-key", "dummy-secret");
    private final CloudinaryImageService images = new CloudinaryImageService(client);
    private final MockMultipartFile photo = new MockMultipartFile("file", "photo.png", "image/png",
            Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jRZkAAAAASUVORK5CYII="));

    @Test
    void sendsSignedImagesAndCleansUpOnRollback() throws IOException {
        List<String> requests = new CopyOnWriteArrayList<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        client.config.uploadPrefix = "http://127.0.0.1:" + server.getAddress().getPort();
        String url = "https://res.cloudinary.com/test/image/upload/v1/photo.png";
        server.createContext("/", exchange -> {
            requests.add(exchange.getRequestURI() + " " + new String(exchange.getRequestBody().readAllBytes(), ISO_8859_1));
            byte[] json = ("{\"secure_url\":\"" + url + "\"}").getBytes(UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, json.length);
            exchange.getResponseBody().write(json);
            exchange.close();
        });
        server.start();
        TransactionSynchronizationManager.initSynchronization();
        try {
            assertEquals(url, images.uploadRoomPhoto(photo));
            assertEquals(url, images.uploadAvatar(photo));
            assertEquals(2, requests.size());
            assertTrue(requests.get(0).contains("/image/upload"));
            assertTrue(requests.get(0).contains("nhatro/rooms/"));
            assertTrue(requests.get(1).contains("nhatro/avatars/"));
            assertTrue(requests.get(0).contains("signature"));
            assertFalse(requests.get(0).contains("dummy-secret"));
            TransactionSynchronizationManager.getSynchronizations().forEach(
                    sync -> sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
            assertEquals(4, requests.size());
            assertTrue(requests.get(2).contains("/image/destroy"));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
            server.stop(0);
        }
    }

    @Test
    void refusesInvalidImagesAndMissingCredentials() {
        MockMultipartFile fake = new MockMultipartFile("file", "photo.png", "image/png", "not an image".getBytes(UTF_8));
        assertEquals(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                assertThrows(ResponseStatusException.class, () -> images.uploadRoomPhoto(fake)).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> images.uploadAvatar(null)).getStatusCode());
        CloudinaryImageService disabled = new CloudinaryImageService(new CloudinaryConfig().cloudinary("", "", ""));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE,
                assertThrows(ResponseStatusException.class, () -> disabled.uploadAvatar(photo)).getStatusCode());
    }

    @Test
    void localStorageOnlyAcceptsPdfs(@TempDir Path directory) throws IOException {
        FileStorageProperties properties = new FileStorageProperties();
        properties.setUploadDir(directory.toString());
        FileStorageServiceImpl documents = new FileStorageServiceImpl(properties);
        assertThrows(ResponseStatusException.class, () -> documents.storePdf(photo));
        try (var files = Files.list(directory)) {
            assertEquals(0, files.count());
        }
        MockMultipartFile pdf = new MockMultipartFile("file", "example.pdf", "application/pdf", "%PDF-1.7\n".getBytes(UTF_8));
        assertTrue(Files.exists(directory.resolve(documents.storePdf(pdf))));
    }
}
