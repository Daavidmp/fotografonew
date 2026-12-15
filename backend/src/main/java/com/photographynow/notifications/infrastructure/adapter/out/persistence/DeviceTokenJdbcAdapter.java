package com.photographynow.notifications.infrastructure.adapter.out.persistence;

import com.photographynow.notifications.application.DeviceTokenView;
import com.photographynow.notifications.application.port.out.DeviceTokenStorePort;
import com.photographynow.notifications.domain.DevicePlatform;
import com.photographynow.notifications.domain.DeviceRegistration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Tokens de dispositivo en PostgreSQL. El alta es un upsert atómico sobre el índice único del token. */
@Component
class DeviceTokenJdbcAdapter implements DeviceTokenStorePort {

    private final JdbcClient jdbc;

    DeviceTokenJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void register(DeviceRegistration r, Instant now, int maxPerUser) {
        jdbc.sql("""
                        INSERT INTO device_tokens (id, user_id, platform, token, created_at)
                        VALUES (:id, :user, :platform, :token, :now)
                        ON CONFLICT (token) DO UPDATE
                           SET user_id = EXCLUDED.user_id, platform = EXCLUDED.platform, created_at = EXCLUDED.created_at
                        """)
                .param("id", UUID.randomUUID()).param("user", r.userId()).param("platform", r.platform().name())
                .param("token", r.token()).param("now", OffsetDateTime.ofInstant(now, ZoneOffset.UTC)).update();
        // Se conservan el recién registrado y los (max - 1) más recientes de los demás.
        jdbc.sql("""
                        DELETE FROM device_tokens
                         WHERE user_id = :user AND token <> :token
                           AND id NOT IN (SELECT id FROM device_tokens
                                           WHERE user_id = :user AND token <> :token
                                           ORDER BY created_at DESC, id DESC LIMIT :keep)
                        """)
                .param("user", r.userId()).param("token", r.token()).param("keep", maxPerUser - 1).update();
    }

    @Override
    public void remove(UUID userId, String token) {
        jdbc.sql("DELETE FROM device_tokens WHERE user_id = :user AND token = :token")
                .param("user", userId).param("token", token).update();
    }

    @Override
    public List<DeviceTokenView> findByUser(UUID userId) {
        return jdbc.sql("SELECT id, user_id, platform, token FROM device_tokens WHERE user_id = :user ORDER BY created_at DESC, id DESC")
                .param("user", userId)
                .query((rs, row) -> new DeviceTokenView(rs.getObject("id", UUID.class), rs.getObject("user_id", UUID.class),
                        DevicePlatform.valueOf(rs.getString("platform")), rs.getString("token")))
                .list();
    }
}
