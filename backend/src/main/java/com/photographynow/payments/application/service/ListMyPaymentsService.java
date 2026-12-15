package com.photographynow.payments.application.service;

import com.photographynow.payments.application.PaymentView;
import com.photographynow.payments.application.Paging;
import com.photographynow.payments.application.port.in.ListMyPaymentsUseCase;
import com.photographynow.payments.application.port.out.PaymentPort;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ListMyPaymentsService implements ListMyPaymentsUseCase {

    private final PaymentPort payments;

    ListMyPaymentsService(PaymentPort payments) {
        this.payments = payments;
    }

    @Override
    public List<PaymentView> list(UUID userId, Paging paging) {
        return payments.findByUser(userId, paging).stream().map(PaymentView::of).toList();
    }
}
