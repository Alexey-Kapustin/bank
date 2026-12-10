package dev.riverbank.accounts.repository;

import dev.riverbank.accounts.entity.Entry;
import dev.riverbank.accounts.entity.EntryId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EntryRepository extends JpaRepository<Entry, EntryId> {
    List<Entry> findTop100ByAccountIdOrderByCreatedAtDesc(UUID accountId);
}
