package com.photographynow.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class RawPasswordTest {

    @Test
    void accepts_eight_characters() {
        assertThatCode(() -> new RawPassword("12345678")).doesNotThrowAnyException();
    }

    @Test
    void rejects_fewer_than_eight_characters() {
        assertThatThrownBy(() -> new RawPassword("1234567")).isInstanceOf(InvalidUserDataException.class);
    }

    @Test
    void rejects_null() {
        assertThatThrownBy(() -> new RawPassword(null)).isInstanceOf(InvalidUserDataException.class);
    }

    @Test
    void limit_is_counted_in_bytes_not_characters_because_bcrypt_truncates_at_72_bytes() {
        String seventyTwoBytes = "a".repeat(72);
        String seventyTwoCharsButMoreBytes = "ñ".repeat(72);   // cada "ñ" ocupa 2 bytes en UTF-8

        assertThatCode(() -> new RawPassword(seventyTwoBytes)).doesNotThrowAnyException();
        assertThatThrownBy(() -> new RawPassword(seventyTwoCharsButMoreBytes)).isInstanceOf(InvalidUserDataException.class);
    }

    @Test
    void never_reveals_its_value_when_printed() {
        assertThat(new RawPassword("super-secreta-123").toString()).doesNotContain("super-secreta");
    }
}
