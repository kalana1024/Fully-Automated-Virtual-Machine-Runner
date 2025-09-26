package com.example.restapi.vm_script_runner.controller;

import com.example.restapi.vm_script_runner.model.AuditLog;
import com.example.restapi.vm_script_runner.model.User;
import com.example.restapi.vm_script_runner.model.UserVMAccess;
import com.example.restapi.vm_script_runner.repository.AuditLogRepository;
import com.example.restapi.vm_script_runner.repository.UserRepository;
import com.example.restapi.vm_script_runner.repository.UserVMAccessRepository;
import com.example.restapi.vm_script_runner.service.VMManagerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VMManagerService vmManager;

    @Autowired
    private UserVMAccessRepository vmAccessRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @GetMapping("/users")
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @GetMapping("/logs")
    public List<AuditLog> getAllLogs() {
        return auditLogRepository.findAll();
    }

    @PostMapping("/vm/force-stop")
    public ResponseEntity<String> forceStopVM(@RequestParam String vmName) {
        try {
            new ProcessBuilder("VBoxManage", "controlvm", vmName, "poweroff").start().waitFor();
            return ResponseEntity.ok(" VM forcibly stopped: " + vmName);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(" Failed to stop VM: " + e.getMessage());
        }
    }

    @DeleteMapping("/vm/delete")
    public ResponseEntity<String> deleteVM(@RequestParam String vmName) {
        try {
            new ProcessBuilder("VBoxManage", "unregistervm", vmName, "--delete").start().waitFor();
            List<UserVMAccess> accesses = vmAccessRepository.findByVmName(vmName);
            vmAccessRepository.deleteAll(accesses);
            return ResponseEntity.ok(" VM manually deleted: " + vmName);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(" VM deletion failed: " + e.getMessage());
        }
    }
}
