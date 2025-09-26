package com.example.restapi.vm_script_runner.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "vm_usage_logs")
public class VMUsageLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String vmName;

    private LocalDateTime startTime;
    private LocalDateTime endTime;

    private long durationInMinutes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;


    public Long getId() { return id; }
    public String getVmName() { return vmName; }
    public void setVmName(String vmName) { this.vmName = vmName; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public long getDurationInMinutes() { return durationInMinutes; }
    public void setDurationInMinutes(long durationInMinutes) { this.durationInMinutes = durationInMinutes; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
}
