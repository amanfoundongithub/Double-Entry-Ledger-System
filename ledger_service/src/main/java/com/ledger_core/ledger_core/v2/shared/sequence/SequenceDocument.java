package com.ledger_core.ledger_core.v2.shared.sequence;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * MongoDB document that stores the current value of an application sequence.
 *
 * @param id The sequence name used as the document identifier.
 * @param seq The current sequence value.
 * @author amanfoundongithub
 * @version 2.1.1
 */
@Document(collection = "app_sequences")
public record SequenceDocument(
        @Id String id,
        long seq
) {
}