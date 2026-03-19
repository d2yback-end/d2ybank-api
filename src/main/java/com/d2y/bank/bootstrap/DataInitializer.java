package com.d2y.bank.bootstrap;

import com.d2y.bank.common.enums.AccountType;
import com.d2y.bank.common.enums.CurrencyType;
import com.d2y.bank.features.auth.domain.Role;
import com.d2y.bank.features.auth.repository.RoleRepository;
import com.d2y.bank.features.config.DynamicConfigService;
import com.d2y.bank.features.transactions.transfer.domain.Account;
import com.d2y.bank.features.transactions.transfer.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/**
 * Initializes reference/seed data on application startup.
 *
 * Runs ONCE — all operations are idempotent (check-before-insert).
 * In production, this is typically handled by a migration tool,
 * but for this project we use a code-based approach as requested.
 */
@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final AccountRepository accountRepository;
    private final DynamicConfigService configService;

    @Override
    @Transactional
    public void run(String... args) {
        log.info("═══ DataInitializer: Starting bootstrap data loading ═══");

        initRoles();
        initSystemParameters();
        initGlAccounts();

        log.info("═══ DataInitializer: Bootstrap complete ═══");
    }

    // ── Roles ──────────────────────────────────────────────────

    private void initRoles() {
        Map<String, String> roles = Map.of(
                "CUSTOMER", "Customer / Nasabah",
                "ADMIN", "System Administrator",
                "OPERATOR", "CMS Operator / Bank Staff",
                "SUPERVISOR", "Supervisor / Approver"
        );

        roles.forEach((name, description) -> {
            if (!roleRepository.existsByName(name)) {
                Role role = Role.builder().name(name).description(description).build();
                roleRepository.save(role);
                log.info("  Created role: {}", name);
            }
        });
    }

    // ── System Parameters ──────────────────────────────────────

    private void initSystemParameters() {
        // Transfer limits
        upsertParam("transfer.limit.per.transaction", "50000000", "transfer.limit", "DECIMAL", "Max per single transfer (IDR)");
        upsertParam("transfer.limit.daily", "200000000", "transfer.limit", "DECIMAL", "Max daily cumulative transfer (IDR)");
        upsertParam("transfer.limit.monthly", "1000000000", "transfer.limit", "DECIMAL", "Max monthly cumulative transfer (IDR)");

        // Transfer fees
        upsertParam("transfer.fee.internal", "0", "transfer.fee", "DECIMAL", "Internal transfer fee (IDR)");
        upsertParam("transfer.fee.interbank", "6500", "transfer.fee", "DECIMAL", "Interbank transfer fee (IDR)");
        upsertParam("transfer.fee.bifast", "2500", "transfer.fee", "DECIMAL", "BI-FAST transfer fee (IDR)");

        // Feature toggles
        upsertParam("feature.toggle.transfer.internal", "true", "feature.toggle", "BOOLEAN", "Internal transfer feature on/off");
        upsertParam("feature.toggle.transfer.interbank", "true", "feature.toggle", "BOOLEAN", "Interbank transfer feature on/off");
        upsertParam("feature.toggle.qris", "true", "feature.toggle", "BOOLEAN", "QRIS payment feature on/off");
        upsertParam("feature.toggle.ewallet", "true", "feature.toggle", "BOOLEAN", "E-Wallet integration on/off");

        // Auth settings
        upsertParam("auth.max.login.attempts", "5", "auth", "INTEGER", "Max failed login attempts before lock");
        upsertParam("auth.lock.duration.minutes", "30", "auth", "INTEGER", "Account lock duration in minutes");
        upsertParam("auth.access.token.expiry.minutes", "15", "auth", "INTEGER", "Access token TTL in minutes");
        upsertParam("auth.refresh.token.expiry.days", "7", "auth", "INTEGER", "Refresh token TTL in days");

        // OTP settings
        upsertParam("otp.expiry.seconds", "300", "otp", "INTEGER", "OTP validity in seconds");
        upsertParam("otp.max.attempts", "3", "otp", "INTEGER", "Max OTP verification attempts");
        upsertParam("otp.resend.cooldown.seconds", "60", "otp", "INTEGER", "OTP resend cooldown in seconds");

        // GL accounts
        upsertParam("gl.account.transfer.fee.revenue", "GL-REV-001", "gl.account", "STRING", "GL account for transfer fee revenue");

        // App info
        upsertParam("app.support.phone", "021-1500123", "app.info", "STRING", "Customer support phone");
        upsertParam("app.support.email", "support@d2ybank.co.id", "app.info", "STRING", "Customer support email");
        upsertParam("app.min.version.android", "1.0.0", "app.info", "STRING", "Minimum Android app version");
        upsertParam("app.min.version.ios", "1.0.0", "app.info", "STRING", "Minimum iOS app version");
    }

    private void upsertParam(String key, String value, String group, String dataType, String description) {
        try {
            configService.getString(key);
            // Key exists — do not overwrite
        } catch (Exception e) {
            configService.upsert(key, value, group, dataType, description, false);
            log.info("  Created sys_param: {} = {}", key, value);
        }
    }

    // ── GL Accounts ────────────────────────────────────────────

    private void initGlAccounts() {
        if (!accountRepository.existsByAccountNumber("GL-REV-001")) {
            Account glRevenue = Account.builder()
                    .accountNumber("GL-REV-001")
                    .userId(UUID.fromString("00000000-0000-0000-0000-000000000001")) // system user
                    .accountName("Transfer Fee Revenue")
                    .accountType(AccountType.GL_REVENUE)
                    .currency(CurrencyType.IDR)
                    .balance(BigDecimal.ZERO)
                    .holdAmount(BigDecimal.ZERO)
                    .active(true)
                    .frozen(false)
                    .build();
            accountRepository.save(glRevenue);
            log.info("  Created GL account: GL-REV-001 (Transfer Fee Revenue)");
        }
    }
}
