package com.cntt.rentalmanagement.services;

import com.cntt.rentalmanagement.repository.UserRepository;
import com.cntt.rentalmanagement.domain.enums.LockedStatus;
import com.cntt.rentalmanagement.domain.models.Room;
import org.springframework.security.access.AccessDeniedException;
import com.cntt.rentalmanagement.secruity.UserPrincipal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;



public abstract class BaseService {
    @Autowired
    UserRepository userRepository;

    public static Pageable pageOf(int pageNo, int pageSize) {
        return PageRequest.of(Math.max(0, pageNo - 1), Math.min(Math.max(1, pageSize), 100));
    }

    protected void requireOwner(Room room) {
        if (!getUserId().equals(room.getUser().getId())) {
            throw new AccessDeniedException("Bạn không quản lý phòng này.");
        }
    }

    // Hidden, removed or unapproved rooms are only visible to their owner and admins.
    protected static boolean isVisible(Room room) {
        Authentication viewer = SecurityContextHolder.getContext().getAuthentication();
        return (Boolean.TRUE.equals(room.getIsApprove()) && !Boolean.TRUE.equals(room.getIsRemove())
                && room.getIsLocked() != LockedStatus.DISABLE)
                || viewer.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))
                || (viewer.getPrincipal() instanceof UserPrincipal
                && ((UserPrincipal) viewer.getPrincipal()).getId().equals(room.getUser().getId()));
    }

    protected Long tenantForPhone(String phone) {
        if (phone == null || phone.isBlank()) return null;
        return userRepository.findByPhone(phone.trim()).map(user -> user.getId()).orElse(null);
    }

    public String getUsername(){
        UserPrincipal user = (UserPrincipal) SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal();
        return user.getUsername();
    }

    public Long getUserId(){
        UserPrincipal user = (UserPrincipal) SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal();
        return user.getId();
    }

}
