package dev.ledgerflow.reports.web;

import dev.ledgerflow.reports.report.EmpresaNotFoundException;
import dev.ledgerflow.reports.report.InvalidRangeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Maps every failure to {@code {"error": ..., "message": ...}} without exposing internals. */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(EmpresaNotFoundException.class)
    ResponseEntity<ErrorResponse> empresaNotFound(EmpresaNotFoundException e) {
        return body(HttpStatus.NOT_FOUND, "empresa_not_found", e.getMessage());
    }

    @ExceptionHandler(InvalidRangeException.class)
    ResponseEntity<ErrorResponse> invalidRange(InvalidRangeException e) {
        return body(HttpStatus.BAD_REQUEST, "invalid_range", e.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ErrorResponse> typeMismatch(MethodArgumentTypeMismatchException e) {
        return body(HttpStatus.BAD_REQUEST, "invalid_parameter",
                "Valor inválido para el parámetro '" + e.getName() + "'" + ("desde".equals(e.getName()) || "hasta".equals(e.getName()) ? " (formato YYYY-MM-DD)" : ""));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ResponseEntity<ErrorResponse> missingParameter(MissingServletRequestParameterException e) {
        return body(HttpStatus.BAD_REQUEST, "invalid_parameter", "Falta el parámetro '" + e.getParameterName() + "'");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ErrorResponse> noResource(NoResourceFoundException e) {
        return body(HttpStatus.NOT_FOUND, "not_found", "Recurso no encontrado");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ErrorResponse> methodNotAllowed(HttpRequestMethodNotSupportedException e) {
        return body(HttpStatus.METHOD_NOT_ALLOWED, "method_not_allowed", "Método no permitido");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorResponse> unexpected(Exception e) {
        log.error("Unhandled error while generating report", e);
        return body(HttpStatus.INTERNAL_SERVER_ERROR, "internal_error", "Error interno al generar el reporte");
    }

    private static ResponseEntity<ErrorResponse> body(HttpStatus status, String error, String message) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(new ErrorResponse(error, message));
    }
}
