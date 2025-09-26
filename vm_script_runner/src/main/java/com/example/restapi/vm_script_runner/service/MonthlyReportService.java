package com.example.restapi.vm_script_runner.service;

import com.example.restapi.vm_script_runner.model.User;
import com.example.restapi.vm_script_runner.model.VMUsageLog;
import com.example.restapi.vm_script_runner.repository.UserRepository;
import com.example.restapi.vm_script_runner.repository.VMUsageLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class MonthlyReportService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VMUsageLogRepository usageLogRepository;

    @Autowired
    private EmailService emailService;


    @Scheduled(cron = "0 0 9 1 * ?")  // 9:00 AM on 1st day of every month
    public void sendMonthlyReports() {
        LocalDateTime startOfMonth = LocalDate.now().minusMonths(1).withDayOfMonth(1).atStartOfDay();
        LocalDateTime endOfMonth = startOfMonth.withDayOfMonth(startOfMonth.toLocalDate().lengthOfMonth()).with(LocalTime.MAX);

        List<User> users = userRepository.findAll();

        for (User user : users) {
            List<VMUsageLog> logs = usageLogRepository.findByUser(user).stream()
                    .filter(log -> log.getStartTime().isAfter(startOfMonth) && log.getStartTime().isBefore(endOfMonth))
                    .toList();

            long totalMinutes = logs.stream().mapToLong(VMUsageLog::getDurationInMinutes).sum();
            long hours = totalMinutes / 60;
            long minutes = totalMinutes % 60;

            String message = "Hi " + user.getUsername() + ",\n\n"
                    + "Here’s your virtual machine usage summary for last month:\n\n"
                    + "🕓 Total time used: " + hours + " hours and " + minutes + " minutes\n"
                    + "📄 Sessions: " + logs.size() + "\n\n"
                    + "Thank you for using our VM platform!\n\n"
                    + "– VM Automation Team";

            if (user.getEmail() != null && !user.getEmail().isBlank()) {
                emailService.send(user.getEmail(), "📊 Your Monthly VM Usage Report", message);
                System.out.println("Sent monthly report to " + user.getUsername());
            }
        }
    }
}

