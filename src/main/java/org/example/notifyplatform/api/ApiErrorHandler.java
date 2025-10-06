package org.example.notifyplatform.api;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestControllerAdvice
public class ApiErrorHandler {

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Map<String,Object>> handleValidation(MethodArgumentNotValidException ex){
    var first = ex.getBindingResult().getFieldErrors().stream().findFirst();
    String msg = first.map(e -> e.getField() + " " + e.getDefaultMessage()).orElse("Invalid request");
    return ResponseEntity.badRequest().body(Map.of(
            "error","ValidationError",
            "message", msg
    ));
  }

  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<Map<String,Object>> handleConstraintViolations(ConstraintViolationException ex){
    return ResponseEntity.badRequest().body(Map.of(
            "error","ValidationError",
            "message", ex.getMessage()
    ));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String,Object>> handleGeneric(Exception ex){
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
            "error","InternalError",
            "message","Unexpected error"
    ));
  }
}