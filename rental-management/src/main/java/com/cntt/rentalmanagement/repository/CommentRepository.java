package com.cntt.rentalmanagement.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cntt.rentalmanagement.domain.models.Comment;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    boolean existsByRoomsAndUser(com.cntt.rentalmanagement.domain.models.Room room, com.cntt.rentalmanagement.domain.models.User user);

}
