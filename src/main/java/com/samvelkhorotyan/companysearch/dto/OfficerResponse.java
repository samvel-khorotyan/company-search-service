package com.samvelkhorotyan.companysearch.dto;

import java.time.LocalDate;

public record OfficerResponse(
        String name,
        String role,
        String status,
        LocalDate appointedOn) {
}
