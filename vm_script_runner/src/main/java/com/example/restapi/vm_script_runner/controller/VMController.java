package com.example.restapi.vm_script_runner.controller;



import com.example.restapi.vm_script_runner.model.User;
import com.example.restapi.vm_script_runner.model.UserVMAccess;
import com.example.restapi.vm_script_runner.model.VMUsageLog;
import com.example.restapi.vm_script_runner.repository.UserRepository;
import com.example.restapi.vm_script_runner.repository.UserVMAccessRepository;
import com.example.restapi.vm_script_runner.repository.VMUsageLogRepository;
import com.example.restapi.vm_script_runner.service.EmailService;
import com.example.restapi.vm_script_runner.service.VMManagerService;
import com.example.restapi.vm_script_runner.service.VMStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import java.io.BufferedReader;
import java.io.InputStreamReader;


import java.io.*;
import java.net.ServerSocket;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/vm")
@CrossOrigin(origins = "*")
public class VMController {

    private static final String BASH_PATH = "C:\\Program Files\\Git\\bin\\bash.exe";
    private static final String SCRIPT_PATH = "C:\\Users\\ProgrammerX\\vm-scripts\\start_vm.sh";

    @Autowired
    private VMManagerService vmManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserVMAccessRepository vmAccessRepository;

    @Autowired
    private RateLimiterService rateLimiterService;

    @Autowired
    private VMUsageLogRepository usageLogRepository;

    @Autowired
    private EmailService emailService;

    @PostMapping("/start")
    public ResponseEntity<?> startVM(@RequestParam String vmTemplateName) {
        // 1. Authentication + rate-limit
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) return ResponseEntity.status(403).body("User not authenticated.");

        if (!rateLimiterService.resolveBucket(username).tryConsume(1)) {
            return ResponseEntity.status(429)
                    .body("Rate limit exceeded. You can only start a VM 3 times per hour.");
        }

        // 2. Reuse an existing VM if still valid
        List<UserVMAccess> accesses = vmAccessRepository.findByUserId(user.getId());
        if (!accesses.isEmpty()) {
            UserVMAccess existing = accesses.get(0);
            if (LocalDateTime.now().isBefore(existing.getEndTime())) {
                String vmName = existing.getVmName();
                if (isVmRunning(vmName)) {
                    return ResponseEntity.ok(Map.of(
                            "vmName", vmName,
                            "status", "already running"
                    ));
                }
                // else—fall through to start via script
            } else {
                // expired: delete and remove record
                try {
                    new ProcessBuilder("VBoxManage", "unregistervm", existing.getVmName(), "--delete")
                            .start().waitFor();
                } catch (Exception ignored) {}
                vmAccessRepository.delete(existing);
            }
        }

        // 3. Clone new VM
        String newVmName = "user-" + username + "-vm-" + System.currentTimeMillis();
        try {
            ProcessBuilder clone = new ProcessBuilder(
                    "VBoxManage", "clonevm", vmTemplateName,
                    "--name", newVmName, "--register"
            );
            Process pClone = clone.start();
            int cloneCode = pClone.waitFor();
            if (cloneCode != 0) {
                String err = new BufferedReader(
                        new InputStreamReader(pClone.getErrorStream()))
                        .lines().collect(Collectors.joining("\n"));
                return ResponseEntity.status(500)
                        .body("Failed to clone VM:\n" + err);
            }

            // USB biz
            new ProcessBuilder("VBoxManage", "modifyvm", newVmName, "--usb", "on", "--usbehci", "on")
                    .start().waitFor();
            new ProcessBuilder("VBoxManage", "usbfilter", "add", "0",
                    "--target", newVmName,
                    "--name", "AllowAnyUSB",
                    "--action", "hold")
                    .start().waitFor();

            // 4. Start headless via your Bash script and capture its output
            ProcessBuilder start = new ProcessBuilder(BASH_PATH, SCRIPT_PATH, newVmName);
            start.redirectErrorStream(true);
            Process pStart = start.start();

            BufferedReader reader = new BufferedReader(new InputStreamReader(pStart.getInputStream()));
            List<String> lines = reader.lines().collect(Collectors.toList());
            int code = pStart.waitFor();
            if (code != 0) {
                return ResponseEntity.status(500)
                        .body("Failed to start VM:\n" + String.join("\n", lines));
            }

            // 5. Parse out the VNC port from the script’s echo
            String connectLine = lines.stream()
                    .filter(l -> l.contains("Connect your VNC client to:"))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("No VNC port in output"));
            String portStr = connectLine.replaceAll(".*:(\\d+)$", "$1");
            int vncPort = Integer.parseInt(portStr);

            // 6. Record access and return
            UserVMAccess access = new UserVMAccess();
            access.setUser(user);
            access.setVmName(newVmName);
            access.setStartTime(LocalDateTime.now());
            access.setEndTime(LocalDateTime.now().plusMinutes(30));
            vmAccessRepository.save(access);

            Map<String,Object> resp = new HashMap<>();
            resp.put("vmName", newVmName);
            resp.put("vncPort", vncPort);
            resp.put("status", "VM started successfully");
            return ResponseEntity.ok(resp);

        } catch (IOException | InterruptedException ex) {
            return ResponseEntity.status(500)
                    .body("Exception while cloning/starting: " + ex.getMessage());
        }
    }

    // Helper to check if a VM is already running
    private boolean isVmRunning(String name) {
        try {
            ProcessBuilder pb = new ProcessBuilder("VBoxManage", "showvminfo", name, "--machinereadable");
            Process p = pb.start();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            return r.lines().anyMatch(line -> line.startsWith("VMState=") && line.contains("running"));
        } catch (Exception e) {
            return false;
        }
    }
}
