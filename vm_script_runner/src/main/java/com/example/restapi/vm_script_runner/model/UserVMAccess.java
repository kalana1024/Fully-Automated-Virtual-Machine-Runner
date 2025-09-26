package com.example.restapi.vm_script_runner.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_vm_access")
public class UserVMAccess {

    private LocalDateTime startTime;
    private LocalDateTime endTime;



    @Column(name = "latest_snapshot_name")
    private String latestSnapshotName;

    public String getLatestSnapshotName() {
        return latestSnapshotName;
    }

    public void setLatestSnapshotName(String latestSnapshotName) {
        this.latestSnapshotName = latestSnapshotName;
    }


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String vmName;



    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getVmName() {
        return vmName;
    }

    public void setVmName(String vmName) {
        this.vmName = vmName;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }
}
