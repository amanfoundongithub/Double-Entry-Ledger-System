package com.ledger_core.ledger_core.v2.journal.api;

import com.ledger_core.ledger_core.v2.idempotency.application.IdempotencyService;
import com.ledger_core.ledger_core.v2.journal.application.JournalPostingService;
import com.ledger_core.ledger_core.v2.security.Permission;
import com.ledger_core.ledger_core.v2.security.RequiresPermission;
import com.ledger_core.ledger_core.v2.shared.constants.HeaderConstants;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;

/**
 * Command endpoints for posting and reversing v2 journal entries.
 *
 * @author amanfoundongithub
 * @version 2.1.4
 */
@RestController
@RequestMapping("/api/v2/journal-entries")
public class JournalCommandController {

    private final JournalPostingService postingService;
    private final IdempotencyService idempotencyService;
    private final JsonMapper jsonMapper;

    public JournalCommandController(
            JournalPostingService postingService,
            IdempotencyService idempotencyService,
            JsonMapper jsonMapper
    ) {
        this.postingService = postingService;
        this.idempotencyService = idempotencyService;
        this.jsonMapper = jsonMapper;
    }

    /**
     * Posts a journal entry, returning a cached response for an identical
     * idempotent request.
     *
     * @param tenantId The owning tenant.
     * @param idempotencyKey The request idempotency key.
     * @param actor The actor creating the entry.
     * @param request The validated posting request.
     * @return The created entry or the previously recorded response.
     * @throws JacksonException If the request or response cannot be serialized.
     */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @RequiresPermission(Permission.JOURNAL_POST)
    public ResponseEntity<String> postEntry(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestHeader(value = "X-User-ID", defaultValue = "SYSTEM") String actor,
            @Valid @RequestBody PostJournalEntryRequest request
    ) throws JacksonException {
        String rawRequestJson = jsonMapper.writeValueAsString(request);
        String requestHash = idempotencyService.hashPayload(rawRequestJson);

        var existing = idempotencyService.tryAcquire(tenantId, idempotencyKey, requestHash);
        if (existing.isPresent()) {
            return ResponseEntity.status(existing.get().responseStatusCode())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(existing.get().responsePayload());
        }

        JournalEntryResponse response;
        try {
            response = postingService.postEntry(request.toCommand(tenantId, idempotencyKey, actor));
        } catch (RuntimeException exception) {
            idempotencyService.releaseLockOnFailure(tenantId, idempotencyKey);
            throw exception;
        }
        String responseJson = jsonMapper.writeValueAsString(response);

        idempotencyService.complete(tenantId, idempotencyKey, HttpStatus.CREATED.value(), responseJson);

        return ResponseEntity.created(URI.create("/api/v2/journal-entries/" + response.id()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(responseJson);
    }

    /**
     * Reverses a journal entry, returning a cached response for an identical
     * idempotent request.
     *
     * @param tenantId The owning tenant.
     * @param idempotencyKey The request idempotency key.
     * @param actor The actor creating the reversal.
     * @param id The identifier of the entry to reverse.
     * @param request The validated reversal request.
     * @return The created reversal or the previously recorded response.
     * @throws JacksonException If the request or response cannot be serialized.
     */
    @PostMapping(value = "/{id}/reverse", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @RequiresPermission(Permission.JOURNAL_REVERSE)
    public ResponseEntity<String> reverseEntry(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestHeader(value = "X-User-ID", defaultValue = "SYSTEM") String actor,
            @PathVariable("id") String id,
            @Valid @RequestBody ReverseJournalEntryRequest request
    ) throws JacksonException {
        String rawRequestJson = jsonMapper.writeValueAsString(request);
        String requestHash = idempotencyService.hashPayload(rawRequestJson);

        var existing = idempotencyService.tryAcquire(tenantId, idempotencyKey, requestHash);
        if (existing.isPresent()) {
            return ResponseEntity.status(existing.get().responseStatusCode())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(existing.get().responsePayload());
        }

        JournalEntryResponse response;
        try {
            response = postingService.reverseEntry(request.toCommand(tenantId, id, idempotencyKey, actor));
        } catch (RuntimeException exception) {
            idempotencyService.releaseLockOnFailure(tenantId, idempotencyKey);
            throw exception;
        }
        String responseJson = jsonMapper.writeValueAsString(response);

        idempotencyService.complete(tenantId, idempotencyKey, HttpStatus.CREATED.value(), responseJson);

        return ResponseEntity.created(URI.create("/api/v2/journal-entries/" + response.id()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(responseJson);
    }
}