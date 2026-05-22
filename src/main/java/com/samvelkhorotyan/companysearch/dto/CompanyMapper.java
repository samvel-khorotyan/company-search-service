package com.samvelkhorotyan.companysearch.dto;

import com.samvelkhorotyan.companysearch.model.Company;
import com.samvelkhorotyan.companysearch.model.Officer;
import com.samvelkhorotyan.companysearch.model.PersonWithSignificantControl;

import java.util.List;

/**
 * Maps JPA entities to response records. Must be called inside a transaction so
 * the lazy collections (officers, PSCs, SIC codes) can be initialized.
 */
public final class CompanyMapper {

    private CompanyMapper() {
    }

    public static List<CompanyResponse> toResponses(List<Company> companies) {
        return companies.stream().map(CompanyMapper::toResponse).toList();
    }

    public static CompanyResponse toResponse(Company company) {
        return new CompanyResponse(
                company.getCompanyNumber(),
                company.getName(),
                List.copyOf(company.getPreviousNames()),
                company.getStatus(),
                company.getType(),
                company.getRegisteredOfficeAddress(),
                company.getIncorporatedOn(),
                company.getDissolvedOn(),
                List.copyOf(company.getSicCodes()),
                company.getOfficers().stream().map(CompanyMapper::toOfficerResponse).toList(),
                company.getPersonsWithSignificantControl().stream()
                        .map(CompanyMapper::toPscResponse).toList(),
                company.getFetchedAt());
    }

    private static OfficerResponse toOfficerResponse(Officer officer) {
        return new OfficerResponse(
                officer.getName(),
                officer.getRole(),
                officer.getStatus(),
                officer.getAppointedOn());
    }

    private static PscResponse toPscResponse(PersonWithSignificantControl psc) {
        return new PscResponse(psc.getName(), List.copyOf(psc.getNaturesOfControl()));
    }
}
