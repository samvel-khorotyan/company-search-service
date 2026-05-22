package com.samvelkhorotyan.companysearch.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * A UK company scraped from Companies House. The company number is the natural
 * primary key, which means a company fetched via two different search queries is
 * stored only once (this is what gives us de-duplication for free).
 */
@Entity
@Table(name = "company")
@Getter
@Setter
public class Company {

    @Id
    @Column(name = "company_number")
    @Setter(AccessLevel.NONE)
    private String companyNumber;

    private String name;

    @ElementCollection
    @CollectionTable(name = "company_previous_name", joinColumns = @JoinColumn(name = "company_number"))
    @Column(name = "previous_name")
    private List<String> previousNames = new ArrayList<>();

    private String status;

    private String type;

    @Column(length = 1000)
    private String registeredOfficeAddress;

    private LocalDate incorporatedOn;

    /** Date the company was dissolved, if it has been; otherwise null. */
    private LocalDate dissolvedOn;

    @ElementCollection
    @CollectionTable(name = "company_sic_code", joinColumns = @JoinColumn(name = "company_number"))
    @Column(name = "sic_code")
    private List<String> sicCodes = new ArrayList<>();

    // Managed through replaceOfficers(), so no generated setter.
    @OneToMany(mappedBy = "company", cascade = CascadeType.ALL, orphanRemoval = true)
    @Setter(AccessLevel.NONE)
    private List<Officer> officers = new ArrayList<>();

    // Managed through replacePersonsWithSignificantControl(), so no generated setter.
    @OneToMany(mappedBy = "company", cascade = CascadeType.ALL, orphanRemoval = true)
    @Setter(AccessLevel.NONE)
    private List<PersonWithSignificantControl> personsWithSignificantControl = new ArrayList<>();

    /** When this record was last scraped, used to decide if it is still fresh. */
    private Instant fetchedAt;

    protected Company() {
    }

    public Company(String companyNumber) {
        this.companyNumber = companyNumber;
    }

    /** Replaces the current officer list, keeping the back-reference consistent. */
    public void replaceOfficers(List<Officer> newOfficers) {
        this.officers.clear();
        for (Officer officer : newOfficers) {
            officer.setCompany(this);
            this.officers.add(officer);
        }
    }

    /** Replaces the current PSC list, keeping the back-reference consistent. */
    public void replacePersonsWithSignificantControl(List<PersonWithSignificantControl> newPscs) {
        this.personsWithSignificantControl.clear();
        for (PersonWithSignificantControl psc : newPscs) {
            psc.setCompany(this);
            this.personsWithSignificantControl.add(psc);
        }
    }
}
