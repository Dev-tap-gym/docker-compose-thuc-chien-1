package com.cntt.rentalmanagement.repository;

import com.cntt.rentalmanagement.domain.models.Contract;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ContractRepository extends JpaRepository<Contract, Long>, ContractRepositoryCustom {
    org.springframework.data.domain.Page<Contract> findByTenantId(Long tenantId, org.springframework.data.domain.Pageable pageable);

    @Query("SELECT coalesce(sum(c.numOfPeople), 0) from Contract c where c.room.user.id = ?1")
    long sumNumOfPeople(Long ownerId);
}
