package com.example.restapi.vm_script_runner.repository;

import com.example.restapi.vm_script_runner.model.User;
import com.example.restapi.vm_script_runner.model.UserVMAccess;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserVMAccessRepository extends JpaRepository<UserVMAccess, Long> {

    List<UserVMAccess> findByUser(User user);

    // safer method using user ID directly
    List<UserVMAccess> findByUserId(Long userId);

    List<UserVMAccess> findByVmName(String vmName);


}