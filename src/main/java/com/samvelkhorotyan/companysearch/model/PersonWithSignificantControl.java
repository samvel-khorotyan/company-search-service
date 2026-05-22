package com.samvelkhorotyan.companysearch.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * A person (or entity) with significant control over a company. Optional in the
 * task, but cheap to include since the page structure mirrors the officers page.
 */
@Entity
@Table(name = "person_with_significant_control")
@Getter
public class PersonWithSignificantControl {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @ElementCollection
    @CollectionTable(name = "psc_nature_of_control", joinColumns = @JoinColumn(name = "psc_id"))
    @Column(name = "nature_of_control", length = 500)
    private List<String> naturesOfControl = new ArrayList<>();

    @Setter
    @ManyToOne
    @JoinColumn(name = "company_number")
    private Company company;

    protected PersonWithSignificantControl() {
    }

    public PersonWithSignificantControl(String name, List<String> naturesOfControl) {
        this.name = name;
        this.naturesOfControl = naturesOfControl;
    }
}
