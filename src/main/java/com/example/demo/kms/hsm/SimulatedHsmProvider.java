package com.example.demo.kms.hsm;

import com.example.demo.shared.IdFactory;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SimulatedHsmProvider implements HsmProvider {

    private final IdFactory idFactory;
    private final Map<String, StoredHsmKey> keys = new ConcurrentHashMap<>();

    public SimulatedHsmProvider(IdFactory idFactory) {
        this.idFactory = idFactory;
    }

    @Override
    public HsmKeyHandle generateKey(HsmKeySpec spec) {
        String hsmKeyId = idFactory.next("hsm");
        StoredHsmKey storedKey = new StoredHsmKey(hsmKeyId, spec.alias(), spec.algorithmFamily(), spec.keySize(), spec.curveName(), true);
        keys.put(hsmKeyId, storedKey);
        return toHandle(storedKey);
    }

    @Override
    public HsmKeyHandle rotateKey(String hsmKeyId, HsmKeySpec spec) {
        requireKey(hsmKeyId);
        StoredHsmKey rotatedKey = new StoredHsmKey(hsmKeyId, spec.alias(), spec.algorithmFamily(), spec.keySize(), spec.curveName(), true);
        keys.put(hsmKeyId, rotatedKey);
        return toHandle(rotatedKey);
    }

    @Override
    public void destroyKey(String hsmKeyId) {
        keys.remove(hsmKeyId);
    }

    @Override
    public String sign(String hsmKeyId, String payload) {
        StoredHsmKey key = requireKey(hsmKeyId);
        return encode("sig", key.hsmKeyId(), payload);
    }

    @Override
    public String encrypt(String hsmKeyId, String payload) {
        StoredHsmKey key = requireKey(hsmKeyId);
        return encode("enc", key.hsmKeyId(), payload);
    }

    @Override
    public String decrypt(String hsmKeyId, String payload) {
        StoredHsmKey key = requireKey(hsmKeyId);
        return "dec:" + key.hsmKeyId() + ":" + payload;
    }

    @Override
    public boolean exists(String hsmKeyId) {
        return keys.containsKey(hsmKeyId);
    }

    @Override
    public void restoreKey(HsmKeyHandle handle, String alias) {
        keys.put(handle.hsmKeyId(), new StoredHsmKey(
                handle.hsmKeyId(),
                alias,
                handle.algorithmFamily(),
                handle.keySize(),
                handle.curveName(),
                handle.hardwareProtected()
        ));
    }

    private StoredHsmKey requireKey(String hsmKeyId) {
        StoredHsmKey key = keys.get(hsmKeyId);
        if (key == null) {
            throw new IllegalArgumentException("Unknown HSM key: " + hsmKeyId);
        }
        return key;
    }

    private HsmKeyHandle toHandle(StoredHsmKey storedKey) {
        return new HsmKeyHandle(
                storedKey.hsmKeyId(),
                storedKey.algorithmFamily(),
                storedKey.keySize(),
                storedKey.curveName(),
                storedKey.hardwareProtected()
        );
    }

    private String encode(String prefix, String hsmKeyId, String payload) {
        String value = prefix + ":" + hsmKeyId + ":" + payload;
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private record StoredHsmKey(
            String hsmKeyId,
            String alias,
            String algorithmFamily,
            Integer keySize,
            String curveName,
            boolean hardwareProtected
    ) {
    }
}
