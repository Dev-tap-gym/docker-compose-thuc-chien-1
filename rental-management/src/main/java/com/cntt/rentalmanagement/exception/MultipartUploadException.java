package com.cntt.rentalmanagement.exception;

import com.cntt.rentalmanagement.domain.payload.response.MessageResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;


@RestControllerAdvice
public class MultipartUploadException {

    @ExceptionHandler(RateLimitExceeded.class)
    public ResponseEntity<MessageResponse> handleRateLimit(RateLimitExceeded e) {
        long delay = e.getRetryAfterSeconds();
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header("Retry-After", Long.toString(delay))
                .body(MessageResponse.builder()
                        .message("Quá nhiều yêu cầu. Vui lòng thử lại sau " + delay + " giây.").build());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<MessageResponse> handleUploadError(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(MessageResponse.builder().message(e.getReason()).build());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<MessageResponse> handlerFileUpload(MaxUploadSizeExceededException exception) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(MessageResponse.builder().message("Tổng dung lượng tải lên vượt quá giới hạn.").build());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<MessageResponse> handleValidation(MethodArgumentNotValidException e) {
        // Only the @Size rules carry a message written for users.
        String message = e.getFieldErrors().stream().filter(error -> "Size".equals(error.getCode()))
                .map(error -> error.getDefaultMessage()).findFirst().orElse("Dữ liệu không hợp lệ.");
        return ResponseEntity.badRequest().body(MessageResponse.builder().message(message).build());
    }

    @ExceptionHandler({ IllegalArgumentException.class })
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<?> handleException(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(MessageResponse.builder().message("Dữ liệu không hợp lệ.").build());
    }

    @ExceptionHandler({ BadRequestException.class })
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<?> handleException(Exception e) {
        return ResponseEntity.badRequest().body(MessageResponse.builder().message(e.getMessage()).build());
    }
}
