package com.ummm.shared.exception;
import com.ummm.shared.response.ApiError;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
/** Turns exceptions into the common ApiError shape. Dev1 owns; add handlers by pull request. */
@RestControllerAdvice
public class GlobalExceptionHandler {
  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<ApiError> validation(MethodArgumentNotValidException e) {
    Map<String,String> f = new HashMap<>();
    e.getBindingResult().getFieldErrors().forEach(x -> f.put(x.getField(), String.valueOf(x.getDefaultMessage())));
    return ResponseEntity.badRequest().body(new ApiError(400, "VALIDATION_ERROR", "Invalid request", f));
  }
  @ExceptionHandler(IllegalArgumentException.class)
  ResponseEntity<ApiError> bad(IllegalArgumentException e) {
    return ResponseEntity.badRequest().body(new ApiError(400, "BAD_REQUEST", e.getMessage(), Map.of()));
  }
}
