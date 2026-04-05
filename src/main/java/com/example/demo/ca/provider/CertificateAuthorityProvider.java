package com.example.demo.ca.provider;

public interface CertificateAuthorityProvider {

    SubCaMaterial prepareSubCa(String caId, String hsmKeyLabel, String displayName);

    ChainPublication publishChain(String caId);

    KeyRotationPlan requestKeyRotation(String caId);

    record SubCaMaterial(String csrPem, String note) {
    }

    record ChainPublication(String status, String endpoint, String note) {
    }

    record KeyRotationPlan(String status, String note) {
    }
}
