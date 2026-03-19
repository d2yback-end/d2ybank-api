package com.d2y.bank.features.config;

import com.d2y.bank.common.constants.AppConstants;
import com.d2y.bank.common.response.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * CMS endpoint for managing system parameters.
 * Only accessible by ADMIN role.
 */
@RestController
@RequestMapping(AppConstants.API_V1_CMS + "/config")
@RequiredArgsConstructor
public class SystemParameterController {

    private final DynamicConfigService configService;

    @GetMapping("/params/{key}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<String>> getParam(@PathVariable String key) {
        return ResponseEntity.ok(ApiResponse.ok(configService.getString(key)));
    }

    @GetMapping("/params/group/{group}")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ResponseEntity<ApiResponse<Map<String, String>>> getGroup(@PathVariable String group) {
        return ResponseEntity.ok(ApiResponse.ok(configService.getByGroup(group)));
    }

    @PostMapping("/params")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> upsertParam(@Valid @RequestBody UpsertParamRequest request) {
        configService.upsert(
                request.getKey(),
                request.getValue(),
                request.getGroup(),
                request.getDataType(),
                request.getDescription(),
                request.isSensitive()
        );
        return ResponseEntity.ok(ApiResponse.ok());
    }

    @DeleteMapping("/params/{key}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deactivateParam(@PathVariable String key) {
        configService.deactivate(key);
        return ResponseEntity.ok(ApiResponse.ok());
    }

    @Data
    public static class UpsertParamRequest {
        @NotBlank(message = "Parameter key is required")
        private String key;

        @NotBlank(message = "Parameter value is required")
        private String value;

        private String group;

        @NotBlank(message = "Data type is required (STRING, INTEGER, DECIMAL, BOOLEAN, JSON)")
        private String dataType;

        private String description;
        private boolean sensitive;
    }
}
