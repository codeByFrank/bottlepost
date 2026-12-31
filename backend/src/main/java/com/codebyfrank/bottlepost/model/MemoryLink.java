package com.codebyfrank.bottlepost.model;

/** The memory link of an entry. {@code label} and {@code note} can be missing. */
public record MemoryLink(String url, String label, String note) {
}
