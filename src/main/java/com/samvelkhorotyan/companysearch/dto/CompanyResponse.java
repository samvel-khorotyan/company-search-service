package com.samvelkhorotyan.companysearch.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record CompanyResponse(
        String companyNumber,
        String name,
        List<String> previousNames,
        String status,
        String type,
        String registeredOfficeAddress,
        LocalDate incorporatedOn,
        LocalDate dissolvedOn,
        List<String> sicCodes,
        List<OfficerResponse> officers,
        List<PscResponse> personsWithSignificantControl,
        Instant fetchedAt) {
}
