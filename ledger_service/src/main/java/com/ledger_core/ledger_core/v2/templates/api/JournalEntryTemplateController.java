package com.ledger_core.ledger_core.v2.templates.api;

import com.ledger_core.ledger_core.v2.idempotency.application.IdempotencyService;
import com.ledger_core.ledger_core.v2.journal.api.JournalEntryResponse;
import com.ledger_core.ledger_core.v2.journal.api.PostJournalEntryCommand;
import com.ledger_core.ledger_core.v2.journal.application.JournalPostingService;
import com.ledger_core.ledger_core.v2.security.Permission;
import com.ledger_core.ledger_core.v2.security.RequiresPermission;
import com.ledger_core.ledger_core.v2.templates.application.JournalEntryTemplateCommandService;
import com.ledger_core.ledger_core.v2.templates.application.JournalEntryTemplateInstantiationService;
import com.ledger_core.ledger_core.v2.templates.application.JournalEntryTemplateQueryService;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateCategory;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController("journalEntryTemplateControllerV2")
@RequestMapping("/api/v2/templates")
public class JournalEntryTemplateController {

    private final JournalEntryTemplateCommandService commandService;
    private final JournalEntryTemplateQueryService queryService;
    private final JournalEntryTemplateInstantiationService instantiationService;
    private final JournalPostingService journalPostingService;
    private final IdempotencyService idempotencyService;
    private final JsonMapper jsonMapper;

    public JournalEntryTemplateController(
            JournalEntryTemplateCommandService commandService,
            JournalEntryTemplateQueryService queryService,
            JournalEntryTemplateInstantiationService instantiationService,
            JournalPostingService journalPostingService,
            IdempotencyService idempotencyService,
            JsonMapper jsonMapper
    ) {
        this.commandService = commandService;
        this.queryService = queryService;
        this.instantiationService = instantiationService;
        this.journalPostingService = journalPostingService;
        this.idempotencyService = idempotencyService;
        this.jsonMapper = jsonMapper;
    }

    // --- Write Operations (Commands) ---

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @RequiresPermission(Permission.TEMPLATE_WRITE)
    public ResponseEntity<TemplateResponse> createTemplate(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @RequestHeader(value = "X-User-ID", defaultValue = "SYSTEM") String actor,
            @Valid @RequestBody CreateTemplateRequest req
    ) {
        TemplateResponse created = commandService.createCustomTemplate(req.toCommand(tenantId, actor));
        return ResponseEntity
                .created(URI.create("/api/v2/templates/" + created.id()))
                .body(created);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @RequiresPermission(Permission.TEMPLATE_WRITE)
    public ResponseEntity<TemplateResponse> updateTemplate(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @RequestHeader(value = "X-User-ID", defaultValue = "SYSTEM") String actor,
            @PathVariable String id,
            @Valid @RequestBody UpdateTemplateRequest req
    ) {
        TemplateResponse updated = commandService.updateTemplate(req.toCommand(tenantId, id, actor));
        return ResponseEntity.ok(updated);
    }

    @PatchMapping("/{id}/activate")
    @RequiresPermission(Permission.TEMPLATE_WRITE)
    public ResponseEntity<TemplateResponse> activateTemplate(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @RequestHeader(value = "X-User-ID", defaultValue = "SYSTEM") String actor,
            @PathVariable String id
    ) {
        return ResponseEntity.ok(commandService.activateTemplate(tenantId, id, actor));
    }

    @PatchMapping("/{id}/deactivate")
    @RequiresPermission(Permission.TEMPLATE_WRITE)
    public ResponseEntity<TemplateResponse> deactivateTemplate(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @RequestHeader(value = "X-User-ID", defaultValue = "SYSTEM") String actor,
            @PathVariable String id
    ) {
        return ResponseEntity.ok(commandService.deactivateTemplate(tenantId, id, actor));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(Permission.TEMPLATE_WRITE)
    public void deleteTemplate(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @PathVariable String id
    ) {
        commandService.deleteTemplate(tenantId, id);
    }

    @PostMapping("/{id}/advance-schedule")
    @RequiresPermission(Permission.TEMPLATE_POST)
    public ResponseEntity<TemplateResponse> advanceSchedule(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @PathVariable String id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate executionDate
    ) {
        return ResponseEntity.ok(commandService.advanceSchedule(tenantId, id, executionDate));
    }

    /**
     * Instantiates a template and commits the resulting Journal Entry into the ledger.
     */
    @PostMapping(value = "/{code}/instantiate", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @RequiresPermission({Permission.TEMPLATE_POST, Permission.JOURNAL_POST})
    public ResponseEntity<String> instantiateAndPost(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestHeader(value = "X-User-ID", defaultValue = "SYSTEM") String actor,
            @PathVariable String code,
            @Valid @RequestBody InstantiateTemplateRequest request
    ) throws JacksonException {
        String rawJson = jsonMapper.writeValueAsString(request);
        String requestHash = idempotencyService.hashPayload(rawJson);

        var existing = idempotencyService.tryAcquire(tenantId, idempotencyKey, requestHash);
        if (existing.isPresent()) {
            return ResponseEntity.status(existing.get().responseStatusCode())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(existing.get().responsePayload());
        }

        try {
            PostJournalEntryCommand command = instantiationService.instantiate(
                    tenantId,
                    code,
                    request.baseAmount(),
                    request.reference(),
                    request.descriptionOverride(),
                    request.periodId(),
                    idempotencyKey,
                    request.postingDate(),
                    actor
            );

            JournalEntryResponse postedEntry = journalPostingService.postEntry(command);

            commandService.advanceScheduleAfterPost(tenantId, command.metadata().get("templateId"));

            String responsePayload = jsonMapper.writeValueAsString(postedEntry);
            idempotencyService.complete(tenantId, idempotencyKey, HttpStatus.CREATED.value(), responsePayload);

            return ResponseEntity.created(URI.create("/api/v2/journal-entries/" + postedEntry.id()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(responsePayload);
        } catch (Exception ex) {
            idempotencyService.releaseLockOnFailure(tenantId, idempotencyKey);
            throw ex;
        }
    }

    // --- Read Operations (Queries) ---

    @GetMapping("/{id}")
    @RequiresPermission(Permission.TEMPLATE_READ)
    public ResponseEntity<TemplateResponse> getById(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @PathVariable String id
    ) {
        return ResponseEntity.ok(queryService.getById(tenantId, id));
    }

    @GetMapping("/code/{code}")
    @RequiresPermission(Permission.TEMPLATE_READ)
    public ResponseEntity<TemplateResponse> getByCode(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @PathVariable String code
    ) {
        return ResponseEntity.ok(queryService.getByCode(tenantId, code));
    }

    @GetMapping
    @RequiresPermission(Permission.TEMPLATE_READ)
    public ResponseEntity<Page<TemplateResponse>> listTemplates(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @RequestParam(required = false) TemplateCategory category,
            @RequestParam(defaultValue = "true") boolean activeOnly,
            @PageableDefault(size = 20, sort = "code", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        return ResponseEntity.ok(queryService.listTemplates(tenantId, category, activeOnly, pageable));
    }

    @GetMapping("/schedules/due")
    @RequiresPermission(Permission.TEMPLATE_READ)
    public ResponseEntity<List<TemplateResponse>> getDueRecurringTemplates(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOfDate
    ) {
        LocalDate effectiveDate = asOfDate != null ? asOfDate : LocalDate.now();
        return ResponseEntity.ok(queryService.findDueRecurringTemplates(tenantId, effectiveDate));
    }
}