package com.cntt.rentalmanagement;

import com.cntt.rentalmanagement.domain.models.Category;
import com.cntt.rentalmanagement.domain.models.Location;
import com.cntt.rentalmanagement.domain.models.Room;
import com.cntt.rentalmanagement.domain.payload.request.RoomRequest;
import com.cntt.rentalmanagement.repository.*;
import com.cntt.rentalmanagement.services.CloudinaryImageService;
import com.cntt.rentalmanagement.services.impl.RoomServiceImpl;
import com.cntt.rentalmanagement.utils.MapperUtils;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;

class RoomImageTest {
    @Test
    void keepsExistingPhotosUntilNewFilesAreProvided() {
        RoomRepository rooms = mock(RoomRepository.class);
        RoomMediaRepository media = mock(RoomMediaRepository.class);
        LocationRepository locations = mock(LocationRepository.class);
        CategoryRepository categories = mock(CategoryRepository.class);
        CloudinaryImageService images = mock(CloudinaryImageService.class);
        RoomServiceImpl service = spy(new RoomServiceImpl(rooms, mock(UserRepository.class), locations, images,
                media, categories, mock(AssetRepository.class), mock(CommentRepository.class), mock(MapperUtils.class)));
        doReturn("owner").when(service).getUsername();
        Room room = new Room();
        com.cntt.rentalmanagement.domain.models.User owner = new com.cntt.rentalmanagement.domain.models.User();
        owner.setId(10L);
        room.setUser(owner);
        doReturn(10L).when(service).getUserId();
        when(rooms.findById(1L)).thenReturn(Optional.of(room));
        when(locations.findById(1L)).thenReturn(Optional.of(new Location()));
        when(categories.findById(1L)).thenReturn(Optional.of(new Category()));

        RoomRequest request = new RoomRequest();
        request.setLocationId(1L);
        request.setCategoryId(1L);
        request.setAssets(List.of());
        request.setFiles(List.of());
        service.updateRoomInfo(1L, request);
        verifyNoInteractions(media, images);

        MockMultipartFile photo = new MockMultipartFile("files", new byte[]{1});
        request.setFiles(List.of(photo));
        String url = "https://res.cloudinary.com/test/image/upload/v1/room.jpg";
        when(images.uploadRoomPhoto(photo)).thenReturn(url);
        service.updateRoomInfo(1L, request);
        verify(media).deleteAllByRoom(room);
        verify(media).save(argThat(item -> item.getRoom() == room && url.equals(item.getFiles())));
    }
}
