package com.example.demo.kms.hsm;

public record HsmKeySpec(
        String alias,
        String algorithmFamily,
        Integer keySize,
        String curveName
) {
}
