package com.licensis.notaire.config;

import com.licensis.notaire.adapter.in.web.support.ErrorResponses;
import com.licensis.notaire.exception.BudgetRuleViolationException;
import com.licensis.notaire.exception.BusinessValidationException;
import com.licensis.notaire.exception.ProtocolNumberConflictException;
import com.licensis.notaire.exception.ErrorResponse;
import com.licensis.notaire.exception.NotaireException;
import com.licensis.notaire.exception.ResourceNotFoundException;
import com.licensis.notaire.observability.StructuredLogger;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import tools.jackson.databind.DatabindException;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.MismatchedInputException;

/**
 * Global exception handler for all REST controllers.
 * Provides consistent error responses with structured logging.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final StructuredLogger STRUCTURED_LOG = StructuredLogger.getInstance();

    /**
     * A budget money rule refused the write (issue #2616). One log line carries
     * the budget id and the rule; the body is the standard error with the code.
     */
    @ExceptionHandler({BudgetRuleViolationException.class})
    public ResponseEntity<ErrorResponse> handleBudgetRuleViolation(
            BudgetRuleViolationException ex,
            HttpServletRequest request) {
        LOG.warn("Budget money rule refused: budgetId={} rule={}", ex.getBudgetId(), ex.getRule().name());
        ErrorResponse errorResponse = new ErrorResponse(
            409,
            HttpStatus.CONFLICT.getReasonPhrase(),
            ex.getMessage(),
            request.getRequestURI()
        );
        errorResponse.setDetails(Map.of("rule", ex.getRule().name()));
        return new ResponseEntity<>(errorResponse, HttpStatus.CONFLICT);
    }

    /**
     * A protocol-number rule refused the write (issue #2614). One log line carries
     * the rule, number, notary id, year and protocol; the body is the standard error.
     */
    @ExceptionHandler({ProtocolNumberConflictException.class})
    public ResponseEntity<ErrorResponse> handleProtocolNumberConflict(
            ProtocolNumberConflictException ex,
            HttpServletRequest request) {
        LOG.warn(
                "numbering refused rule={} number={} notaryId={} year={} kind={}",
                ex.getRule().name(),
                ex.getNumber(),
                ex.getNotaryId(),
                ex.getYear(),
                ex.getProtocol());
        ErrorResponse errorResponse = new ErrorResponse(
            409,
            HttpStatus.CONFLICT.getReasonPhrase(),
            ex.getMessage(),
            request.getRequestURI()
        );
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("rule", ex.getRule().name());
        if (ex.getNumber() != null) {
            details.put("number", ex.getNumber());
        }
        if (ex.getNotaryId() != null) {
            details.put("notaryId", ex.getNotaryId());
        }
        if (ex.getYear() != null) {
            details.put("year", ex.getYear());
        }
        if (ex.getProtocol() != null) {
            details.put("protocol", ex.getProtocol());
        }
        errorResponse.setDetails(details);
        return new ResponseEntity<>(errorResponse, HttpStatus.CONFLICT);
    }

    /**
     * Handle NotaireException and its subclasses.
     *
     * @param ex      the exception
     * @param request the HTTP request
     * @return error response entity
     */
    @ExceptionHandler({NotaireException.class})
    public ResponseEntity<ErrorResponse> handleNotaireException(
            NotaireException ex,
            HttpServletRequest request) {
        int statusCode = ex.getStatusCode();
        ErrorResponse errorResponse = new ErrorResponse(
            statusCode,
            HttpStatus.valueOf(statusCode).getReasonPhrase(),
            ex.getMessage(),
            request.getRequestURI()
        );
        // Match ErrorResponses: client faults (4xx) are WARN; server faults stay ERROR (#1712).
        Map<String, Object> context = Map.of(
            "statusCode", statusCode,
            "path", request.getRequestURI(),
            "method", request.getMethod(),
            "exception", ex.getClass().getSimpleName(),
            "exceptionMessage", ex.getMessage() == null ? "" : ex.getMessage()
        );
        if (statusCode >= 500) {
            STRUCTURED_LOG.logError("Notaire exception occurred", ex, context);
        } else {
            STRUCTURED_LOG.logWarn("Notaire client exception", context);
        }
        return new ResponseEntity<>(errorResponse, HttpStatus.valueOf(statusCode));
    }

    /**
     * Handle ResourceNotFoundException.
     *
     * @param ex      the exception
     * @param request the HTTP request
     * @return 404 error response entity
     */
    @ExceptionHandler({ResourceNotFoundException.class})
    public ResponseEntity<ErrorResponse> handleResourceNotFoundException(
            ResourceNotFoundException ex,
            HttpServletRequest request) {
        ErrorResponse errorResponse = new ErrorResponse(
            404,
            HttpStatus.NOT_FOUND.getReasonPhrase(),
            ex.getMessage(),
            request.getRequestURI()
        );
        STRUCTURED_LOG.logWarn(
            "Resource not found",
            Map.of(
                "path", request.getRequestURI(),
                "message", ex.getMessage()
            )
        );
        return new ResponseEntity<>(errorResponse, HttpStatus.NOT_FOUND);
    }

    /**
     * Handle BusinessValidationException.
     *
     * @param ex      the exception
     * @param request the HTTP request
     * @return 400 error response entity
     */
    @ExceptionHandler({BusinessValidationException.class})
    public ResponseEntity<ErrorResponse> handleBusinessValidationException(
            BusinessValidationException ex,
            HttpServletRequest request) {
        ErrorResponse errorResponse = new ErrorResponse(
            400,
            HttpStatus.BAD_REQUEST.getReasonPhrase(),
            ex.getMessage(),
            request.getRequestURI()
        );
        STRUCTURED_LOG.logWarn(
            "Business validation failed",
            Map.of(
                "path", request.getRequestURI(),
                "message", ex.getMessage()
            )
        );
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    /**
     * Handle bean validation failures on {@code @RequestBody} arguments (issue #561).
     * Overrides the superclass's default {@code ProblemDetail} handling to keep the
     * project's own {@link ErrorResponse} shape consistent across all error responses.
     *
     * @param ex      the exception
     * @param headers the HTTP headers
     * @param status  the HTTP status
     * @param request the web request
     * @return 400 error response entity
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
                .collect(Collectors.joining("; "));
        String path = request.getDescription(false).replace("uri=", "");
        ErrorResponse errorResponse = new ErrorResponse(
            400,
            HttpStatus.BAD_REQUEST.getReasonPhrase(),
            message,
            path
        );
        STRUCTURED_LOG.logWarn(
            "Request body validation failed",
            Map.of(
                "path", path,
                "message", message
            )
        );
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    /**
     * An unreadable JSON body, including a calendar day that carries a time or a zone,
     * answers 400 naming the field. The parser message and the value are not echoed (#2617).
     */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        String field = fieldOf(ex);
        String message;
        if (field == null) {
            message = "The request body could not be read";
        } else if (isCalendarDayFailure(ex)) {
            message = field + ": is not a calendar day";
        } else {
            message = field + ": is not valid";
        }
        String path = request.getDescription(false).replace("uri=", "");
        ErrorResponse errorResponse = new ErrorResponse(
            400,
            HttpStatus.BAD_REQUEST.getReasonPhrase(),
            message,
            path
        );
        STRUCTURED_LOG.logWarn(
            "Request body could not be read",
            Map.of(
                "path", path,
                "message", message
            )
        );
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    /**
     * A query parameter that is not a calendar day answers 400 naming the field (#2617).
     */
    @ExceptionHandler({MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorResponse> handleMethodArgumentTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request) {
        String field = ex.getName();
        String message = LocalDate.class.equals(ex.getRequiredType())
                ? field + ": is not a calendar day"
                : field + ": is not valid";
        ErrorResponse errorResponse = new ErrorResponse(
            400,
            HttpStatus.BAD_REQUEST.getReasonPhrase(),
            message,
            request.getRequestURI()
        );
        STRUCTURED_LOG.logWarn(
            "Request parameter could not be read",
            Map.of(
                "path", request.getRequestURI(),
                "message", message
            )
        );
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    private static boolean isCalendarDayFailure(HttpMessageNotReadableException ex) {
        Throwable cause = ex;
        while (cause != null) {
            String text = cause.getMessage();
            if (text != null && text.contains("unreadable calendar day")) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    private static String fieldOf(HttpMessageNotReadableException ex) {
        Throwable cause = ex.getCause();
        while (cause != null) {
            if (cause instanceof DatabindException databind && !databind.getPath().isEmpty()) {
                var last = databind.getPath().get(databind.getPath().size() - 1);
                if (last.getPropertyName() != null) {
                    return last.getPropertyName();
                }
            }
            if (cause instanceof InvalidFormatException || cause instanceof MismatchedInputException) {
                break;
            }
            cause = cause.getCause();
        }
        return null;
    }

    /**
     * Handle bean validation failures on {@code @RequestParam}/{@code @PathVariable}
     * arguments, raised when the controller class is annotated {@code @Validated} (issue #561).
     *
     * @param ex      the exception
     * @param request the HTTP request
     * @return 400 error response entity
     */
    @ExceptionHandler({ConstraintViolationException.class})
    public ResponseEntity<ErrorResponse> handleConstraintViolationException(
            ConstraintViolationException ex,
            HttpServletRequest request) {
        String message = ex.getConstraintViolations().stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .collect(Collectors.joining("; "));
        ErrorResponse errorResponse = new ErrorResponse(
            400,
            HttpStatus.BAD_REQUEST.getReasonPhrase(),
            message,
            request.getRequestURI()
        );
        STRUCTURED_LOG.logWarn(
            "Request parameter validation failed",
            Map.of(
                "path", request.getRequestURI(),
                "message", message
            )
        );
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    /**
     * Handle constraint violations raised by the persistence layer (e.g. NOT NULL,
     * unique, or foreign key violations) as a client error rather than a bare 500,
     * since they stem from the request payload, not a server fault. A unique-constraint
     * violation (a duplicate) answers 409 Conflict; NOT NULL, foreign-key and check violations
     * answer 400 (issue #579, Owner decision Oct 9).
     *
     * @param ex      the exception
     * @param request the HTTP request
     * @return 409 for a duplicate, 400 otherwise
     */
    @ExceptionHandler({DataIntegrityViolationException.class})
    public ResponseEntity<ErrorResponse> handleDataIntegrityViolationException(
            DataIntegrityViolationException ex,
            HttpServletRequest request) {
        HttpStatus status = ErrorResponses.isUniqueViolation(ex) ? HttpStatus.CONFLICT : HttpStatus.BAD_REQUEST;
        ErrorResponse errorResponse = new ErrorResponse(
            status.value(),
            status.getReasonPhrase(),
            status == HttpStatus.CONFLICT ? ErrorResponses.DUPLICATE_MESSAGE : ErrorResponses.CONSTRAINT_MESSAGE,
            request.getRequestURI()
        );
        STRUCTURED_LOG.logWarn(
            status == HttpStatus.CONFLICT ? "Unique constraint violation" : "Data integrity violation",
            Map.of(
                "path", request.getRequestURI(),
                "method", request.getMethod()
            )
        );
        return new ResponseEntity<>(errorResponse, status);
    }

    /**
     * Handle an optimistic-lock failure that escaped a controller: the update carried a stale
     * {@code version}. Answers {@code 409 Conflict} with a safe message instead of 500
     * (issue #655, Owner decision Oct 9).
     *
     * @param ex      the exception
     * @param request the HTTP request
     * @return 409 error response entity
     */
    @ExceptionHandler({OptimisticLockingFailureException.class, jakarta.persistence.OptimisticLockException.class})
    public ResponseEntity<ErrorResponse> handleOptimisticLockFailure(
            Exception ex,
            HttpServletRequest request) {
        ErrorResponse errorResponse = new ErrorResponse(
            HttpStatus.CONFLICT.value(),
            HttpStatus.CONFLICT.getReasonPhrase(),
            ErrorResponses.STALE_VERSION_MESSAGE,
            request.getRequestURI()
        );
        STRUCTURED_LOG.logWarn(
            "Optimistic lock failure (stale version)",
            Map.of(
                "path", request.getRequestURI(),
                "method", request.getMethod()
            )
        );
        return new ResponseEntity<>(errorResponse, HttpStatus.CONFLICT);
    }

    /**
     * Handle all other exceptions.
     *
     * @param ex      the exception
     * @param request the HTTP request
     * @return 500 error response entity
     */
    @ExceptionHandler({Exception.class})
    public ResponseEntity<ErrorResponse> handleGenericException(
            Exception ex,
            HttpServletRequest request) {
        ErrorResponse errorResponse = new ErrorResponse(
            500,
            HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase(),
            "An unexpected error occurred",
            request.getRequestURI()
        );
        STRUCTURED_LOG.logError(
            "Unexpected exception occurred",
            ex,
            Map.of(
                "path", request.getRequestURI(),
                "method", request.getMethod(),
                "exceptionType", ex.getClass().getSimpleName()
            )
        );
        return new ResponseEntity<>(errorResponse, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
