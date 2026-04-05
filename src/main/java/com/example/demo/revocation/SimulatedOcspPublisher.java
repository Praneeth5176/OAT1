package com.example.demo.revocation;

import org.springframework.stereotype.Component;

@Component
public class SimulatedOcspPublisher implements OcspPublisher {

    @Override
    public PublicationStatus publishStatus(String certificateSerial, String certificateState, String reason) {
        return new PublicationStatus("UPDATED_IMMEDIATELY", "OCSP status updated for " + certificateSerial + " with state " + certificateState + " because " + reason);
    }
}
