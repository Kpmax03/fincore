
package com.payment_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class InternalServiceConfig {

    @Value("${ledger.internal-service-key}")
    private String ledgerInternalServiceKey;

    public String getLedgerInternalServiceKey() {
        return ledgerInternalServiceKey;
    }
    @Value("${notification.internal-service-key}")
    private String notificationInternalServiceKey;

    public String getNotificationInternalServiceKey() {
        return notificationInternalServiceKey;
    }
}
