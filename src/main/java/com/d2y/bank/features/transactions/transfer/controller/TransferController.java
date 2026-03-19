package com.d2y.bank.features.transactions.transfer.controller;

import com.d2y.bank.common.constants.AppConstants;
import com.d2y.bank.common.response.ApiResponse;
import com.d2y.bank.features.transactions.transfer.dto.TransferDto;
import com.d2y.bank.features.transactions.transfer.service.TransferService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Transfer Controller — Client App API.
 *
 * All endpoints require ROLE_CUSTOMER authentication.
 *
 *   POST /api/v1/client/transfer/inquiry   → Pre-validate transfer (no side effects)
 *   POST /api/v1/client/transfer/execute   → Execute the transfer
 *   GET  /api/v1/client/transfer/account   → Account balance inquiry
 */
@RestController
@RequestMapping(AppConstants.API_V1_CLIENT + "/transfer")
@RequiredArgsConstructor
public class TransferController {

    private final TransferService transferService;

    /**
     * Transfer Inquiry — validates eligibility, calculates fees,
     * checks limits and balance WITHOUT executing any changes.
     * Used by the client app to show the confirmation screen.
     */
    @PostMapping("/inquiry")
    public ResponseEntity<ApiResponse<TransferDto.TransferInquiryResponse>> inquireTransfer(
            @Valid @RequestBody TransferDto.TransferRequest request,
            Authentication authentication) {

        String userId = authentication.getName();
        TransferDto.TransferInquiryResponse response = transferService.inquireTransfer(request, userId);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    /**
     * Execute Transfer — the actual fund movement.
     * This is the critical path with double-entry bookkeeping.
     */
    @PostMapping("/execute")
    public ResponseEntity<ApiResponse<TransferDto.TransferResponse>> executeTransfer(
            @Valid @RequestBody TransferDto.TransferRequest request,
            Authentication authentication) {

        String userId = authentication.getName();
        TransferDto.TransferResponse response = transferService.executeTransfer(request, userId);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    /**
     * Account Balance Inquiry — returns available balance.
     */
    @GetMapping("/account/{accountNumber}")
    public ResponseEntity<ApiResponse<TransferDto.AccountInquiryResponse>> inquireAccount(
            @PathVariable String accountNumber,
            Authentication authentication) {

        String userId = authentication.getName();
        TransferDto.AccountInquiryResponse response = transferService.inquireAccount(accountNumber, userId);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }
}
