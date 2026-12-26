package com.smartsales.service;

import com.smartsales.entity.User;
import com.smartsales.repository.UserRepository;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class CustomerAccountStatusScheduler {

    private final UserRepository userRepository;

    public CustomerAccountStatusScheduler(
            UserRepository userRepository
    ) {

        this.userRepository =
                userRepository;
    }

    @Scheduled(fixedDelay = 900000)
    @Transactional
    public void updateInactiveCustomers() {

        LocalDateTime now =
                LocalDateTime.now();

        LocalDateTime sevenDaysAgo =
                now.minusDays(7);

        List<User> customers =
                userRepository
                        .findByRole_NameIgnoreCase(
                                "CUSTOMER"
                        );

        for (User user : customers) {

            if (
                    user.getStatus()
                            == User.Status.LOCKED
            ) {

                continue;
            }

            LocalDateTime lastActivity =
                    user.getLastLoginAt();

            if (lastActivity == null) {

                lastActivity =
                        user.getCreatedAt();
            }

            if (lastActivity == null) {

                continue;
            }

            if (
                    lastActivity
                            .isBefore(
                                    sevenDaysAgo
                            )
            ) {

                if (
                        user.getStatus()
                                == User.Status.ACTIVE
                ) {

                    user.setStatus(
                            User.Status.INACTIVE
                    );

                    userRepository.save(user);
                }
            }
        }
    }
}