package com.ledger_core.ledger_core.v2.templates.application;

import com.ledger_core.ledger_core.v2.accounts.domain.NormalSide;
import com.ledger_core.ledger_core.v2.journal.api.PostJournalEntryCommand;
import com.ledger_core.ledger_core.v2.journal.api.PostJournalLineCommand;
import com.ledger_core.ledger_core.v2.journal.domain.EntryType;
import com.ledger_core.ledger_core.v2.shared.exceptions.DomainException;
import com.ledger_core.ledger_core.v2.templates.domain.JournalEntryTemplate;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateAllocationType;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateLineDef;
import com.ledger_core.ledger_core.v2.templates.infrastructure.JournalEntryTemplateDocument;
import com.ledger_core.ledger_core.v2.templates.infrastructure.JournalEntryTemplateRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class JournalEntryTemplateInstantiationService {

    private final JournalEntryTemplateRepository templateRepo;

    public JournalEntryTemplateInstantiationService(JournalEntryTemplateRepository templateRepo) {
        this.templateRepo = templateRepo;
    }

    /**
     * Resolves template lines against a transaction base amount and builds an immutable PostJournalEntryCommand.
     */
    public PostJournalEntryCommand instantiate(
            String tenantId,
            String templateCode,
            BigDecimal baseAmount,
            String reference,
            String descriptionOverride,
            String periodId,
            String idempotencyKey,
            Instant postingDate,
            String actor
    ) {
        JournalEntryTemplate template = templateRepo.findByTenantIdAndCode(tenantId, templateCode.trim().toUpperCase())
                .map(JournalEntryTemplateDocument::toDomain)
                .orElseThrow(() -> new DomainException("Template not found with code: " + templateCode));

        if (!template.isActive()) {
            throw new DomainException("Cannot instantiate inactive template: " + templateCode);
        }

        BigDecimal hundred = new BigDecimal("100.00");
        List<PostJournalLineCommand> lineCommands = new ArrayList<>();

        BigDecimal totalDebits = BigDecimal.ZERO;
        BigDecimal totalCredits = BigDecimal.ZERO;
        TemplateLineDef debitBalancingLine = null;
        TemplateLineDef creditBalancingLine = null;

        for (TemplateLineDef def : template.getLines()) {
            if (def.allocationType() == TemplateAllocationType.BALANCING) {
                if (def.side() == NormalSide.DEBIT) {
                    debitBalancingLine = def;
                } else {
                    creditBalancingLine = def;
                }
                continue;
            }

            BigDecimal amount;
            if (def.allocationType() == TemplateAllocationType.FIXED) {
                amount = def.fixedAmount();
            } else { // PERCENT
                if (baseAmount == null || baseAmount.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new DomainException("Base amount must be positive to resolve PERCENT allocations");
                }
                amount = baseAmount.multiply(def.percentValue())
                        .divide(hundred, 4, RoundingMode.HALF_UP);
            }

            BigDecimal debit = def.side() == NormalSide.DEBIT ? amount : BigDecimal.ZERO;
            BigDecimal credit = def.side() == NormalSide.CREDIT ? amount : BigDecimal.ZERO;

            totalDebits = totalDebits.add(debit);
            totalCredits = totalCredits.add(credit);

            lineCommands.add(new PostJournalLineCommand(
                    null,
                    def.accountCode(),
                    debit,
                    credit,
                    def.defaultMemo(),
                    def.cashFlowCategory(),
                    def.metadata()
            ));
        }

        // Resolve balancing leg if present
        if (debitBalancingLine != null) {
            BigDecimal balancingAmount = totalCredits.subtract(totalDebits);
            if (balancingAmount.compareTo(BigDecimal.ZERO) <= 0) {
                throw new DomainException("Computed balancing DEBIT amount must be positive. Current: " + balancingAmount);
            }
            lineCommands.add(new PostJournalLineCommand(
                    null,
                    debitBalancingLine.accountCode(),
                    balancingAmount,
                    BigDecimal.ZERO,
                    debitBalancingLine.defaultMemo(),
                    debitBalancingLine.cashFlowCategory(),
                    debitBalancingLine.metadata()
            ));
        } else if (creditBalancingLine != null) {
            BigDecimal balancingAmount = totalDebits.subtract(totalCredits);
            if (balancingAmount.compareTo(BigDecimal.ZERO) <= 0) {
                throw new DomainException("Computed balancing CREDIT amount must be positive. Current: " + balancingAmount);
            }
            lineCommands.add(new PostJournalLineCommand(
                    null,
                    creditBalancingLine.accountCode(),
                    BigDecimal.ZERO,
                    balancingAmount,
                    creditBalancingLine.defaultMemo(),
                    creditBalancingLine.cashFlowCategory(),
                    creditBalancingLine.metadata()
            ));
        }

        String finalDesc = (descriptionOverride != null && !descriptionOverride.isBlank())
                ? descriptionOverride.trim()
                : template.getDefaultDescription();

        String finalRef = (reference != null && !reference.isBlank())
                ? reference.trim()
                : (template.getReferencePrefix() != null ? template.getReferencePrefix() + System.currentTimeMillis() : null);

        return new PostJournalEntryCommand(
                tenantId,
                finalRef,
                "TEMPLATE:" + template.getCode(),
                EntryType.STANDARD,
                postingDate != null ? postingDate : Instant.now(),
                postingDate != null ? postingDate : Instant.now(),
                finalDesc,
                periodId,
                idempotencyKey,
                template.getCurrency(),
                lineCommands,
                Map.of("templateId", template.getId(), "templateCode", template.getCode()),
                actor
        );
    }
}