package com.photographynow.notifications.application.port.out;

import com.photographynow.notifications.application.NotificationView;
import com.photographynow.notifications.application.Paging;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Almacén de la bandeja. */
public interface NotificationStorePort {

    void save(NotificationView notification);

    /** Las de {@code userId}, de la más reciente a la más antigua. */
    List<NotificationView> findByUser(UUID userId, boolean unreadOnly, Paging paging);

    long countUnread(UUID userId);

    /**
     * Marca como leída (solo si aún no lo estaba, sin pisar la fecha anterior).
     *
     * @return true si la notificación existe y es de {@code userId}, esté leída ya o no
     */
    boolean markRead(UUID userId, UUID notificationId, Instant at);

    void markAllRead(UUID userId, Instant at);
}
