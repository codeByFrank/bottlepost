package com.codebyfrank.bottlepost.service;

import com.codebyfrank.bottlepost.dto.MemoryLinkRequest;
import com.codebyfrank.bottlepost.exception.InvalidFieldException;
import com.codebyfrank.bottlepost.model.MemoryLink;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MemoryLinkReaderTest {

    @Test
    void read_shortLinkWithATimeMark_keepsTheUrlUnchanged() {
        MemoryLinkRequest request = new MemoryLinkRequest("https://youtu.be/abc123?t=42", "Our first demo",
                "At 0:42 the deploy works.");

        assertThat(MemoryLinkReader.read(request)).contains(
                new MemoryLink("https://youtu.be/abc123?t=42", "Our first demo", "At 0:42 the deploy works."));
    }

    @Test
    void read_stripsSpaces_andTurnsBlankLabelAndNoteIntoNone() {
        MemoryLinkRequest request = new MemoryLinkRequest("  https://example.com/blog/first-post  ", "  ", "");

        assertThat(MemoryLinkReader.read(request)).contains(
                new MemoryLink("https://example.com/blog/first-post", null, null));
    }

    @Test
    void read_acceptsTheSchemeInCapitalLetters() {
        assertThat(MemoryLinkReader.read(new MemoryLinkRequest("HTTPS://example.com", null, null))).isPresent();
    }

    @Test
    void read_withoutAnything_removesTheLink() {
        assertThat(MemoryLinkReader.read(new MemoryLinkRequest(" ", null, ""))).isEmpty();
    }

    @Test
    void read_labelWithoutAUrl_isRejected() {
        MemoryLinkRequest request = new MemoryLinkRequest("", "Our first demo", null);

        assertThatThrownBy(() -> MemoryLinkReader.read(request))
                .isInstanceOf(InvalidFieldException.class)
                .hasMessage("Please add a link, or remove the label and the note.")
                .extracting("field").isEqualTo("link.url");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://example.com/video",
            "ftp://example.com/video",
            "javascript:alert(1)",
            "example.com/video",
            "//example.com/video"})
    void read_otherSchemes_areRejected(String url) {
        MemoryLinkRequest request = new MemoryLinkRequest(url, null, null);

        assertThatThrownBy(() -> MemoryLinkReader.read(request))
                .isInstanceOf(InvalidFieldException.class)
                .hasMessage("The link must start with https://.");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://user:secret@example.com/video",
            "https://user@example.com/video",
            "https://user:secret@exa_mple.com/video"})
    void read_urlWithCredentials_isRejected(String url) {
        MemoryLinkRequest request = new MemoryLinkRequest(url, null, null);

        assertThatThrownBy(() -> MemoryLinkReader.read(request))
                .isInstanceOf(InvalidFieldException.class)
                .hasMessage("The link must not contain a user name or a password.");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://",
            "https:///video",
            "https:example.com",
            "https://exa mple.com/video",
            "https://example.com/a b"})
    void read_urlWithoutAHostOrWithBrokenSyntax_isRejected(String url) {
        MemoryLinkRequest request = new MemoryLinkRequest(url, null, null);

        assertThatThrownBy(() -> MemoryLinkReader.read(request))
                .isInstanceOf(InvalidFieldException.class)
                .hasMessage("This is not a valid link.");
    }
}
