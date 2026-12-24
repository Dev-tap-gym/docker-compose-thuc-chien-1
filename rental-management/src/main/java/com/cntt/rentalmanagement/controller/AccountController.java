package com.cntt.rentalmanagement.controller;

import com.cntt.rentalmanagement.domain.payload.request.RoleRequest;
import com.cntt.rentalmanagement.domain.payload.request.SendEmailRequest;
import com.cntt.rentalmanagement.services.AccountService;
import com.cntt.rentalmanagement.services.RateLimits;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/account")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;
    private final RateLimits limits;

    @GetMapping
    public ResponseEntity<?> getAllAccount(@RequestParam(required = false) String keyword,
                                            @RequestParam Integer pageNo,
                                            @RequestParam Integer pageSize) {
        return ResponseEntity.ok(accountService.getAllAccount(keyword,pageNo,pageSize));
    }

    @GetMapping("/customer")
    public ResponseEntity<?> getAllAccountForCustomer(@RequestParam(required = false) String keyword,
                                            @RequestParam Integer pageNo,
                                            @RequestParam Integer pageSize) {
        return ResponseEntity.ok(accountService.publicOwners(pageNo,pageSize));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getAccountById(@PathVariable Long id) {
        return ResponseEntity.ok(accountService.getAccountById(id));
    }

    @PostMapping("/send-email/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> sendEmail(@PathVariable Long id, @Valid @RequestBody SendEmailRequest sendEmailRequest) {
        return ResponseEntity.ok(accountService.sendEmailForRentaler(id, sendEmailRequest));
    }

    @PostMapping("/send-mail/contact")
    public ResponseEntity<?> sendEmailForContact(@Valid @RequestBody SendEmailRequest sendEmailRequest) {
        limits.contactEmail(sendEmailRequest.getToEmail());
        return ResponseEntity.ok(accountService.sendEmailForRentaler(sendEmailRequest));
    }

    @PostMapping("/send-mail-rentaler")
    public ResponseEntity<?> sendEmailForRentaler(@Valid @RequestBody SendEmailRequest sendEmailRequest) {
        return ResponseEntity.ok(accountService.sendEmailOfCustomer(sendEmailRequest));
    }

    @PostMapping("/{id}/authorization")
    public ResponseEntity<?> divideAuthorization(@PathVariable Long id, @RequestBody RoleRequest roleRequest) {
        return ResponseEntity.ok(accountService.divideAuthorization(id, roleRequest));
    }
}
