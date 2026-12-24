package com.cntt.rentalmanagement.services.impl;

import com.cntt.rentalmanagement.domain.payload.response.RoomResponse;
import com.cntt.rentalmanagement.repository.RoomRepository;
import com.cntt.rentalmanagement.services.BlogService;
import com.cntt.rentalmanagement.utils.MapperUtils;
import lombok.RequiredArgsConstructor;
import com.cntt.rentalmanagement.services.BaseService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class BlogServiceImpl implements BlogService {

    private final RoomRepository roomRepository;
    private final MapperUtils mapperUtils;
    @Override
    public Page<RoomResponse> getAllRoomForAdmin(String title,Boolean approve, Integer pageNo, Integer pageSize) {
        Pageable pageable = BaseService.pageOf(pageNo, pageSize);
        return mapperUtils.convertToResponsePage(roomRepository.searchingRoomForAdmin(title, approve ,pageable), RoomResponse.class, pageable);
    }

    @Override
    public Page<RoomResponse> getAllRoomForCustomer(String title, BigDecimal price,Long categoryId, Integer pageNo, Integer pageSize) {
        Pageable pageable = BaseService.pageOf(pageNo, pageSize);
        return mapperUtils.convertToResponsePage(roomRepository.searchingRoomForCustomer(title,price,categoryId,null,pageable),RoomResponse.class,pageable);
    }
}
