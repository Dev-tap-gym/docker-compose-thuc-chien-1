package com.cntt.rentalmanagement.services;

import com.cntt.rentalmanagement.domain.models.User;
import com.cntt.rentalmanagement.domain.payload.request.RoleRequest;
import com.cntt.rentalmanagement.domain.payload.request.SendEmailRequest;
import com.cntt.rentalmanagement.domain.payload.response.MessageResponse;
import org.springframework.data.domain.Page;

public interface AccountService {

    Page<User> getAllAccount(String keyword, Integer pageNo, Integer pageSize);

    Page<User> publicOwners(Integer pageNo, Integer pageSize);

    User getAccountById(Long id);

    MessageResponse sendEmailForRentaler(Long id, SendEmailRequest sendEmailRequest);

    MessageResponse divideAuthorization(Long id, RoleRequest roleRequest);

    MessageResponse sendEmailForRentaler(SendEmailRequest sendEmailRequest);

    MessageResponse sendEmailOfCustomer(SendEmailRequest sendEmailRequest);
}
