package dev.riverbank.deposits.mapper;

import dev.riverbank.deposits.entity.DepositContract;
import dev.riverbank.deposits.dto.DepositContractResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface DepositContractMapper {
    DepositContractResponse toResponse(DepositContract contract);
}
