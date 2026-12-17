package cl.mayor.artifact.pos.web;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.util.Map;

@RestControllerAdvice
public class ManejadorErrores {
    private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> conflicto(IllegalStateException e, HttpServletRequest req) {
        log.warn("[NEGOCIO] {} {} -> 409 {}", req.getMethod(), req.getRequestURI(), e.getMessage());
        return ResponseEntity.status(409).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> invalido(IllegalArgumentException e, HttpServletRequest req) {
        log.warn("[NEGOCIO] {} {} -> 400 {}", req.getMethod(), req.getRequestURI(), e.getMessage());
        return ResponseEntity.status(400).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> prohibido(AccessDeniedException e, HttpServletRequest req) {
        log.warn("[SEGURIDAD] {} {} -> 403 {}", req.getMethod(), req.getRequestURI(), e.getMessage());
        return ResponseEntity.status(403).body(Map.of("error", "No tienes permiso para esta acción"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> interno(Exception e, HttpServletRequest req) {
        log.error("[ERROR] {} {} -> 500", req.getMethod(), req.getRequestURI(), e);
        return ResponseEntity.status(500).body(Map.of("error", "Error interno, intenta de nuevo"));
    }
    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    public ResponseEntity<Map<String, String>> noRecurso(
            org.springframework.web.servlet.resource.NoResourceFoundException e, HttpServletRequest req) {
        log.debug("[404] {} {}", req.getMethod(), req.getRequestURI());
        return ResponseEntity.status(404).body(Map.of("error", "Recurso no encontrado"));
    }
}
