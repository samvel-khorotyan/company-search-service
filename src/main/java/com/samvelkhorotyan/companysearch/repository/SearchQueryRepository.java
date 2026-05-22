package com.samvelkhorotyan.companysearch.repository;

import com.samvelkhorotyan.companysearch.model.SearchQuery;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SearchQueryRepository extends JpaRepository<SearchQuery, String> {
}
