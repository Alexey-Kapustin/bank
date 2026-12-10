package dev.riverbank.accounts.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class EntryId implements Serializable {
    private UUID operation;
    private UUID accountId;

    public EntryId(UUID operation, UUID accountId) {
        this.operation = operation;
        this.accountId = accountId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof EntryId entryId)) return false;
        return Objects.equals(operation, entryId.operation) && Objects.equals(accountId, entryId.accountId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(operation, accountId);
    }
}
