package com.photographynow.corrections.application.port.out;

import java.util.UUID;

/** Lo que gana la alumna (XP, insignias, racha) por usar las correcciones. Nunca debe hacer fallar la corrección. */
public interface CorrectionRewardsPort {

    /** Ha pedido una corrección (primera foto → insignia, y cuenta como actividad del día). */
    void photoRequested(UUID studentId);

    /** Le han entregado la corrección. */
    void correctionDelivered(UUID studentId, UUID correctionId);
}
