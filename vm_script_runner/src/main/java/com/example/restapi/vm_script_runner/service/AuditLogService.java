package com.example.restapi.vm_script_runner.service;


import com.example.restapi.vm_script_runner.model.AuditLog;
import com.example.restapi.vm_script_runner.repository.AuditLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AuditLogService {

    @Autowired
    private AuditLogRepository auditLogRepo;

    public void log(String action, String description, String username) {
        AuditLog log = new AuditLog();
        log.setAction(action);
        log.setDescription(description);
        log.setUsername(username);
        log.setTimestamp(LocalDateTime.now());
        auditLogRepo.save(log);
    }
}