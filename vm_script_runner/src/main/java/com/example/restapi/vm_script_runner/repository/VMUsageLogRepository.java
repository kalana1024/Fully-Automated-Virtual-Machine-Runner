package com.example.restapi.vm_script_runner.repository;

import com.example.restapi.vm_script_runner.model.User;
import com.example.restapi.vm_script_runner.model.VMUsageLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface VMUsageLogRepository extends JpaRepository<VMUsageLog, Long> {

    List<VMUsageLog> findByUser(User user);

    List<VMUsageLog> findByStartTimeBetween(LocalDateTime from, LocalDateTime to);
}
