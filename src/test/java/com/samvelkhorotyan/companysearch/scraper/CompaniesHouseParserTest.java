package com.samvelkhorotyan.companysearch.scraper;

import com.samvelkhorotyan.companysearch.model.Company;
import com.samvelkhorotyan.companysearch.model.Officer;
import com.samvelkhorotyan.companysearch.model.PersonWithSignificantControl;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Parsing tests run against real Companies House pages saved under
 * src/test/resources/sample, so they exercise the actual markup without making
 * any network requests.
 */
class CompaniesHouseParserTest {

    private static final String BASE_URI = "https://find-and-update.company-information.service.gov.uk/";

    @Test
    void parsesCompanyNumbersFromSearchPage() {
        List<String> numbers = CompaniesHouseParser.parseCompanyNumbers(load("search.html"));

        assertThat(numbers).isNotEmpty();
        assertThat(numbers).startsWith("15296432", "14728667", "12808379");
        assertThat(numbers).doesNotHaveDuplicates();
    }

    @Test
    void parsesCompanyOverview() {
        Company company = CompaniesHouseParser.parseCompany(load("company.html"), "09446231");

        assertThat(company.getCompanyNumber()).isEqualTo("09446231");
        assertThat(company.getName()).isEqualTo("MONZO BANK LIMITED");
        assertThat(company.getStatus()).isEqualTo("Active");
        assertThat(company.getType()).isEqualTo("Private limited Company");
        assertThat(company.getIncorporatedOn()).isEqualTo(LocalDate.of(2015, 2, 18));
        assertThat(company.getRegisteredOfficeAddress()).contains("Appold Street");
        assertThat(company.getSicCodes()).anyMatch(code -> code.contains("Banks"));
        assertThat(company.getDissolvedOn()).isNull();
        assertThat(company.getPreviousNames()).contains("FOCUS FS LIMITED");
    }

    @Test
    void parsesDissolvedCompanyWithPreviousNames() {
        Company company = CompaniesHouseParser.parseCompany(load("dissolved.html"), "15296432");

        assertThat(company.getStatus()).isEqualTo("Dissolved");
        assertThat(company.getIncorporatedOn()).isEqualTo(LocalDate.of(2023, 11, 20));
        assertThat(company.getDissolvedOn()).isEqualTo(LocalDate.of(2024, 10, 8));
        assertThat(company.getPreviousNames()).contains("MONZO LTD");
    }

    @Test
    void parsesOfficers() {
        List<Officer> officers = CompaniesHouseParser.parseOfficers(load("officers.html"));

        assertThat(officers).isNotEmpty();
        assertThat(officers).allSatisfy(officer -> {
            assertThat(officer.getName()).isNotBlank();
            assertThat(officer.getRole()).isNotBlank();
        });
    }

    @Test
    void parsesPersonsWithSignificantControl() {
        List<PersonWithSignificantControl> pscs =
                CompaniesHouseParser.parsePersonsWithSignificantControl(load("psc.html"));

        assertThat(pscs).isNotEmpty();
        PersonWithSignificantControl first = pscs.get(0);
        assertThat(first.getName()).isEqualTo("Monzo Bank Holding Group Limited");
        assertThat(first.getNaturesOfControl()).isNotEmpty();
    }

    private Document load(String fileName) {
        try (InputStream in = getClass().getResourceAsStream("/sample/" + fileName)) {
            if (in == null) {
                throw new IllegalStateException("Missing test resource: sample/" + fileName);
            }
            return Jsoup.parse(in, "UTF-8", BASE_URI);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
