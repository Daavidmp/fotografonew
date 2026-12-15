package com.photographynow.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class EmailTest {

    @Test
    void is_normalized_to_lowercase_without_surrounding_spaces() {
        assertThat(new Email("  Ana@Mail.COM ").value()).isEqualTo("ana@mail.com");
    }

    @Test
    void same_address_written_differently_is_equal() {
        assertThat(new Email("ANA@mail.com")).isEqualTo(new Email("ana@MAIL.com"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "sin-arroba", "@sin-usuario.com", "sin-dominio@", "sin-punto@dominio", "dos@@arrobas.com", "con espacio@mail.com"})
    void rejects_invalid_addresses(String value) {
        assertThatThrownBy(() -> new Email(value)).isInstanceOf(InvalidUserDataException.class);
    }

    @Test
    void rejects_addresses_longer_than_254_characters() {
        String tooLong = "a".repeat(250) + "@x.com";
        assertThatThrownBy(() -> new Email(tooLong)).isInstanceOf(InvalidUserDataException.class);
    }
}
