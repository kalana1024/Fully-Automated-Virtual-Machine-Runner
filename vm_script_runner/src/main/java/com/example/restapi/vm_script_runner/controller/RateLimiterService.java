package com.example.restapi.vm_script_runner.controller;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimiterService {

    private final Map<String, Bucket> bucketCache = new ConcurrentHashMap<>();

    public Bucket resolveBucket(String username) {
        return bucketCache.computeIfAbsent(username, this::newBucket);
    }

    private Bucket newBucket(String username) {
        Refill refill = Refill.intervally(3, Duration.ofHours(1)); // ⏱ 3 requests/hour
        Bandwidth limit = Bandwidth.classic(3, refill);
        return Bucket.builder()
                .addLimit(limit)
                .build();
    }
}
