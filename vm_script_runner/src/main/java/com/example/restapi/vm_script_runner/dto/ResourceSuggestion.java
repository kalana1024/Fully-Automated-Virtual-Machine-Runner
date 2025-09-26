package com.example.restapi.vm_script_runner.dto;

import lombok.Data;

@Data
public class ResourceSuggestion {
    private int ramMB;
    private int cpuCores;
    private int diskGB;
}
