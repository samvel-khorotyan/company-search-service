package com.samvelkhorotyan.companysearch.controller;

import com.samvelkhorotyan.companysearch.dto.CompanyResponse;
import com.samvelkhorotyan.companysearch.dto.OfficerResponse;
import com.samvelkhorotyan.companysearch.service.CompanySearchService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies the HTTP contract of the search endpoint (path, params, JSON shape,
 * validation) using MockMvc, so no real server or network is needed.
 */
@WebMvcTest(CompanySearchController.class)
class CompanySearchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CompanySearchService searchService;

    @Test
    void returnsCompaniesAsJson() throws Exception {
        CompanyResponse company = new CompanyResponse(
                "09446231", "MONZO BANK LIMITED", List.of(), "Active", "Private limited Company",
                "Broadwalk House, 5 Appold Street, London, England, EC2A 2AG",
                LocalDate.of(2015, 2, 18), null,
                List.of("64191 - Banks"),
                List.of(new OfficerResponse("BLOMFIELD, Thomas", "Director", "Active", LocalDate.of(2015, 2, 18))),
                List.of(),
                Instant.parse("2026-05-22T10:00:00Z"));
        when(searchService.search(eq("monzo"), eq(false))).thenReturn(List.of(company));

        mockMvc.perform(get("/api/companies/search").param("q", "monzo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].companyNumber").value("09446231"))
                .andExpect(jsonPath("$[0].name").value("MONZO BANK LIMITED"))
                .andExpect(jsonPath("$[0].status").value("Active"))
                .andExpect(jsonPath("$[0].officers[0].role").value("Director"));
    }

    @Test
    void missingQueryParameterReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/companies/search"))
                .andExpect(status().isBadRequest());
    }
}
