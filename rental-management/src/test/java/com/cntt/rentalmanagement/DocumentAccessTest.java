package com.cntt.rentalmanagement;

import com.cntt.rentalmanagement.controller.FileController;
import com.cntt.rentalmanagement.domain.models.*;
import com.cntt.rentalmanagement.repository.ContractRepository;
import com.cntt.rentalmanagement.repository.MaintenanceRepository;
import com.cntt.rentalmanagement.secruity.UserPrincipal;
import com.cntt.rentalmanagement.services.FileStorageService;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DocumentAccessTest {
    private final FileStorageService storage = mock(FileStorageService.class);
    private final ContractRepository contracts = mock(ContractRepository.class);
    private final MaintenanceRepository maintenance = mock(MaintenanceRepository.class);
    private final FileController files = new FileController(storage, contracts, maintenance);
    private final UserPrincipal current = mock(UserPrincipal.class);

    DocumentAccessTest() {
        User owner = new User();
        owner.setId(10L);
        Room room = new Room();
        room.setUser(owner);
        Contract contract = new Contract();
        contract.setRoom(room);
        contract.setFiles("https://old.example/document/example.pdf");
        Maintenance receipt = new Maintenance();
        receipt.setRoom(room);
        receipt.setFiles("example.pdf");
        when(contracts.findById(1L)).thenReturn(Optional.of(contract));
        when(maintenance.findById(2L)).thenReturn(Optional.of(receipt));
    }

    @Test
    void unrelatedUsersCannotReadDocuments() {
        when(current.getId()).thenReturn(99L);
        assertThrows(ResponseStatusException.class, () -> files.contract(1L, current));
        assertThrows(ResponseStatusException.class, () -> files.maintenance(2L, current));
        verifyNoInteractions(storage);
    }

    @Test
    void onlyDocumentRoutesServePdfs() throws IOException {
        when(current.getId()).thenReturn(10L);
        var pdf = new ByteArrayResource("%PDF-1.7\n".getBytes(StandardCharsets.US_ASCII));
        when(storage.loadFileAsResource("example.pdf")).thenReturn(pdf);
        assertEquals(MediaType.APPLICATION_PDF, files.contract(1L, current).getHeaders().getContentType());
        assertEquals("no-store", files.maintenance(2L, current).getHeaders().getCacheControl());
        assertThrows(ResponseStatusException.class, () -> files.legacyImage("example.pdf"));
    }
}
