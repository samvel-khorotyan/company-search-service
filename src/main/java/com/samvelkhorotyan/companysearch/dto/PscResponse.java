package com.samvelkhorotyan.companysearch.dto;

import java.util.List;

public record PscResponse(
        String name,
        List<String> naturesOfControl) {
}
