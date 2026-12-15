package cl.esucar.tutor.controller;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiExceptionHandler {
    public record ApiError(int status, String mensaje, Map<String, String> campos) { }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> negocio(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(new ApiError(
                e.getStatusCode().value(), e.getReason() == null ? "Solicitud rechazada" : e.getReason(), Map.of()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validacion(MethodArgumentNotValidException e) {
        Map<String, String> campos = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(
                f -> campos.putIfAbsent(f.getField(), f.getDefaultMessage()));
        return ResponseEntity.badRequest().body(new ApiError(400, "Revisa los campos enviados", campos));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> json(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(new ApiError(400, "El JSON no tiene un formato válido", Map.of()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> duplicado(DataIntegrityViolationException e) {
        return ResponseEntity.status(409).body(new ApiError(409,
                "Los datos entran en conflicto con un registro existente", Map.of()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> inesperada(Exception e) {
        return ResponseEntity.status(500).body(new ApiError(500,
                "Error interno: " + e.getClass().getSimpleName(), Map.of()));
    }
}
