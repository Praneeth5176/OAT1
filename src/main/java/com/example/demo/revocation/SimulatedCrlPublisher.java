package com.example.demo.revocation;

import org.springframework.stereotype.Component;

@Component
public class SimulatedCrlPublisher implements CrlPublisher {

    @Override
    public PublicationStatus publishEntry(String certificateSerial, String certificateState, String reason) {
        return new PublicationStatus("SCHEDULED_NEXT_RUN", "CRL publication queued for " + certificateSerial + " with state " + certificateState + " because " + reason);
    }

    @Override
    public PublicationStatus generateScheduled() {
        return new PublicationStatus("SCHEDULED_COMPLETE", "Scheduled CRL generation completed using the configured 24h cadence");
    }

    @Override
    public PublicationStatus generateAdhoc(String triggerReason) {
        return new PublicationStatus("ADHOC_COMPLETE", "Adhoc CRL generated because " + triggerReason);
    }
}
