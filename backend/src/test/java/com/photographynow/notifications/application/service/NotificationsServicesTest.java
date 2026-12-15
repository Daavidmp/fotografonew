package com.photographynow.notifications.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.notifications.application.NotificationView;
import com.photographynow.notifications.application.Paging;
import com.photographynow.notifications.application.port.in.NotifyUseCase.NotificationRequest;
import com.photographynow.notifications.application.service.NotificationsTestKit.FakeDevices;
import com.photographynow.notifications.application.service.NotificationsTestKit.FakeNotifications;
import com.photographynow.notifications.application.service.NotificationsTestKit.FakePush;
import com.photographynow.notifications.domain.DevicePlatform;
import com.photographynow.notifications.domain.InvalidDeviceException;
import com.photographynow.notifications.domain.NotificationNotFoundException;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NotificationsServicesTest {

    private final UUID ana = UUID.randomUUID();
    private final UUID luis = UUID.randomUUID();
    private final FakeNotifications store = new FakeNotifications();
    private final FakeDevices devices = new FakeDevices();
    private final FakePush push = new FakePush();
    private final NotifyService notify = new NotifyService(store, devices, push, NotificationsTestKit.clock());
    private final NotificationInboxService inbox = new NotificationInboxService(store, NotificationsTestKit.clock());
    private final ManageDevicesService manage = new ManageDevicesService(devices, NotificationsTestKit.clock());

    private NotificationRequest request(UUID user, String title) {
        return new NotificationRequest(user, "NEW_MESSAGE", title, null, null);
    }

    // ------------------------------------------------------------------ enviar

    @Test
    void sends_to_the_inbox_and_pushes_to_every_device() {
        manage.register(ana, DevicePlatform.IOS, "tok-1");
        manage.register(ana, DevicePlatform.ANDROID, "tok-2");

        notify.send(new NotificationRequest(ana, "NEW_MESSAGE", "Hola", "cuerpo", Map.of("a", "1")));

        assertThat(store.saved).hasSize(1);
        assertThat(store.saved.get(0).data()).containsEntry("a", "1");
        assertThat(push.tokens).containsExactlyInAnyOrder("tok-1", "tok-2");
    }

    @Test
    void without_devices_nothing_is_pushed() {
        notify.send(request(ana, "Hola"));

        assertThat(store.saved).hasSize(1);
        assertThat(push.tokens).isEmpty();
    }

    @Test
    void invalid_requests_are_ignored_without_throwing() {
        assertThatCode(() -> {
            notify.send(null);
            notify.send(request(null, "Hola"));
            notify.send(request(ana, null));
            notify.send(request(ana, "   "));
        }).doesNotThrowAnyException();

        assertThat(store.saved).isEmpty();
    }

    @Test
    void a_storage_failure_never_reaches_the_caller() {
        store.failOnSave = true;

        assertThatCode(() -> notify.send(request(ana, "Hola"))).doesNotThrowAnyException();
    }

    @Test
    void a_push_failure_does_not_throw_and_does_not_stop_the_other_devices() {
        manage.register(ana, DevicePlatform.IOS, "tok-1");
        manage.register(ana, DevicePlatform.WEB, "tok-2");
        push.fail = true;

        assertThatCode(() -> notify.send(request(ana, "Hola"))).doesNotThrowAnyException();

        assertThat(store.saved).hasSize(1);
        assertThat(push.tokens).hasSize(2);
    }

    // ------------------------------------------------------------------ bandeja

    @Test
    void reads_only_my_notifications_and_counts_unread() {
        notify.send(request(ana, "Para Ana"));
        notify.send(request(luis, "Para Luis"));

        assertThat(inbox.list(ana, false, Paging.of(null, null))).extracting(NotificationView::title).containsExactly("Para Ana");
        assertThat(inbox.unreadCount(ana)).isEqualTo(1);
    }

    @Test
    void mark_read_is_idempotent_and_hides_other_peoples_notifications() {
        notify.send(request(ana, "Para Ana"));
        UUID id = store.saved.get(0).id();

        inbox.markRead(ana, id);
        inbox.markRead(ana, id);

        assertThat(inbox.unreadCount(ana)).isZero();
        assertThatThrownBy(() -> inbox.markRead(luis, id)).isInstanceOf(NotificationNotFoundException.class);
        assertThatThrownBy(() -> inbox.markRead(ana, UUID.randomUUID())).isInstanceOf(NotificationNotFoundException.class);
    }

    @Test
    void read_all_only_touches_mine() {
        notify.send(request(ana, "1"));
        notify.send(request(ana, "2"));
        notify.send(request(luis, "3"));

        inbox.markAllRead(ana);

        assertThat(inbox.unreadCount(ana)).isZero();
        assertThat(inbox.unreadCount(luis)).isEqualTo(1);
    }

    // ------------------------------------------------------------------ dispositivos

    @Test
    void registering_moves_the_token_to_the_new_owner_and_is_idempotent() {
        manage.register(ana, DevicePlatform.IOS, "tok-1");
        manage.register(ana, DevicePlatform.IOS, "tok-1");
        assertThat(devices.findByUser(ana)).hasSize(1);

        manage.register(luis, DevicePlatform.IOS, " tok-1 ");

        assertThat(devices.findByUser(ana)).isEmpty();
        assertThat(devices.findByUser(luis)).hasSize(1);
    }

    @Test
    void invalid_devices_are_rejected() {
        assertThatThrownBy(() -> manage.register(ana, null, "t")).isInstanceOf(InvalidDeviceException.class);
        assertThatThrownBy(() -> manage.register(ana, DevicePlatform.WEB, " ")).isInstanceOf(InvalidDeviceException.class);
        assertThatThrownBy(() -> manage.register(ana, DevicePlatform.WEB, "x".repeat(4097))).isInstanceOf(InvalidDeviceException.class);
        assertThatThrownBy(() -> manage.unregister(ana, null)).isInstanceOf(InvalidDeviceException.class);
    }

    @Test
    void unregister_only_removes_my_token() {
        manage.register(ana, DevicePlatform.IOS, "tok-1");

        manage.unregister(luis, "tok-1");
        assertThat(devices.findByUser(ana)).hasSize(1);

        manage.unregister(ana, "tok-1");
        manage.unregister(ana, "tok-1");
        assertThat(devices.findByUser(ana)).isEmpty();
    }
}
