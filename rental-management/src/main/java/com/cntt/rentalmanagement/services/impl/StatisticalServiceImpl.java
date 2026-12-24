package com.cntt.rentalmanagement.services.impl;

import com.cntt.rentalmanagement.domain.enums.RoomStatus;
import com.cntt.rentalmanagement.domain.models.Contract;
import com.cntt.rentalmanagement.domain.models.Room;
import com.cntt.rentalmanagement.domain.models.User;
import com.cntt.rentalmanagement.domain.payload.request.TotalNumberRequest;
import com.cntt.rentalmanagement.domain.payload.response.CostResponse;
import com.cntt.rentalmanagement.domain.payload.response.RevenueResponse;
import com.cntt.rentalmanagement.domain.payload.response.TotalNumberResponse;
import com.cntt.rentalmanagement.exception.BadRequestException;
import com.cntt.rentalmanagement.repository.ContractRepository;
import com.cntt.rentalmanagement.repository.MaintenanceRepository;
import com.cntt.rentalmanagement.repository.RoomRepository;
import com.cntt.rentalmanagement.repository.UserRepository;
import com.cntt.rentalmanagement.services.BaseService;
import com.cntt.rentalmanagement.services.StatisticalService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
public class StatisticalServiceImpl extends BaseService implements StatisticalService {

    private final ContractRepository contractRepository;
    private final UserRepository userRepository;
    private final RoomRepository roomRepository;
    private final MaintenanceRepository maintenanceRepository;

    @Override
    public TotalNumberRequest getNumberOfRentalerForStatistical() {
        User user = userRepository.findById(getUserId()).orElseThrow(() -> new BadRequestException("Tài khoản không tồn tại"));
        TotalNumberRequest totalNumberRequest = new TotalNumberRequest();
        totalNumberRequest.setNumberOfRoom((int) roomRepository.countAllByUser(user));
        totalNumberRequest.setNumberOfEmptyRoom((int) roomRepository.countAllByStatusAndUser(RoomStatus.ROOM_RENT,user) + (int) roomRepository.countAllByStatusAndUser(RoomStatus.CHECKED_OUT,user));
        totalNumberRequest.setNumberOfPeople((int) contractRepository.sumNumOfPeople(getUserId()));
        totalNumberRequest.setRevenue(totalRevenue());
        return totalNumberRequest;
    }

    @Override
    public TotalNumberResponse getStatisticalNumberOfAdmin() {
        TotalNumberResponse totalNumberResponse = new TotalNumberResponse();
        totalNumberResponse.setNumberOfAccount((int) userRepository.count());
        totalNumberResponse.setNumberOfApprove((int) roomRepository.countByIsApprove(true));
        totalNumberResponse.setNumberOfApproving((int) roomRepository.countByIsApprove(false));
        totalNumberResponse.setNumberOfAccountLocked((int) userRepository.countByIsLocked(true));
        return totalNumberResponse;
    }

    @Override
    public Page<RevenueResponse> getByMonth() {
        int thisYear = Year.now().getValue();
        Map<Integer, BigDecimal> totals = new TreeMap<>();
        for (Contract contract : contractRepository.getAllContract(getUserId())) {
            YearMonth start = YearMonth.from(contract.getCreatedAt());
            for (long i = 0; i < leaseMonths(contract); i++) {
                YearMonth month = start.plusMonths(i);
                if (month.getYear() == thisYear) {
                    totals.merge(month.getMonthValue(), contract.getRoom().getPrice(), BigDecimal::add);
                }
            }
        }

        List<RevenueResponse> list = new ArrayList<>();
        totals.forEach((month, revenue) -> {
            RevenueResponse response = new RevenueResponse();
            response.setMonth(month);
            response.setRevenue(revenue);
            list.add(response);
        });

        return new PageImpl<>(list);
    }

    @Override
    public Page<CostResponse> getByCost() {
        List<CostResponse> costResponses = new ArrayList<>();
        CostResponse costResponse1 = new CostResponse();
        costResponse1.setName("Doanh thu");
        costResponse1.setCost(totalRevenue());

        CostResponse costResponse2 = new CostResponse();
        costResponse2.setCost(maintenanceRepository.sumPriceOfMaintenance(getUserId()));
        costResponse2.setName("Bảo trì");

        costResponses.add(costResponse1);
        costResponses.add(costResponse2);
        return new PageImpl<>(costResponses);
    }

    private BigDecimal totalRevenue() {
        return contractRepository.getAllContract(getUserId()).stream()
                .map(contract -> contract.getRoom().getPrice().multiply(BigDecimal.valueOf(leaseMonths(contract))))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static long leaseMonths(Contract contract) {
        return Math.max(0, Duration.between(contract.getCreatedAt(), contract.getDeadlineContract()).toDays() / 30);
    }
}
