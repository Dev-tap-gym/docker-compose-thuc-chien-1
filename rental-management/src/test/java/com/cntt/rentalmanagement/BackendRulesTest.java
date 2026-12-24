package com.cntt.rentalmanagement;

import com.cntt.rentalmanagement.domain.enums.LockedStatus;
import com.cntt.rentalmanagement.domain.enums.RoomStatus;
import com.cntt.rentalmanagement.domain.models.*;
import com.cntt.rentalmanagement.domain.models.DTO.CommentDTO;
import com.cntt.rentalmanagement.domain.payload.request.RequestRequest;
import com.cntt.rentalmanagement.domain.payload.request.RoomRequest;
import com.cntt.rentalmanagement.exception.BadRequestException;
import com.cntt.rentalmanagement.repository.*;
import com.cntt.rentalmanagement.secruity.UserPrincipal;
import com.cntt.rentalmanagement.services.*;
import com.cntt.rentalmanagement.services.impl.*;
import com.cntt.rentalmanagement.utils.MapperUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BackendRulesTest {
    private final RoomRepository rooms = mock(RoomRepository.class);
    private final ContractRepository contracts = mock(ContractRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final CommentRepository comments = mock(CommentRepository.class);
    private final User owner = user(1000L, "Owner");
    private final User guest = user(2000L, "Guest");

    @AfterEach
    void logout() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void editingARentedRoomKeepsItRented() {
        login(owner, "ROLE_RENTALER");
        Room room = room();
        room.setStatus(RoomStatus.HIRED);
        LocationRepository locations = mock(LocationRepository.class);
        CategoryRepository categories = mock(CategoryRepository.class);
        when(locations.findById(any())).thenReturn(Optional.of(new Location()));
        when(categories.findById(any())).thenReturn(Optional.of(new Category()));
        RoomRequest request = new RoomRequest();
        request.setStatus(RoomStatus.ROOM_RENT);
        request.setAssets(List.of());
        roomService(locations, categories).updateRoomInfo(1L, request);
        assertEquals(RoomStatus.HIRED, room.getStatus());
    }

    @Test
    void unapprovedHiddenOrRemovedRoomsAreOnlyVisibleToOwnerAndAdmin() {
        RoomServiceImpl service = roomService(null, null);
        Room room = room();
        login(guest, "ROLE_USER");
        assertDoesNotThrow(() -> service.getRoomById(1L));
        room.setIsApprove(false);
        assertThrows(BadRequestException.class, () -> service.getRoomById(1L));
        room.setIsApprove(true);
        room.setIsLocked(LockedStatus.DISABLE);
        assertThrows(BadRequestException.class, () -> service.getRoomById(1L));
        room.setIsLocked(LockedStatus.ENABLE);
        room.setIsRemove(true);
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("anonymousUser", null, "ROLE_ANONYMOUS"));
        assertThrows(BadRequestException.class, () -> service.getRoomById(1L));
        login(owner, "ROLE_RENTALER");
        assertDoesNotThrow(() -> service.getRoomById(1L));
        login(guest, "ROLE_ADMIN");
        assertDoesNotThrow(() -> service.getRoomById(1L));
    }

    @Test
    void rentedRoomRejectsASecondContract() {
        login(owner, "ROLE_RENTALER");
        room().setStatus(RoomStatus.HIRED);
        ContractServiceImpl service = new ContractServiceImpl(contracts, rooms, mock(FileStorageService.class), mock(MapperUtils.class));
        assertThrows(BadRequestException.class, () -> service.addContract("c", 1L, "n", 1L, "0", "2030-01-01T00:00", List.of()));
        verify(contracts, never()).save(any());
    }

    @Test
    void revenueCoversEachLeaseMonthWithoutOverflow() {
        login(owner, "ROLE_RENTALER");
        Room room = room();
        room.setPrice(new BigDecimal("2000000000"));
        Contract contract = new Contract();
        contract.setRoom(room);
        contract.setCreatedAt(LocalDateTime.of(Year.now().getValue(), 11, 1, 0, 0));
        contract.setDeadlineContract(contract.getCreatedAt().plusDays(90));
        when(contracts.getAllContract(1000L)).thenReturn(List.of(contract));
        StatisticalServiceImpl service = new StatisticalServiceImpl(contracts, users, rooms, mock(MaintenanceRepository.class));

        assertEquals(new BigDecimal("6000000000"), service.getByCost().getContent().get(0).getCost());
        var months = service.getByMonth().getContent();
        assertEquals(2, months.size());
        assertEquals(12, months.get(1).getMonth());
        assertEquals(room.getPrice(), months.get(1).getRevenue());
    }

    @Test
    void chatListSkipsEmptyConversationsAndHidesPrivateFields() throws Exception {
        login(owner, "ROLE_RENTALER");
        Message empty = new Message(1L, owner, guest, List.of());
        Message chat = new Message(2L, owner, guest, List.of(new MessageChat(1L, "hi", null, false, false, null)));
        MessageRepository messages = mock(MessageRepository.class);
        when(users.findById(1000L)).thenReturn(Optional.of(owner));
        when(users.findByNameIgnoreCase("guest")).thenReturn(List.of(guest));
        when(messages.findBySender(owner)).thenReturn(List.of(empty, chat));
        UserServiceImpl service = new UserServiceImpl();
        ReflectionTestUtils.setField(service, UserServiceImpl.class, "userRepository", users, UserRepository.class);
        ReflectionTestUtils.setField(service, "messageRepository", messages);

        var list = service.getMessageUser();
        assertEquals(1, list.size());
        assertEquals("Bạn: hi", list.get(0).getMessage());

        ObjectMapper json = new ObjectMapper();
        String search = json.writeValueAsString(service.findMessageUser("guest"));
        String opened = json.writeValueAsString(empty);
        assertFalse(search.contains("private"), search);
        assertFalse(opened.contains("private"), opened);
        assertEquals(1000, json.readTree(opened).at("/sender/id").asInt());
        assertEquals(2000, json.readTree(opened).at("/receiver/id").asInt());
    }

    @Test
    void reviewsNeedAVisibleRoomAValidRatingAndNoEarlierReview() {
        login(guest, "ROLE_USER");
        Room room = room();
        when(users.findById(2000L)).thenReturn(Optional.of(guest));
        RoomServiceImpl service = roomService(null, null);
        for (Double rating : new Double[]{null, 0d, 5.5, Double.NaN}) {
            assertThrows(BadRequestException.class, () -> service.addComment(1L, review(rating)));
        }
        service.addComment(1L, review(5d));
        verify(comments).save(any());
        when(comments.existsByRoomsAndUser(room, guest)).thenReturn(true);
        assertThrows(BadRequestException.class, () -> service.addComment(1L, review(5d)));
        when(comments.existsByRoomsAndUser(room, guest)).thenReturn(false);
        room.setIsRemove(true);
        assertThrows(BadRequestException.class, () -> service.addComment(1L, review(5d)));
        verify(comments).save(any());
    }

    @Test
    void hiddenRoomsRejectRentalRequests() {
        login(guest, "ROLE_USER");
        Room room = room();
        RequestRepository requests = mock(RequestRepository.class);
        RequestServiceImpl service = new RequestServiceImpl(requests, rooms, mock(MapperUtils.class));
        RequestRequest request = new RequestRequest();
        request.setRoomId(1L);
        service.addRequest(request);
        room.setIsLocked(LockedStatus.DISABLE);
        assertThrows(BadRequestException.class, () -> service.addRequest(request));
        verify(requests).save(any());
    }

    @Test
    void contractsCannotMoveToAnotherRoom() {
        login(owner, "ROLE_RENTALER");
        room().setId(1L);
        Room other = new Room();
        other.setId(2L);
        other.setUser(owner);
        Contract contract = new Contract();
        contract.setRoom(other);
        when(contracts.findById(5L)).thenReturn(Optional.of(contract));
        ContractServiceImpl service = new ContractServiceImpl(contracts, rooms, mock(FileStorageService.class), mock(MapperUtils.class));
        assertThrows(BadRequestException.class, () -> service.editContractInfo(5L, "c", 1L, "n", 1L, "0", "2030-01-01T00:00", List.of()));
        verify(contracts, never()).save(any());
    }

    @Test
    void pageSizeIsCapped() {
        assertEquals(100, BaseService.pageOf(1, 1_000_000).getPageSize());
        assertEquals(1, BaseService.pageOf(2, 10).getPageNumber());
        assertEquals(0, BaseService.pageOf(-5, 0).getPageNumber());
    }

    private static CommentDTO review(Double rating) {
        CommentDTO review = new CommentDTO();
        review.setContent("ok");
        review.setRateRating(rating);
        return review;
    }

    private RoomServiceImpl roomService(LocationRepository locations, CategoryRepository categories) {
        return new RoomServiceImpl(rooms, users, locations, mock(CloudinaryImageService.class), mock(RoomMediaRepository.class),
                categories, mock(AssetRepository.class), comments, mock(MapperUtils.class));
    }

    private Room room() {
        Room room = new Room("t", "d", BigDecimal.ONE, 0d, 0d, "a", "o", "o", null, null, owner, RoomStatus.ROOM_RENT);
        room.setIsApprove(true);
        when(rooms.findById(1L)).thenReturn(Optional.of(room));
        return room;
    }

    private static User user(Long id, String name) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        user.setEmail("private@gmail.com");
        user.setPhone("private-phone");
        user.setAddress("private-address");
        return user;
    }

    private static void login(User user, String role) {
        UserPrincipal principal = mock(UserPrincipal.class);
        when(principal.getId()).thenReturn(user.getId());
        when(principal.getUsername()).thenReturn(user.getEmail());
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(principal, null, role));
    }
}
