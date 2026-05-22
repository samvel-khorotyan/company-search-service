package com.samvelkhorotyan.companysearch.repository;

import com.samvelkhorotyan.companysearch.model.Company;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, String> {
}
