package com.samvelkhorotyan.companysearch.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Configuration for the Companies House scraper, bound from the {@code scraper.*}
 * keys in application.yml. Keeping these values external makes the politeness
 * settings (delay, user-agent) and the cache freshness window easy to tune.
 */
@ConfigurationProperties(prefix = "scraper")
@Getter
@Setter
public class ScraperProperties {

    /** Base URL of the Companies House public website. */
    private String baseUrl = "https://find-and-update.company-information.service.gov.uk";

    /** User-Agent header sent with every request so we identify ourselves. */
    private String userAgent = "CompanySearchService/1.0";

    /** Delay inserted between consecutive requests to stay polite. */
    private Duration requestDelay = Duration.ofMillis(500);

    /** Hard cap on how many companies we fetch for a single query. */
    private int maxCompanies = 100;

    /** How long stored data stays fresh before a repeat search re-scrapes it. */
    private Duration cacheTtl = Duration.ofHours(24);

    /** Whether to also fetch persons with significant control (optional, slower). */
    private boolean fetchPsc = true;
}
