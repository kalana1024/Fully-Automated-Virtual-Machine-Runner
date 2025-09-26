package com.example.restapi.vm_script_runner.service;

import com.example.restapi.vm_script_runner.model.UserVMAccess;
import com.example.restapi.vm_script_runner.model.VMUsageLog;
import com.example.restapi.vm_script_runner.repository.UserVMAccessRepository;
import com.example.restapi.vm_script_runner.repository.VMUsageLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AutoShutdownService {

    private static final String SHUTDOWN_COMMAND = "VBoxManage controlvm %s poweroff";

    @Autowired
    private UserVMAccessRepository vmAccessRepository;

    @Autowired
    private VMUsageLogRepository usageLogRepository;

    @Autowired
    private VMManagerService vmManager;

    @Autowired
    private EmailService emailService;

    // Every 5 minutes, check and shutdown idle VMs
    @Scheduled(fixedRate = 5 * 60 * 1000) // 5 minutes
    public void checkAndShutdownIdleVMs() {
        List<UserVMAccess> allAccesses = vmAccessRepository.findAll();

        for (UserVMAccess access : allAccesses) {
            String vmName = access.getVmName();
            LocalDateTime now = LocalDateTime.now();

            if (now.isAfter(access.getEndTime().minusMinutes(10)) && now.isBefore(access.getEndTime())) {
                emailService.send(access.getUser().getEmail(), "⚠️ VM Expiry Warning", "Your VM " + vmName + " will be shut down in 10 minutes.");
            }

            // VM is expired
            if (now.isAfter(access.getEndTime())) {
                if (vmManager.isRunning(vmName)) {
                    try {
                        System.out.println("⏳ Shutting down expired VM: " + vmName);

                        // Shut down VM
                        ProcessBuilder shutdownBuilder = new ProcessBuilder("VBoxManage", "controlvm", vmName, "poweroff");
                        Process shutdownProcess = shutdownBuilder.start();

                        BufferedReader errorReader = new BufferedReader(new InputStreamReader(shutdownProcess.getErrorStream()));
                        String line;
                        while ((line = errorReader.readLine()) != null) {
                            System.err.println("ERR: " + line);
                        }

                        int exitCode = shutdownProcess.waitFor();
                        if (exitCode == 0) {
                            System.out.println("✅ VM shut down successfully: " + vmName);
                        } else {
                            System.err.println("❌ VM shutdown failed with code: " + exitCode);
                        }

                        // Log usage
                        VMUsageLog log = new VMUsageLog();
                        log.setUser(access.getUser());
                        log.setVmName(vmName);
                        log.setStartTime(access.getStartTime());
                        log.setEndTime(now);
                        log.setDurationInMinutes(Duration.between(access.getStartTime(), now).toMinutes());

                        usageLogRepository.save(log);

                        System.out.println("📝 Logged VM usage for: " + vmName);

                    } catch (Exception e) {
                        System.err.println("⚠️ Failed to shut down VM " + vmName + ": " + e.getMessage());
                    }
                }
            }
        }
    }
}