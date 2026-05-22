package com.samvelkhorotyan.companysearch.scraper;

import com.samvelkhorotyan.companysearch.config.ScraperProperties;
import com.samvelkhorotyan.companysearch.exception.ScrapingException;
import com.samvelkhorotyan.companysearch.model.Company;
import com.samvelkhorotyan.companysearch.model.Officer;
import com.samvelkhorotyan.companysearch.model.PersonWithSignificantControl;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Fetches pages from the Companies House public website and turns them into
 * domain objects via {@link CompaniesHouseParser}. This class owns the
 * "politeness" rules: a User-Agent header, a delay between requests, and the
 * 100-company cap per query.
 */
@Component
public class CompaniesHouseScraper {

    private static final Logger log = LoggerFactory.getLogger(CompaniesHouseScraper.class);
    private static final int TIMEOUT_MS = 15_000;

    private final ScraperProperties properties;

    public CompaniesHouseScraper(ScraperProperties properties) {
        this.properties = properties;
    }

    /**
     * Searches Companies House and returns the matching company numbers, walking
     * pagination until the configured maximum is reached or results run out.
     * A {@link LinkedHashSet} preserves order while dropping any duplicates that
     * appear across pages.
     */
    public List<String> searchCompanyNumbers(String query) {
        int max = properties.getMaxCompanies();
        Set<String> numbers = new LinkedHashSet<>();
        int page = 1;

        while (numbers.size() < max) {
            String url = properties.getBaseUrl()
                    + "/search/companies?q=" + URLEncoder.encode(query, StandardCharsets.UTF_8)
                    + "&page=" + page;

            Document doc;
            try {
                doc = get(url);
            } catch (IOException ex) {
                if (page == 1) {
                    throw new ScrapingException("Failed to fetch search results for query: " + query, ex);
                }
                log.warn("Failed to fetch search page {} for query '{}', stopping pagination", page, query, ex);
                break;
            }

            List<String> pageNumbers = CompaniesHouseParser.parseCompanyNumbers(doc);
            if (pageNumbers.isEmpty()) {
                break;
            }
            numbers.addAll(pageNumbers);
            page++;
        }

        List<String> result = new ArrayList<>(numbers);
        if (result.size() > max) {
            result = result.subList(0, max);
        }
        log.info("Search '{}' matched {} companies (cap {})", query, result.size(), max);
        return result;
    }

    /**
     * Fetches a single company's overview, officers and (optionally) PSCs.
     * Returns empty if the company cannot be fetched, so one bad company does
     * not abort an entire search.
     */
    public Optional<Company> fetchCompany(String companyNumber) {
        try {
            Document overview = get(properties.getBaseUrl() + "/company/" + companyNumber);
            Company company = CompaniesHouseParser.parseCompany(overview, companyNumber);

            List<Officer> officers = fetchOfficers(companyNumber);
            company.replaceOfficers(officers);

            if (properties.isFetchPsc()) {
                company.replacePersonsWithSignificantControl(fetchPscs(companyNumber));
            }
            return Optional.of(company);
        } catch (IOException ex) {
            log.warn("Failed to fetch company {}, skipping", companyNumber, ex);
            return Optional.empty();
        }
    }

    private List<Officer> fetchOfficers(String companyNumber) {
        try {
            Document doc = get(properties.getBaseUrl() + "/company/" + companyNumber + "/officers");
            return CompaniesHouseParser.parseOfficers(doc);
        } catch (IOException ex) {
            log.warn("Failed to fetch officers for company {}", companyNumber, ex);
            return new ArrayList<>();
        }
    }

    private List<PersonWithSignificantControl> fetchPscs(String companyNumber) {
        try {
            Document doc = get(properties.getBaseUrl() + "/company/" + companyNumber
                    + "/persons-with-significant-control");
            return CompaniesHouseParser.parsePersonsWithSignificantControl(doc);
        } catch (IOException ex) {
            log.warn("Failed to fetch PSCs for company {}", companyNumber, ex);
            return new ArrayList<>();
        }
    }

    /** Single choke point for all HTTP requests, so politeness applies everywhere. */
    private Document get(String url) throws IOException {
        sleepBetweenRequests();
        log.debug("GET {}", url);
        return Jsoup.connect(url)
                .userAgent(properties.getUserAgent())
                .timeout(TIMEOUT_MS)
                .get();
    }

    private void sleepBetweenRequests() {
        long millis = properties.getRequestDelay().toMillis();
        if (millis <= 0) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ScrapingException("Interrupted while waiting between requests", ex);
        }
    }
}
