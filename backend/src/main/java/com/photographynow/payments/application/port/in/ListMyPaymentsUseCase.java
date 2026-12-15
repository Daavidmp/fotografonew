package com.photographynow.payments.application.port.in;

import com.photographynow.payments.application.PaymentView;
import com.photographynow.payments.application.Paging;
import java.util.List;
import java.util.UUID;

public interface ListMyPaymentsUseCase {

    /** Mis pagos, del más reciente al más antiguo. */
    List<PaymentView> list(UUID userId, Paging paging);
}
