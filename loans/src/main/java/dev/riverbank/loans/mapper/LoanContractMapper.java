package dev.riverbank.loans.mapper;

import dev.riverbank.loans.entity.LoanContract;
import dev.riverbank.loans.dto.LoanContractResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface LoanContractMapper {
    @Mapping(source = "accountId", target = "account")
    LoanContractResponse toResponse(LoanContract contract);
}
