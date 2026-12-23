package com.cntt.rentalmanagement;

import com.cntt.rentalmanagement.domain.models.User;
import com.cntt.rentalmanagement.exception.BadRequestException;
import com.cntt.rentalmanagement.repository.UserRepository;
import com.cntt.rentalmanagement.services.AccountLinks;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static com.cntt.rentalmanagement.services.AccountLinks.Purpose.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountLinksTest {
    private final User user = new User();
    private final UserRepository users = mock(UserRepository.class);
    private final AccountLinks links = new AccountLinks(users);

    AccountLinksTest() {
        when(users.findByEmailTokenHash(anyString())).thenAnswer(call ->
                Optional.of(user).filter(u -> call.getArgument(0).equals(u.getEmailTokenHash())));
    }

    @Test
    void tokensArePurposeBoundAndSingleUse() {
        String token = links.issue(user, CONFIRM);
        assertNotEquals(token, user.getEmailTokenHash());
        assertFalse(new ObjectMapper().valueToTree(user).has("emailTokenHash"));
        assertThrows(BadRequestException.class, () -> links.consume(token, RESET));
        assertSame(user, links.consume(token, CONFIRM));
        assertThrows(BadRequestException.class, () -> links.consume(token, CONFIRM));
    }

    @Test
    void newerRequestsAndExpiryInvalidateLinks() {
        String old = links.issue(user, RESET);
        String latest = links.issue(user, RESET);
        assertThrows(BadRequestException.class, () -> links.consume(old, RESET));
        user.setEmailTokenExpiresAt(Instant.now().minusSeconds(1));
        assertThrows(BadRequestException.class, () -> links.consume(latest, RESET));
    }
}
