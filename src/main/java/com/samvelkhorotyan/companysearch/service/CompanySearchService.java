package com.samvelkhorotyan.companysearch.service;

import com.samvelkhorotyan.companysearch.dto.CompanyResponse;
import com.samvelkhorotyan.companysearch.model.Company;
import com.samvelkhorotyan.companysearch.scraper.CompaniesHouseScraper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Orchestrates a search: check the cache, otherwise scrape Companies House and
 * store the results. This class does the slow network work and is deliberately
 * NOT transactional; every database touch is delegated to {@link CompanyStore},
 * so no transaction is held open while we wait on HTTP requests.
 */
@Service
public class CompanySearchService {

    private static final Logger log = LoggerFactory.getLogger(CompanySearchService.class);

    private final CompaniesHouseScraper scraper;
    private final CompanyStore store;

    public CompanySearchService(CompaniesHouseScraper scraper, CompanyStore store) {
        this.scraper = scraper;
        this.store = store;
    }

    public List<CompanyResponse> search(String rawQuery, boolean forceRefresh) {
        String normalized = normalize(rawQuery);

        if (!forceRefresh) {
            Optional<List<CompanyResponse>> cached = store.findFreshSearchResults(normalized);
            if (cached.isPresent()) {
                log.info("Cache hit for query '{}' ({} companies)", normalized, cached.get().size());
                return cached.get();
            }
        }

        log.info("Cache miss for query '{}' (forceRefresh={}), scraping Companies House",
                normalized, forceRefresh);
        List<String> numbers = scraper.searchCompanyNumbers(rawQuery.trim());
        List<String> resolved = new ArrayList<>();

        for (String number : numbers) {
            if (!forceRefresh && store.isCompanyFresh(number)) {
                resolved.add(number);
                continue;
            }
            Optional<Company> scraped = scraper.fetchCompany(number);
            if (scraped.isPresent()) {
                store.saveScrapedCompany(scraped.get());
                resolved.add(number);
            } else if (store.companyExists(number)) {
                // Re-scrape failed but we have an older copy; serve that rather than dropping it.
                resolved.add(number);
            }
        }

        store.saveSearch(normalized, resolved);
        log.info("Stored {} companies for query '{}'", resolved.size(), normalized);
        return store.readSearchResults(normalized);
    }

    /** Collapses case and whitespace so equivalent queries share one cache entry. */
    private String normalize(String rawQuery) {
        return rawQuery.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
