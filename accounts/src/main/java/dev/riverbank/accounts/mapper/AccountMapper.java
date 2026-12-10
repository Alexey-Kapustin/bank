package dev.riverbank.accounts.mapper;

import dev.riverbank.accounts.dto.AccountResponse;
import dev.riverbank.accounts.entity.BankAccount;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AccountMapper {
    AccountResponse toResponse(BankAccount account);
}
