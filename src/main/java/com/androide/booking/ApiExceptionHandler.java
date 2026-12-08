package com.androide.booking;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log=LoggerFactory.getLogger(ApiExceptionHandler.class);
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String,Object>> status(ResponseStatusException e) {
        HttpStatusCode code=e.getStatusCode();
        return body(code, e.getReason()==null?code.toString():e.getReason(), Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String,Object>> validation(MethodArgumentNotValidException e) {
        Map<String,String> fields=new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(error->fields.putIfAbsent(error.getField(),error.getDefaultMessage()));
        return body(HttpStatus.BAD_REQUEST,"Validation failed",fields);
    }

    @ExceptionHandler(DuplicateKeyException.class)
    ResponseEntity<Map<String,Object>> duplicate(DuplicateKeyException e) {
        return body(HttpStatus.CONFLICT,"A record with these details already exists",Map.of());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String,Object>> malformed(HttpMessageNotReadableException e) {
        return body(HttpStatus.BAD_REQUEST,"Request body is missing or malformed",Map.of());
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<Map<String,Object>> denied(AccessDeniedException e) {
        return body(HttpStatus.FORBIDDEN,"You do not have permission to perform this action",Map.of());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Map<String,Object>> unexpected(Exception e) {
        log.error("Unhandled API exception",e);
        return body(HttpStatus.INTERNAL_SERVER_ERROR,"An unexpected server error occurred",Map.of());
    }

    private ResponseEntity<Map<String,Object>> body(HttpStatusCode status,String message,Map<String,?> fieldErrors) {
        Map<String,Object> result=new LinkedHashMap<>();
        result.put("timestamp",OffsetDateTime.now().toString());
        result.put("status",status.value());
        result.put("error",HttpStatus.valueOf(status.value()).getReasonPhrase());
        result.put("message",message);
        result.put("fieldErrors",fieldErrors);
        return ResponseEntity.status(status).body(result);
    }
}
