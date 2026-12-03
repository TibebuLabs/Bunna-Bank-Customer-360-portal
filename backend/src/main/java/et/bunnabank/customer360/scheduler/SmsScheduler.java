package et.bunnabank.customer360.scheduler;

import et.bunnabank.customer360.service.SmsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Dispatches scheduled SMS and retries that are due. The demo provider accepts
 * messages instantly; a real gateway would later post delivery receipts to
 * /api/sms/callback.
 */
@Component
public class SmsScheduler {

    private static final Logger log = LoggerFactory.getLogger(SmsScheduler.class);

    private final SmsService smsService;

    public SmsScheduler(SmsService smsService) {
        this.smsService = smsService;
    }

    @Scheduled(initialDelayString = "${app.sms.dispatch-initial-delay-ms:15000}",
            fixedDelayString = "${app.sms.dispatch-interval-ms:30000}")
    public void dispatchDueMessages() {
        try {
            int dispatched = smsService.processDueMessages();
            if (dispatched > 0) {
                log.info("SMS scheduler dispatched {} due message(s)", dispatched);
            }
        } catch (Exception ex) {
            log.error("SMS dispatch scheduler failed", ex);
        }
    }
}
