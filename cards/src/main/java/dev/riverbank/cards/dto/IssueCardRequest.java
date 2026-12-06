package dev.riverbank.cards.dto;

import dev.riverbank.common.validation.CustomerAccount;
import java.util.UUID;

public record IssueCardRequest(@CustomerAccount UUID account) {
}
