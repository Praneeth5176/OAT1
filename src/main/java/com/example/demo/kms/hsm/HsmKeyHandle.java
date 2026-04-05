package com.example.demo.kms.hsm;

public record HsmKeyHandle(
        String hsmKeyId,
        String algorithmFamily,
        Integer keySize,
        String curveName,
        boolean hardwareProtected
) {
}
