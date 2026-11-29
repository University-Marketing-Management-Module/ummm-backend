package com.ummm.shared.exception;

import com.ummm.shared.response.ApiError;
import java.util.*;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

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

  /** Missing or malformed JSON body. */
  @ExceptionHandler(HttpMessageNotReadableException.class)
  ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException e) {
    return ResponseEntity.badRequest().body(new ApiError(400, "BAD_REQUEST", "Request body is missing or malformed", Map.of()));
  }

  /** Errors such as 401 or 404 thrown with ResponseStatusException. */
  @ExceptionHandler(ResponseStatusException.class)
  ResponseEntity<ApiError> status(ResponseStatusException e) {
    HttpStatus s = HttpStatus.valueOf(e.getStatusCode().value());
    String message = e.getReason() != null ? e.getReason() : s.getReasonPhrase();
    return ResponseEntity.status(s).body(new ApiError(s.value(), s.name(), message, Map.of()));
  }
}