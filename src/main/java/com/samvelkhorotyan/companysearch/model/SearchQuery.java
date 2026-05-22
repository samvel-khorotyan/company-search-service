package com.samvelkhorotyan.companysearch.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Remembers which companies a given search query returned. The normalized query
 * text is the primary key, so re-running the same search hits this record
 * instead of Companies House. The many-to-many to Company (no cascade) means
 * companies are shared across queries rather than duplicated.
 */
@Entity
@Table(name = "search_query")
@Getter
@Setter
public class SearchQuery {

    @Id
    @Setter(AccessLevel.NONE)
    private String normalizedQuery;

    private Instant fetchedAt;

    @ManyToMany
    @JoinTable(
            name = "search_query_company",
            joinColumns = @JoinColumn(name = "normalized_query"),
            inverseJoinColumns = @JoinColumn(name = "company_number"))
    private List<Company> companies = new ArrayList<>();

    protected SearchQuery() {
    }

    public SearchQuery(String normalizedQuery) {
        this.normalizedQuery = normalizedQuery;
    }
}
