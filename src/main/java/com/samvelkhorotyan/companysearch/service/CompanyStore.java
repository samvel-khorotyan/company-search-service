package com.samvelkhorotyan.companysearch.service;

import com.samvelkhorotyan.companysearch.config.ScraperProperties;
import com.samvelkhorotyan.companysearch.dto.CompanyMapper;
import com.samvelkhorotyan.companysearch.dto.CompanyResponse;
import com.samvelkhorotyan.companysearch.model.Company;
import com.samvelkhorotyan.companysearch.model.SearchQuery;
import com.samvelkhorotyan.companysearch.repository.CompanyRepository;
import com.samvelkhorotyan.companysearch.repository.SearchQueryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * All transactional database access lives here, deliberately separate from the
 * orchestration in {@link CompanySearchService}. Keeping these in their own bean
 * means each method runs in a short transaction (and avoids Spring's
 * self-invocation pitfall, where @Transactional on a method called from the same
 * class is silently ignored). Entity-to-DTO mapping happens inside these
 * transactions so the lazy collections can be loaded safely.
 */
@Service
public class CompanyStore {

    private final CompanyRepository companyRepository;
    private final SearchQueryRepository searchQueryRepository;
    private final Duration cacheTtl;

    public CompanyStore(CompanyRepository companyRepository,
                        SearchQueryRepository searchQueryRepository,
                        ScraperProperties properties) {
        this.companyRepository = companyRepository;
        this.searchQueryRepository = searchQueryRepository;
        this.cacheTtl = properties.getCacheTtl();
    }

    /** Returns mapped results only if the stored query exists and is still fresh. */
    @Transactional(readOnly = true)
    public Optional<List<CompanyResponse>> findFreshSearchResults(String normalizedQuery) {
        return searchQueryRepository.findById(normalizedQuery)
                .filter(query -> isFresh(query.getFetchedAt()))
                .map(query -> CompanyMapper.toResponses(query.getCompanies()));
    }

    @Transactional(readOnly = true)
    public boolean isCompanyFresh(String companyNumber) {
        return companyRepository.findById(companyNumber)
                .map(company -> isFresh(company.getFetchedAt()))
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public boolean companyExists(String companyNumber) {
        return companyRepository.existsById(companyNumber);
    }

    /**
     * Inserts a freshly scraped company or updates the existing one in place.
     * In-place update lets orphanRemoval delete the previous officers/PSCs and
     * avoids touching the search_query_company join table.
     */
    @Transactional
    public void saveScrapedCompany(Company scraped) {
        Instant now = Instant.now();
        Company existing = companyRepository.findById(scraped.getCompanyNumber()).orElse(null);
        if (existing == null) {
            scraped.setFetchedAt(now);
            companyRepository.save(scraped);
            return;
        }
        existing.setName(scraped.getName());
        existing.setPreviousNames(new ArrayList<>(scraped.getPreviousNames()));
        existing.setStatus(scraped.getStatus());
        existing.setType(scraped.getType());
        existing.setRegisteredOfficeAddress(scraped.getRegisteredOfficeAddress());
        existing.setIncorporatedOn(scraped.getIncorporatedOn());
        existing.setDissolvedOn(scraped.getDissolvedOn());
        existing.setSicCodes(new ArrayList<>(scraped.getSicCodes()));
        existing.replaceOfficers(new ArrayList<>(scraped.getOfficers()));
        existing.replacePersonsWithSignificantControl(
                new ArrayList<>(scraped.getPersonsWithSignificantControl()));
        existing.setFetchedAt(now);
    }

    /** Records (or refreshes) which companies a query returned, preserving order. */
    @Transactional
    public void saveSearch(String normalizedQuery, List<String> companyNumbers) {
        Map<String, Company> byNumber = companyRepository.findAllById(companyNumbers).stream()
                .collect(Collectors.toMap(Company::getCompanyNumber, Function.identity()));
        List<Company> ordered = companyNumbers.stream()
                .map(byNumber::get)
                .filter(Objects::nonNull)
                .toList();

        SearchQuery query = searchQueryRepository.findById(normalizedQuery)
                .orElseGet(() -> new SearchQuery(normalizedQuery));
        query.setCompanies(new ArrayList<>(ordered));
        query.setFetchedAt(Instant.now());
        searchQueryRepository.save(query);
    }

    @Transactional(readOnly = true)
    public List<CompanyResponse> readSearchResults(String normalizedQuery) {
        return searchQueryRepository.findById(normalizedQuery)
                .map(query -> CompanyMapper.toResponses(query.getCompanies()))
                .orElseGet(List::of);
    }

    private boolean isFresh(Instant fetchedAt) {
        return fetchedAt != null && Duration.between(fetchedAt, Instant.now()).compareTo(cacheTtl) < 0;
    }
}
