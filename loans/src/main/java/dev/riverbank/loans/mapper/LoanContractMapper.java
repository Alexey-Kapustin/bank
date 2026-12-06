package dev.riverbank.loans.mapper;

import dev.riverbank.loans.entity.LoanContract;
import dev.riverbank.loans.dto.LoanContractResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface LoanContractMapper {
    LoanContractResponse toResponse(LoanContract contract);
}
