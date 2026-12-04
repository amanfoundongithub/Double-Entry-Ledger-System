package com.ledger_core.ledger_core.v2.shared.api;

import com.ledger_core.ledger_core.shared.audit.CorrelationContext;
import com.ledger_core.ledger_core.v2.shared.exceptions.ApiException;
import com.ledger_core.ledger_core.v2.shared.exceptions.DomainException;
import com.ledger_core.ledger_core.v2.shared.exceptions.ImbalancedEntryException;
import com.ledger_core.ledger_core.v2.shared.exceptions.PeriodClosedException;

import org.slf4j.MDC;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.stream.Collectors;

/**
 *
 * Exception responses for v2 controllers.
 * 
 * @author amanfoundongithub
 * @version 2.1.4
 * 
 */
@RestControllerAdvice(
        basePackages = "com.ledger_core.ledger_core.v2",
        name = "RestControllerAdvisorV2"
)
public class GlobalExceptionHandlerV2 {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ProblemDetail> handleApiException(ApiException ex) {
        ProblemDetail problem = enrich(
                ProblemDetail.forStatusAndDetail(ex.status(), ex.getMessage()),
                ex.status().getReasonPhrase()
        );
        problem.setProperty("code", ex.code());
        ResponseEntity.BodyBuilder response = ResponseEntity.status(ex.status());
        if (ex.status() == HttpStatus.UNAUTHORIZED) {
            response.header(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        }
        return response.body(problem);
    }

    @ExceptionHandler(ImbalancedEntryException.class)
    public ProblemDetail handleImbalancedEntry(ImbalancedEntryException ex) {
        return enrich(
                ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage()),
                "Imbalanced Journal Entry"
        );
    }

    @ExceptionHandler(PeriodClosedException.class)
    public ProblemDetail handlePeriodClosed(PeriodClosedException ex) {
        return enrich(
                ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage()),
                "Accounting Period Not Open"
        );
    }

    @ExceptionHandler({DomainException.class, IllegalArgumentException.class})
    public ProblemDetail handleDomainException(RuntimeException ex) {
        return enrich(
                ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage()),
                "Ledger Domain Violation"
        );
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ProblemDetail handleDuplicateKey(DuplicateKeyException ex) {
        return enrich(
                ProblemDetail.forStatusAndDetail(
                        HttpStatus.CONFLICT,
                        "Duplicate unique key or concurrent idempotency conflict"
                ),
                "Conflict"
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        String details = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return enrich(
                ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, details),
                "Validation Failed"
        );
    }

    private ProblemDetail enrich(ProblemDetail problem, String title) {
        problem.setTitle(title);
        problem.setProperty("timestamp", Instant.now());
        String correlationId = MDC.get(CorrelationContext.MDC_KEY);
        if (correlationId != null && !correlationId.isBlank()) {
            problem.setProperty("correlationId", correlationId);
        }
        return problem;
    }
}