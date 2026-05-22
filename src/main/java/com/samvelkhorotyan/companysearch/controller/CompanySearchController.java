package com.samvelkhorotyan.companysearch.controller;

import com.samvelkhorotyan.companysearch.dto.CompanyResponse;
import com.samvelkhorotyan.companysearch.service.CompanySearchService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/companies")
@Validated
public class CompanySearchController {

    private final CompanySearchService searchService;

    public CompanySearchController(CompanySearchService searchService) {
        this.searchService = searchService;
    }

    /**
     * Searches UK companies by name.
     *
     * @param q            the search query (required)
     * @param forceRefresh when true, bypass the cache and re-scrape
     */
    @GetMapping("/search")
    public List<CompanyResponse> search(
            @RequestParam @NotBlank String q,
            @RequestParam(defaultValue = "false") boolean forceRefresh) {
        return searchService.search(q, forceRefresh);
    }
}
