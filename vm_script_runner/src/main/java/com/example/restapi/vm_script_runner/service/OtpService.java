package com.example.restapi.vm_script_runner.service;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class OtpService {

    private final Map<String, String> otpCache = new ConcurrentHashMap<>();

    public String generateOtp(String username) {
        String otp = String.valueOf((int)(Math.random() * 900000) + 100000);
        otpCache.put(username, otp);
        return otp;
    }

    public boolean validateOtp(String username, String enteredOtp) {
        return otpCache.containsKey(username) && otpCache.get(username).equals(enteredOtp);
    }

    public void clearOtp(String username) {
        otpCache.remove(username);
    }
}
