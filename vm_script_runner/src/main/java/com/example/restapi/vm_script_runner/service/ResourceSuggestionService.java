package com.example.restapi.vm_script_runner.service;


import com.example.restapi.vm_script_runner.dto.ResourceSuggestion;
import org.springframework.stereotype.Service;

@Service
public class ResourceSuggestionService {

    public ResourceSuggestion suggestResources(String isoName, long fileSizeMB) {
        isoName = isoName.toLowerCase();
        ResourceSuggestion suggestion = new ResourceSuggestion();

        if (isoName.contains("ubuntu") || isoName.contains("debian")) {
            suggestion.setCpuCores(2);
            suggestion.setRamMB(2048);
            suggestion.setDiskGB(20);
        } else if (isoName.contains("windows") || isoName.contains("win10")) {
            suggestion.setCpuCores(4);
            suggestion.setRamMB(4096);
            suggestion.setDiskGB(60);
        } else if (isoName.contains("kali")) {
            suggestion.setCpuCores(2);
            suggestion.setRamMB(3072);
            suggestion.setDiskGB(30);
        } else {
            // fallback/default
            suggestion.setCpuCores(1);
            suggestion.setRamMB(1024);
            suggestion.setDiskGB(10);
        }

        // Adjust based on ISO size
        if (fileSizeMB > 4000) {
            suggestion.setRamMB(Math.max(suggestion.getRamMB(), 4096));
            suggestion.setDiskGB(Math.max(suggestion.getDiskGB(), 50));
        }

        return suggestion;
    }
}
