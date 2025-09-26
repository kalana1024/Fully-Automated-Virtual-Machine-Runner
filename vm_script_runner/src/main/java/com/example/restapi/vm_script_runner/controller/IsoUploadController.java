package com.example.restapi.vm_script_runner.controller;

import com.example.restapi.vm_script_runner.dto.ResourceSuggestion;
import com.example.restapi.vm_script_runner.model.User;
import com.example.restapi.vm_script_runner.repository.UserRepository;
import com.example.restapi.vm_script_runner.repository.UserVMAccessRepository;
import com.example.restapi.vm_script_runner.service.ResourceSuggestionService;
import com.example.restapi.vm_script_runner.service.VMManagerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/vm")
@CrossOrigin(origins = "*")
public class IsoUploadController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VMManagerService vmManager;

    @Autowired
    private UserVMAccessRepository accessRepo;

    @Autowired
    private ResourceSuggestionService suggestionService;

    private final Path isoUploadDir = Paths.get("user-isos");

    @PostMapping("/upload-iso")
    public ResponseEntity<?> uploadISO(@RequestParam("file") MultipartFile isoFile) throws IOException {
        // Authenticate and get user
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) return ResponseEntity.status(403).body("Unauthorized");

        // Validate file type
        if (!isoFile.getOriginalFilename().toLowerCase().endsWith(".iso")) {
            return ResponseEntity.badRequest().body("Only ISO files are allowed.");
        }

        // Generate AI resource suggestions
        long fileSizeMB = isoFile.getSize() / (1024 * 1024);
        ResourceSuggestion suggestion = suggestionService.suggestResources(isoFile.getOriginalFilename(), fileSizeMB);

        // Save the ISO to disk
        String fileName = "custom-" + System.currentTimeMillis() + ".iso";
        Path userIsoPath = isoUploadDir.resolve(username);
        Files.createDirectories(userIsoPath);
        Path isoPath = userIsoPath.resolve(fileName);
        isoFile.transferTo(isoPath);

        // Create VM
        String newVmName = "iso-vm-" + username + "-" + System.currentTimeMillis();
        boolean success = vmManager.createVMFromISO(newVmName, isoPath.toString(), username, user);

        // Respond to client
        Map<String, Object> response = new HashMap<>();
        response.put("vmName", newVmName);
        response.put("suggestion", suggestion);

        if (success) {
            response.put("status", "✅ ISO uploaded and VM created successfully.");
            return ResponseEntity.ok(response);
        } else {
            response.put("status", "❌ Failed to create VM from ISO.");
            return ResponseEntity.status(500).body(response);
        }
    }


    public UserVMAccessRepository getAccessRepo() {
        return accessRepo;
    }

    public void setAccessRepo(UserVMAccessRepository accessRepo) {
        this.accessRepo = accessRepo;
    }
}