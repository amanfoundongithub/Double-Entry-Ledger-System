package com.ledger_core.ledger_core.v2.shared.sequence;

import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneOffset;

/**
 * Generates tenant-scoped journal entry numbers using MongoDB-backed sequences.
 *
 * @author amanfoundongithub
 * @version 2.1.1
 */
@Service
public class SequenceGeneratorService {

    private final MongoOperations mongoOperations;

    /**
     * Creates a sequence generator backed by MongoDB operations.
     *
     * @param mongoOperations The MongoDB operations used to atomically increment sequences.
     */
    public SequenceGeneratorService(MongoOperations mongoOperations) {
        this.mongoOperations = mongoOperations;
    }

    /**
     * Generates the next journal entry number for a tenant and posting year.
     *
     * @param tenantId The owning tenant.
     * @param postingDate The posting date used to determine the sequence year.
     * @return The next entry number, formatted as {@code JE-yyyy-nnnnnn}.
     */
    public String nextJournalEntryNumber(String tenantId, Instant postingDate) {
        int year = postingDate.atZone(ZoneOffset.UTC).getYear();
        String sequenceId = String.format("JE:%s:%d", tenantId, year);

        Query query = new Query(Criteria.where("_id").is(sequenceId));
        Update update = new Update().inc("seq", 1);
        FindAndModifyOptions options = FindAndModifyOptions.options().returnNew(true).upsert(true);

        SequenceDocument counter = mongoOperations.findAndModify(query, update, options, SequenceDocument.class);
        long sequenceNumber = counter != null ? counter.seq() : 1L;

        return String.format("JE-%04d-%06d", year, sequenceNumber);
    }
}