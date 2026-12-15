package com.photographynow.plans.domain;

/**
 * Un plan del catálogo. Los precios pueden ser {@code null}: "por definir". Una cuota {@code null} es "sin límite".
 */
public record Plan(String code, String name, Integer monthlyPriceCents, Integer yearlyPriceCents, String currency,
                   Integer monthlyCorrectionQuota, boolean adFree, boolean allLessons, int trialDays, boolean active) {

    public static final String FREE_CODE = "FREE";

    public boolean isFree() {
        return FREE_CODE.equals(code);
    }

    /** El plan gratuito es lo que se tiene por defecto: no se contrata. */
    public void requirePurchasable() {
        if (isFree()) {
            throw new FreePlanNotPurchasableException();
        }
    }

    /** La prueba gratuita se ofrece una sola vez por persona. */
    public boolean offersTrialTo(boolean alreadyHadTrial) {
        return trialDays > 0 && !alreadyHadTrial;
    }
}
