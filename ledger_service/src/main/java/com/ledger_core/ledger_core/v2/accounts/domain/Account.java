package com.ledger_core.ledger_core.v2.accounts.domain;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Collections;
import java.util.Currency;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * The chart-of-accounts entry stored in the ledger. It owns account identity,
 * posting configuration, normal-side behavior, and audit state.
 * 
 * This is the main database for accounts.
 *
 * @author amanfoundongithub
 * @version 2.1.0
 */
@Document(collection = "accounts_v2")
@CompoundIndexes({

        // Guarantees unique code per tenant.
        @CompoundIndex(name = "idx_tenant_code", def = "{'tenantId': 1, 'code': 1}", unique = true),

        // Supports chart-of-accounts hierarchy traversal and child checks.
        @CompoundIndex(name = "idx_tenant_parent_code", def = "{'tenantId': 1, 'parentId': 1, 'code': 1}"),

        // Supports active direct-posting account validation.
        @CompoundIndex(name = "idx_tenant_posting", def = "{'tenantId': 1, 'active': 1, 'allowDirectPosting': 1, 'code': 1}"),

        // Supports reporting and trial balance account lookups.
        @CompoundIndex(name = "idx_tenant_type_active_code", def = "{'tenantId': 1, 'type': 1, 'active': 1, 'code': 1}")

})
public class Account {

    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z0-9._\\-]{1,32}$");

    @Id
    private String id;

    @Version
    private Long version;

    private String tenantId;
    private String code;
    private String name;
    private AccountType type;
    private NormalSide normalSide;
    private CashFlowCategory cashFlowCategory;
    private boolean cashEquivalent;
    private boolean contra;
    private String currency;
    private boolean active;
    private String description;
    private String parentId;
    private boolean allowDirectPosting;
    private boolean systemAccount;
    private Map<String, String> metadata;

    @CreatedDate
    private Instant createdAt;

    @CreatedBy
    private String createdBy;

    @LastModifiedDate
    private Instant updatedAt;

    @LastModifiedBy
    private String updatedBy;

    private String lastChangeReason;

    protected Account() {
    }

    /**
     * Creates an account with persisted identity and audit values.
     *
     * @param id                 The persisted account identifier.
     * @param tenantId           The tenant that owns the account.
     * @param code               The unique account code.
     * @param name               The display name of the account.
     * @param type               The account category.
     * @param normalSide         The explicit normal side, or null to use the type
     *                           default.
     * @param cashFlowCategory   The cash flow classification.
     * @param cashEquivalent     Whether the account represents cash or a cash
     *                           equivalent.
     * @param contra             Whether this is a contra account.
     * @param currency           The ISO-4217 currency code.
     * @param active             Whether the account is active.
     * @param description        An optional account description.
     * @param parentId           The optional parent account identifier.
     * @param allowDirectPosting Whether journal lines may be posted directly.
     * @param systemAccount      Whether this is a protected system account.
     * @param metadata           Additional tenant-specific account data.
     * @param createdAt          The creation timestamp.
     * @param createdBy          The creator identifier.
     * @param updatedAt          The last-update timestamp.
     * @param updatedBy          The last updater identifier.
     * @param lastChangeReason   The reason for the latest change.
     */
    public Account(
            String id,
            String tenantId,
            String code,
            String name,
            AccountType type,
            NormalSide normalSide,
            CashFlowCategory cashFlowCategory,
            boolean cashEquivalent,
            boolean contra,
            String currency,
            boolean active,
            String description,
            String parentId,
            boolean allowDirectPosting,
            boolean systemAccount,
            Map<String, String> metadata,
            Instant createdAt,
            String createdBy,
            Instant updatedAt,
            String updatedBy,
            String lastChangeReason) {
        this.id = id;
        this.tenantId = requireNonBlank(tenantId, "tenantId");
        this.code = validateCode(code);
        this.name = requireNonBlank(name, "name");
        this.type = Objects.requireNonNull(type, "type is required");
        this.contra = contra;
        this.cashEquivalent = validateCashEquivalent(cashEquivalent, type, contra);
        this.normalSide = resolveNormalSide(normalSide, type, contra);
        this.cashFlowCategory = cashFlowCategory != null ? cashFlowCategory : CashFlowCategory.NONE;
        this.currency = validateCurrency(currency);
        this.active = active;
        this.description = description != null ? description.trim() : null;
        this.parentId = parentId != null ? parentId.trim() : null;
        this.allowDirectPosting = allowDirectPosting;
        this.systemAccount = systemAccount;
        this.metadata = metadata != null ? new HashMap<>(metadata) : new HashMap<>();
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
        this.createdBy = requireNonBlank(createdBy, "createdBy");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt is required");
        this.updatedBy = requireNonBlank(updatedBy, "updatedBy");
        this.lastChangeReason = requireNonBlank(lastChangeReason, "lastChangeReason");
    }

    /**
     * Creates a new active account and initializes its audit timestamps.
     *
     * @param tenantId           The tenant that owns the account.
     * @param code               The unique account code.
     * @param name               The display name of the account.
     * @param type               The account category.
     * @param normalSide         The explicit normal side, or null to use the type
     *                           default.
     * @param cashFlowCategory   The cash flow classification.
     * @param cashEquivalent     Whether the account represents cash or a cash
     *                           equivalent.
     * @param contra             Whether this is a contra account.
     * @param currency           The ISO-4217 currency code.
     * @param description        An optional account description.
     * @param parentId           The optional parent account identifier.
     * @param allowDirectPosting Whether journal lines may be posted directly.
     * @param systemAccount      Whether this is a protected system account.
     * @param metadata           Additional tenant-specific account data.
     * @param actor              The identifier creating the account.
     * @param auditReason        The reason for creating the account.
     * @param now                The creation timestamp.
     * @return The newly created account.
     */
    public static Account create(
            String tenantId,
            String code,
            String name,
            AccountType type,
            NormalSide normalSide,
            CashFlowCategory cashFlowCategory,
            boolean cashEquivalent,
            boolean contra,
            String currency,
            String description,
            String parentId,
            boolean allowDirectPosting,
            boolean systemAccount,
            Map<String, String> metadata,
            String actor,
            String auditReason,
            Instant now) {
        Instant timestamp = Objects.requireNonNull(now, "timestamp cannot be null");
        return new Account(
                null,
                tenantId,
                code,
                name,
                type,
                normalSide,
                cashFlowCategory,
                cashEquivalent,
                contra,
                currency,
                true,
                description,
                parentId,
                allowDirectPosting,
                systemAccount,
                metadata,
                timestamp,
                actor,
                timestamp,
                actor,
                auditReason);
    }

    /**
     * Updates mutable account details and records the audit information.
     *
     * @param name               The display name of the account.
     * @param description        An optional account description.
     * @param cashFlowCategory   The cash flow classification.
     * @param cashEquivalent     Whether the account represents cash or a cash
     *                           equivalent.
     * @param allowDirectPosting Whether journal lines may be posted directly.
     * @param metadata           Additional tenant-specific account data.
     * @param actor              The identifier making the change.
     * @param reason             The reason for the change.
     * @param now                The update timestamp.
     */
    public void updateDetails(
            String name,
            String description,
            CashFlowCategory cashFlowCategory,
            boolean cashEquivalent,
            boolean allowDirectPosting,
            Map<String, String> metadata,
            String actor,
            String reason,
            Instant now) {
        if (this.systemAccount && !this.name.equalsIgnoreCase(name.trim())) {
            throw new IllegalStateException("System account name cannot be altered");
        }
        this.name = requireNonBlank(name, "name");
        this.description = description != null ? description.trim() : null;
        this.cashEquivalent = validateCashEquivalent(cashEquivalent, this.type, this.contra);
        this.cashFlowCategory = cashFlowCategory != null ? cashFlowCategory : CashFlowCategory.NONE;
        this.allowDirectPosting = allowDirectPosting;

        if (metadata != null) {
            this.metadata = new HashMap<>(metadata);
        }

        this.updatedBy = requireNonBlank(actor, "actor");
        this.lastChangeReason = requireNonBlank(reason, "reason");
        this.updatedAt = Objects.requireNonNull(now, "now cannot be null");
    }

    /**
     * Deactivates a non-system account and records the audit information.
     *
     * @param actor  The identifier making the change.
     * @param reason The reason for deactivation.
     * @param now    The deactivation timestamp.
     */
    public void deactivate(String actor, String reason, Instant now) {
        if (this.systemAccount) {
            throw new IllegalStateException("System accounts are mandatory and cannot be deactivated");
        }
        if (!this.active) {
            return;
        }
        this.active = false;
        this.updatedBy = requireNonBlank(actor, "actor");
        this.lastChangeReason = requireNonBlank(reason, "reason");
        this.updatedAt = Objects.requireNonNull(now, "now cannot be null");
    }

    /**
     * Activates the account and records the audit information.
     *
     * @param actor  The identifier making the change.
     * @param reason The reason for activation.
     * @param now    The activation timestamp.
     */
    public void activate(String actor, String reason, Instant now) {
        if (this.active) {
            return;
        }
        this.active = true;
        this.updatedBy = requireNonBlank(actor, "actor");
        this.lastChangeReason = requireNonBlank(reason, "reason");
        this.updatedAt = Objects.requireNonNull(now, "now cannot be null");
        this.updatedAt = Objects.requireNonNull(now, "now cannot be null");
    }

    /**
     * Validates whether a journal entry line can be posted to this account.
     */
    public void validatePostable() {
        if (!this.active) {
            throw new IllegalStateException("Cannot post entry to inactive account: " + this.code);
        }
        if (!this.allowDirectPosting) {
            throw new IllegalStateException("Direct posting is disabled for summary/parent account: " + this.code);
        }
    }

    private static NormalSide resolveNormalSide(NormalSide explicitSide, AccountType type, boolean contra) {
        if (explicitSide != null) {
            return explicitSide;
        }
        NormalSide defaultSide = type.getDefaultNormalSide();
        return contra ? defaultSide.opposite() : defaultSide;
    }

    private static boolean validateCashEquivalent(boolean cashEquivalent, AccountType type, boolean contra) {
        if (cashEquivalent) {
            if (type != AccountType.ASSET) {
                throw new IllegalStateException("Only ASSET accounts can be designated as cash/cash-equivalent");
            }
            if (contra) {
                throw new IllegalStateException("Contra asset accounts cannot be designated as cash/cash-equivalent");
            }
        }
        return cashEquivalent;
    }

    private static String validateCode(String rawCode) {
        String clean = requireNonBlank(rawCode, "code").toUpperCase();
        if (!CODE_PATTERN.matcher(clean).matches()) {
            throw new IllegalArgumentException(
                    "Invalid account code: " + rawCode + ". Must be 1-32 alphanumeric characters, '.', '_', or '-'");
        }
        return clean;
    }

    private static String validateCurrency(String rawCurrency) {
        String clean = (rawCurrency == null || rawCurrency.isBlank()) ? "INR" : rawCurrency.trim().toUpperCase();
        try {
            Currency.getInstance(clean);
            return clean;
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid ISO-4217 currency code: " + rawCurrency);
        }
    }

    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }

    public String getId() {
        return id;
    }

    public Long getVersion() {
        return version;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public AccountType getType() {
        return type;
    }

    public NormalSide getNormalSide() {
        return normalSide;
    }

    public CashFlowCategory getCashFlowCategory() {
        return cashFlowCategory;
    }

    public boolean isCashEquivalent() {
        return cashEquivalent;
    }

    public boolean isContra() {
        return contra;
    }

    public String getCurrency() {
        return currency;
    }

    public boolean isActive() {
        return active;
    }

    public String getDescription() {
        return description;
    }

    public String getParentId() {
        return parentId;
    }

    public boolean isAllowDirectPosting() {
        return allowDirectPosting;
    }

    public boolean isSystemAccount() {
        return systemAccount;
    }

    public Map<String, String> getMetadata() {
        return Collections.unmodifiableMap(metadata);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public String getLastChangeReason() {
        return lastChangeReason;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof Account that))
            return false;
        if (this.id != null && that.id != null) {
            return Objects.equals(this.id, that.id);
        }
        return Objects.equals(this.tenantId, that.tenantId) && Objects.equals(this.code, that.code);
    }

    @Override
    public int hashCode() {
        return id != null ? Objects.hash(id) : Objects.hash(tenantId, code);
    }
}