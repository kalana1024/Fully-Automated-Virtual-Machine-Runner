package com.example.restapi.vm_script_runner;



import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EntityScan(basePackages = "com.example.restapi.vm_script_runner.model")
@EnableJpaRepositories(basePackages = "com.example.restapi.vm_script_runner.repository")




@EnableScheduling
public class VmScriptRunnerApplication {
    public static void main(String[] args) {
        SpringApplication.run(VmScriptRunnerApplication.class, args);
    }
}