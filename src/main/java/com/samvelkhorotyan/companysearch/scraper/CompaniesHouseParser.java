package com.samvelkhorotyan.companysearch.scraper;

import com.samvelkhorotyan.companysearch.model.Company;
import com.samvelkhorotyan.companysearch.model.Officer;
import com.samvelkhorotyan.companysearch.model.PersonWithSignificantControl;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pure HTML-to-domain parsing for Companies House pages. All methods are static
 * and free of any network or database access, so they can be unit tested against
 * saved sample HTML. The CSS selectors here are the part most likely to break if
 * Companies House changes its markup, which is exactly why they live in one place.
 */
public final class CompaniesHouseParser {

    private static final DateTimeFormatter UK_DATE =
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

    private CompaniesHouseParser() {
    }

    /**
     * Extracts the company numbers from a search results page, in the order they
     * appear. Scoped to {@code ul#results} so the Handlebars template snippets
     * elsewhere on the page are ignored.
     */
    public static List<String> parseCompanyNumbers(Document searchPage) {
        List<String> numbers = new ArrayList<>();
        Elements links = searchPage.select("ul#results li.type-company h3 a[href]");
        for (Element link : links) {
            String href = link.attr("href");
            String number = href.substring(href.lastIndexOf('/') + 1).trim();
            if (!number.isEmpty()) {
                numbers.add(number);
            }
        }
        return numbers;
    }

    /** Builds a Company from its overview page (officers/PSC added separately). */
    public static Company parseCompany(Document overviewPage, String companyNumber) {
        Company company = new Company(companyNumber);
        company.setName(text(overviewPage.selectFirst("h1.heading-xlarge")));
        company.setStatus(text(overviewPage.selectFirst("#company-status")));
        company.setType(text(overviewPage.selectFirst("#company-type")));
        company.setRegisteredOfficeAddress(
                text(overviewPage.selectFirst("dt:contains(Registered office address) + dd")));
        company.setIncorporatedOn(parseDate(text(overviewPage.selectFirst("#company-creation-date"))));
        company.setDissolvedOn(parseDate(text(overviewPage.selectFirst("#cessation-date"))));

        List<String> previousNames = new ArrayList<>();
        for (Element previous : overviewPage.select("#previousNameTable td[id^=previous-name-]")) {
            String previousName = previous.text().trim();
            if (!previousName.isEmpty()) {
                previousNames.add(previousName);
            }
        }
        company.setPreviousNames(previousNames);

        List<String> sicCodes = new ArrayList<>();
        for (Element sic : overviewPage.select("span[id^=sic]")) {
            String code = sic.text().trim();
            if (!code.isEmpty()) {
                sicCodes.add(code);
            }
        }
        company.setSicCodes(sicCodes);
        return company;
    }

    /** Parses the list of officers from a company's officers page. */
    public static List<Officer> parseOfficers(Document officersPage) {
        List<Officer> officers = new ArrayList<>();
        for (Element appointment : officersPage.select("div.appointments-list > div[class^=appointment-]")) {
            String name = text(appointment.selectFirst("span[id^=officer-name-]"));
            if (name == null || name.isEmpty()) {
                continue;
            }
            String role = text(appointment.selectFirst("dd[id^=officer-role-]"));
            String status = text(appointment.selectFirst("span[id^=officer-status-tag-]"));
            LocalDate appointedOn = parseDate(text(appointment.selectFirst("dd[id^=officer-appointed-on-]")));
            officers.add(new Officer(name, role, status, appointedOn));
        }
        return officers;
    }

    /** Parses persons with significant control from a company's PSC page. */
    public static List<PersonWithSignificantControl> parsePersonsWithSignificantControl(Document pscPage) {
        List<PersonWithSignificantControl> pscs = new ArrayList<>();
        for (Element appointment : pscPage.select("div.appointments-list > div[class^=appointment-]")) {
            String name = text(appointment.selectFirst("span[id^=psc-name-]"));
            if (name == null || name.isEmpty()) {
                continue;
            }
            List<String> natures = new ArrayList<>();
            for (Element noc : appointment.select("dd[id^=psc-noc-]")) {
                String nature = noc.text().trim();
                if (!nature.isEmpty()) {
                    natures.add(nature);
                }
            }
            pscs.add(new PersonWithSignificantControl(name, natures));
        }
        return pscs;
    }

    private static String text(Element element) {
        return element == null ? null : element.text().trim();
    }

    private static LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim(), UK_DATE);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }
}
