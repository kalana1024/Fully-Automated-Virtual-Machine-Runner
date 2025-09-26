package com.example.restapi.vm_script_runner.service;


import com.example.restapi.vm_script_runner.model.User;
import com.example.restapi.vm_script_runner.model.UserVMAccess;
import com.example.restapi.vm_script_runner.repository.UserVMAccessRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class VMManagerService {

    private final Map<String, VMStatus> vmStatusMap = new ConcurrentHashMap<>();

    @Autowired
    private UserVMAccessRepository accessRepo; // ✅ Inject the repository here

    public VMStatus getVMStatus(String vmName) {
        return vmStatusMap.get(vmName);
    }

    public void setVMStatus(String vmName, VMStatus status) {
        vmStatusMap.put(vmName, status);
    }



    public boolean isRunning(String vmName) {
        try {
            ProcessBuilder builder = new ProcessBuilder("VBoxManage", "showvminfo", vmName, "--machinereadable");
            Process process = builder.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("VMState=") && line.contains("running")) {
                    return true;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean createVMFromISO(String vmName, String isoPath, String username, User user) {
        try {
            // Create VM
            new ProcessBuilder("VBoxManage", "createvm", "--name", vmName, "--register").start().waitFor();
            new ProcessBuilder("VBoxManage", "modifyvm", vmName, "--memory", "2048", "--cpus", "2", "--ostype", "Linux", "--nic1", "nat").start().waitFor();

            // Storage setup
            new ProcessBuilder("VBoxManage", "createhd", "--filename", vmName + ".vdi", "--size", "20000").start().waitFor();
            new ProcessBuilder("VBoxManage", "storagectl", vmName, "--name", "SATA Controller", "--add", "sata", "--controller", "IntelAHCI").start().waitFor();
            new ProcessBuilder("VBoxManage", "storageattach", vmName, "--storagectl", "SATA Controller", "--port", "0", "--device", "0", "--type", "hdd", "--medium", vmName + ".vdi").start().waitFor();
            new ProcessBuilder("VBoxManage", "storageattach", vmName, "--storagectl", "SATA Controller", "--port", "1", "--device", "0", "--type", "dvddrive", "--medium", isoPath).start().waitFor();

            // Start VM
            new ProcessBuilder("VBoxManage", "startvm", vmName, "--type", "headless").start().waitFor();

            // Save access record
            UserVMAccess access = new UserVMAccess();
            access.setUser(user);
            access.setVmName(vmName);
            access.setStartTime(LocalDateTime.now());
            access.setEndTime(LocalDateTime.now().plusMinutes(30));
            accessRepo.save(access);

            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
