package com.photographynow.notifications.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NotificationsDomainTest {

    private final UUID user = UUID.randomUUID();

    @Test
    void draft_needs_a_user_and_a_title() {
        assertThat(NotificationDraft.of(null, "T", "titulo", null, null)).isEmpty();
        assertThat(NotificationDraft.of(user, "T", null, null, null)).isEmpty();
        assertThat(NotificationDraft.of(user, "T", "  ", null, null)).isEmpty();
    }

    @Test
    void draft_normalizes_the_rest() {
        Map<String, String> data = new HashMap<>();
        data.put("ok", "1");
        data.put("nulo", null);

        NotificationDraft d = NotificationDraft.of(user, "  ", " Título ", "  ", data).orElseThrow();

        assertThat(d.type()).isEqualTo(NotificationDraft.DEFAULT_TYPE);
        assertThat(d.title()).isEqualTo("Título");
        assertThat(d.body()).isNull();
        assertThat(d.data()).containsOnlyKeys("ok");
        assertThat(NotificationDraft.of(user, "T", "t", null, null).orElseThrow().data()).isEmpty();
    }

    @Test
    void draft_trims_long_texts_without_splitting_an_emoji() {
        String title = "a".repeat(119) + "📸📸";

        NotificationDraft d = NotificationDraft.of(user, "t".repeat(60), title, null, null).orElseThrow();

        assertThat(d.type()).hasSize(NotificationDraft.MAX_TYPE);
        assertThat(d.title()).isEqualTo("a".repeat(119));   // el emoji (2 chars) no cabe entero
    }

    @Test
    void device_registration_validates_and_trims() {
        assertThat(new DeviceRegistration(user, DevicePlatform.WEB, "  abc ").token()).isEqualTo("abc");
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> new DeviceRegistration(user, DevicePlatform.WEB, null))
                .isInstanceOf(InvalidDeviceException.class);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> new DeviceRegistration(user, null, "x"))
                .isInstanceOf(InvalidDeviceException.class);
        assertThat(new DeviceRegistration(user, DevicePlatform.WEB, "x".repeat(4096)).token()).hasSize(4096);
    }
}
