package com.investment.approval;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class NotificationListener {

    private static final Logger log =
        LoggerFactory.getLogger(NotificationListener.class);

    @TransactionalEventListener
    public void onFinalized(FinalizedEvent event) {
        log.info(
            "ia_finalized applicationId={} status={} requester={}",
            event.applicationId(),
            event.status(),
            event.requester()
        );
    }
}