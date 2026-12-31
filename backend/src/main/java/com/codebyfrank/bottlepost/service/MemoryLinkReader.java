package com.codebyfrank.bottlepost.service;

import com.codebyfrank.bottlepost.dto.MemoryLinkRequest;
import com.codebyfrank.bottlepost.exception.InvalidFieldException;
import com.codebyfrank.bottlepost.model.MemoryLink;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Optional;

/**
 * Turns the memory link of a request into the link that is stored. The url is only checked and stored as text:
 * the server never sends a request to it.
 */
final class MemoryLinkReader {

    private static final String URL_FIELD = "link.url";

    private MemoryLinkReader() {
    }

    /** Empty if the request removes the link. Throws {@link InvalidFieldException} if the link is not allowed. */
    static Optional<MemoryLink> read(MemoryLinkRequest request) {
        String url = stripToNull(request.url());
        String label = stripToNull(request.label());
        String note = stripToNull(request.note());
        if (url == null) {
            if (label != null || note != null) {
                throw new InvalidFieldException(URL_FIELD, "Please add a link, or remove the label and the note.");
            }
            return Optional.empty();
        }
        check(url);
        return Optional.of(new MemoryLink(url, label, note));
    }

    private static void check(String url) {
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException exception) {
            throw new InvalidFieldException(URL_FIELD, "This is not a valid link.");
        }
        if (!"https".equalsIgnoreCase(uri.getScheme())) {
            throw new InvalidFieldException(URL_FIELD, "The link must start with https://.");
        }
        // Checked on the raw authority too: a URI whose authority Java cannot split has no user info and no host.
        String authority = uri.getRawAuthority();
        if (uri.getRawUserInfo() != null || (authority != null && authority.contains("@"))) {
            throw new InvalidFieldException(URL_FIELD, "The link must not contain a user name or a password.");
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new InvalidFieldException(URL_FIELD, "This is not a valid link.");
        }
    }

    private static String stripToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.strip();
    }
}
