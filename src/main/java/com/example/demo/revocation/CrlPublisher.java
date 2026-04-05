package com.example.demo.revocation;

public interface CrlPublisher {

    PublicationStatus publishEntry(String certificateSerial, String certificateState, String reason);

    PublicationStatus generateScheduled();

    PublicationStatus generateAdhoc(String triggerReason);

    record PublicationStatus(String status, String note) {
    }
}
