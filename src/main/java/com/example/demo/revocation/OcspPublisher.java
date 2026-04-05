package com.example.demo.revocation;

public interface OcspPublisher {

    PublicationStatus publishStatus(String certificateSerial, String certificateState, String reason);

    record PublicationStatus(String status, String note) {
    }
}
