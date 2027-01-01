package com.codebyfrank.bottlepost.dto;

import com.codebyfrank.bottlepost.model.MemoryLink;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record MemoryLinkResponse(String url, String label, String note) {

    public static MemoryLinkResponse of(MemoryLink link) {
        return new MemoryLinkResponse(link.url(), link.label(), link.note());
    }
}
