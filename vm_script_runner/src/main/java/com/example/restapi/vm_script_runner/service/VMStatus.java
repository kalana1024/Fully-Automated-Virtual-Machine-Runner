package com.example.restapi.vm_script_runner.service;

import lombok.Data;

@Data
public class VMStatus {
    private String name;
    private String status;
    private String rdpAddress; // rdp://ip:port
    private String username;
    private String password;
}
