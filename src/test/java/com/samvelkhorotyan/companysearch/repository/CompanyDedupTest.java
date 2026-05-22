package com.samvelkhorotyan.companysearch.repository;

import com.samvelkhorotyan.companysearch.model.Company;
import com.samvelkhorotyan.companysearch.model.SearchQuery;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies de-duplication: because the company number is the primary key, a
 * company returned by more than one query is stored exactly once and shared.
 * Runs against an in-memory H2 database.
 */
@DataJpaTest
class CompanyDedupTest {

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private SearchQueryRepository searchQueryRepository;

    @Test
    void sameCompanySharedAcrossTwoQueriesIsStoredOnce() {
        Company company = newCompany("12345678", "ACME LTD");
        companyRepository.save(company);

        searchQueryRepository.save(newQuery("acme", company));
        searchQueryRepository.save(newQuery("acme ltd", company));

        assertThat(companyRepository.count()).isEqualTo(1);
        assertThat(searchQueryRepository.findById("acme").orElseThrow().getCompanies())
                .extracting(Company::getCompanyNumber)
                .containsExactly("12345678");
        assertThat(searchQueryRepository.findById("acme ltd").orElseThrow().getCompanies())
                .extracting(Company::getCompanyNumber)
                .containsExactly("12345678");
    }

    @Test
    void resavingTheSameCompanyNumberUpdatesRatherThanDuplicates() {
        companyRepository.save(newCompany("99999999", "OLD NAME"));

        Company reloaded = companyRepository.findById("99999999").orElseThrow();
        reloaded.setName("NEW NAME");
        companyRepository.save(reloaded);

        assertThat(companyRepository.count()).isEqualTo(1);
        assertThat(companyRepository.findById("99999999").orElseThrow().getName())
                .isEqualTo("NEW NAME");
    }

    private Company newCompany(String number, String name) {
        Company company = new Company(number);
        company.setName(name);
        company.setStatus("Active");
        company.setFetchedAt(Instant.now());
        return company;
    }

    private SearchQuery newQuery(String normalized, Company company) {
        SearchQuery query = new SearchQuery(normalized);
        query.setFetchedAt(Instant.now());
        query.setCompanies(List.of(company));
        return query;
    }
}
