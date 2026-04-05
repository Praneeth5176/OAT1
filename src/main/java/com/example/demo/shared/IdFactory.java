package com.example.demo.shared;

import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class IdFactory {

    public String next(String prefix) {
        return prefix + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }
}
