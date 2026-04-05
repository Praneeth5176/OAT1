package com.example.demo.kms.hsm;

public interface HsmProvider {

    HsmKeyHandle generateKey(HsmKeySpec spec);

    HsmKeyHandle rotateKey(String hsmKeyId, HsmKeySpec spec);

    void destroyKey(String hsmKeyId);

    String sign(String hsmKeyId, String payload);

    String encrypt(String hsmKeyId, String payload);

    String decrypt(String hsmKeyId, String payload);

    boolean exists(String hsmKeyId);

    void restoreKey(HsmKeyHandle handle, String alias);
}
