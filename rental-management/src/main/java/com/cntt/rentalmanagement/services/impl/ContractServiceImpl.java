package com.cntt.rentalmanagement.services.impl;

import org.springframework.beans.factory.annotation.Value;
import com.cntt.rentalmanagement.domain.enums.LockedStatus;
import com.cntt.rentalmanagement.domain.enums.RoomStatus;
import com.cntt.rentalmanagement.domain.models.Contract;
import com.cntt.rentalmanagement.domain.models.Room;
import com.cntt.rentalmanagement.domain.payload.response.ContractResponse;
import com.cntt.rentalmanagement.domain.payload.response.MessageResponse;
import com.cntt.rentalmanagement.exception.BadRequestException;
import com.cntt.rentalmanagement.repository.ContractRepository;
import com.cntt.rentalmanagement.repository.RoomRepository;
import com.cntt.rentalmanagement.services.BaseService;
import com.cntt.rentalmanagement.services.ContractService;
import com.cntt.rentalmanagement.services.FileStorageService;
import com.cntt.rentalmanagement.utils.MapperUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.util.CollectionUtils;

@Service
@RequiredArgsConstructor
public class ContractServiceImpl extends BaseService implements ContractService {

    @Value("${app.publicUrl}")
    private String publicUrl;

    private final ContractRepository contractRepository;
    private final RoomRepository roomRepository;
    private final FileStorageService fileStorageService;
    private final MapperUtils mapperUtils;

    @Override
    @Transactional
    public MessageResponse addContract(String name, Long roomId, String nameRentHome,Long numOfPeople,String phone, String deadline, List<MultipartFile> files) {
        Room room = roomRepository.findById(roomId).orElseThrow(() -> new BadRequestException("Phòng đã không tồn tại"));
        requireOwner(room);
        if (room.getIsLocked().equals(LockedStatus.DISABLE)) {
            throw new BadRequestException("Phòng đã bị khóa");
        }
        if (room.getStatus() == RoomStatus.HIRED) {
            throw new BadRequestException("Phòng đang được thuê. Vui lòng trả phòng trước khi thêm hợp đồng mới.");
        }

        String file = fileStorageService.storePdf(files.get(0));
        Contract contract = new Contract(name,publicUrl + "/document/" +file, nameRentHome, deadline ,getUsername(), getUsername(), room);
        contract.setPhone(phone);
        contract.setTenantId(tenantForPhone(phone));
        contract.setNumOfPeople(numOfPeople);
        contractRepository.save(contract);

        room.setStatus(RoomStatus.HIRED);
        roomRepository.save(room);
        return MessageResponse.builder().message("Thêm hợp đồng mới thành công").build();
    }

    @Override
    public Page<ContractResponse> getAllContractOfRentaler(String name,String phone, Integer pageNo, Integer pageSize) {
        Pageable pageable = pageOf(pageNo, pageSize);
        return mapperUtils.convertToResponsePage(contractRepository.searchingContact(name,phone,getUserId(),pageable),ContractResponse.class, pageable);
    }

    @Override
    public ContractResponse getContractById(Long id) {
        Contract contract = contractRepository.findById(id)
                .orElseThrow(() -> new BadRequestException("Hợp đồng không tồn tại!"));
        if (!getUserId().equals(contract.getTenantId())) requireOwner(contract.getRoom());
        ContractResponse response = mapperUtils.convertToResponse(contract, ContractResponse.class);
        if (!getUserId().equals(contract.getRoom().getUser().getId())) response.setFiles(null);
        return response;
    }

    @Override
    public MessageResponse editContractInfo(Long id, String name, Long roomId, String nameOfRent,Long numOfPeople,String phone, String deadlineContract, List<MultipartFile> files) {
        Room room = roomRepository.findById(roomId).orElseThrow(() -> new BadRequestException("Phòng đã không tồn tại"));
        requireOwner(room);
        if (room.getIsLocked().equals(LockedStatus.DISABLE)) {
            throw new BadRequestException("Phòng đã bị khóa");
        }

        Contract contract = contractRepository.findById(id).orElseThrow(() -> new BadRequestException("Hợp đồng không tồn tại!"));
        requireOwner(contract.getRoom());
        if (!room.getId().equals(contract.getRoom().getId())) {
            throw new BadRequestException("Không thể chuyển hợp đồng sang phòng khác. Vui lòng tạo hợp đồng mới.");
        }
        contract.setPhone(phone);
        contract.setTenantId(tenantForPhone(phone));
        contract.setNumOfPeople(numOfPeople);
        contract.setDeadlineContract(LocalDateTime.parse(deadlineContract));
        contract.setName(name);
        if (!CollectionUtils.isEmpty(files) && !files.get(0).isEmpty()) {
            String file = fileStorageService.storePdf(files.get(0));
            contract.setFiles(publicUrl + "/document/"+file);
        }
        contract.setNameOfRent(nameOfRent);
        contractRepository.save(contract);
        return MessageResponse.builder().message("Cập nhật hợp đồng thành công.").build();
    }

    @Override
    public Page<ContractResponse> getAllContractOfCustomer(String phone, Integer pageNo, Integer pageSize) {
        Pageable pageable = pageOf(pageNo, pageSize);
        return contractRepository.findByTenantId(getUserId(), pageable).map(contract -> {
            ContractResponse result = mapperUtils.convertToResponse(contract, ContractResponse.class);
            result.setFiles(null);
            return result;
        });
    }


}
