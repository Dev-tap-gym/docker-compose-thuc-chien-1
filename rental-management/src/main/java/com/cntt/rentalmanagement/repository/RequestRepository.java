package com.cntt.rentalmanagement.repository;

import com.cntt.rentalmanagement.domain.models.Request;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


public interface RequestRepository extends JpaRepository<Request, Long>, RequestCustomRepository {
    @org.springframework.data.jpa.repository.Query("select r from Request r where r.customerId = ?1 and " +
            "(r.name like concat('%', ?2, '%') or r.room.title like concat('%', ?2, '%'))")
    org.springframework.data.domain.Page<Request> findForCustomer(Long id, String keyword, org.springframework.data.domain.Pageable pageable);
}
