package com.d2y.bank.scheduling;

import com.d2y.bank.features.auth.domain.User;
import com.d2y.bank.features.auth.domain.UserStatus;
import com.d2y.bank.features.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Unlocks user accounts whose lock period has expired.
 * Runs every 5 minutes.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExpiredSessionCleanupJob {

    private final UserRepository userRepository;

    @Scheduled(fixedDelayString = "300000") // 5 minutes
    @Transactional
    public void unlockExpiredAccounts() {
        MDC.put("traceId", "UNLOCK-" + UUID.randomUUID().toString().substring(0, 8));
        MDC.put("userId", "SYSTEM");

        try {
            Page<User> lockedUsers = userRepository.findByStatus(UserStatus.LOCKED, PageRequest.of(0, 100));

            int unlockedCount = 0;
            for (User user : lockedUsers.getContent()) {
                if (user.getLockedUntil() != null && Instant.now().isAfter(user.getLockedUntil())) {
                    user.unlock();
                    userRepository.save(user);
                    unlockedCount++;
                    log.info("Auto-unlocked user [{}] after lock expiry", user.getUsername());
                }
            }

            if (unlockedCount > 0) {
                log.info("Expired account unlock job: unlocked {} accounts", unlockedCount);
            }
        } catch (Exception e) {
            log.error("Expired account unlock job failed: {}", e.getMessage(), e);
        } finally {
            MDC.clear();
        }
    }
}
