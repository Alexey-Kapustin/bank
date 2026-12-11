package dev.riverbank.deposits.mapper;

import dev.riverbank.deposits.dto.DepositContractResponse;
import dev.riverbank.deposits.entity.DepositContract;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DepositContractMapper {
    @Mapping(source = "accountId", target = "account")
    DepositContractResponse toResponse(DepositContract contract);
}
