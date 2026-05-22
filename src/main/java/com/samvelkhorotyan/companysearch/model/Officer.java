package com.samvelkhorotyan.companysearch.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * A company officer (director, secretary, etc.). Belongs to exactly one Company.
 */
@Entity
@Table(name = "officer")
@Getter
public class Officer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private String role;

    private String status;

    private LocalDate appointedOn;

    @Setter
    @ManyToOne
    @JoinColumn(name = "company_number")
    private Company company;

    protected Officer() {
    }

    public Officer(String name, String role, String status, LocalDate appointedOn) {
        this.name = name;
        this.role = role;
        this.status = status;
        this.appointedOn = appointedOn;
    }
}
