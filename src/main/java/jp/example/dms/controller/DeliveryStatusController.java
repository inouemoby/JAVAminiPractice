package jp.example.dms.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jp.example.dms.dto.request.UpdateStatusRequest;
import jp.example.dms.dto.response.UpdateStatusResponse;
import jp.example.dms.service.DeliveryStatusService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller for delivery status update API.
 * Controller only receives requests, validates basic input, calls Service, and returns responses.
 */
@Validated
@RestController
@RequestMapping("/api/v1/deliveries")
public class DeliveryStatusController {

    private static final Logger LOGGER = LoggerFactory.getLogger(DeliveryStatusController.class);

    private final DeliveryStatusService deliveryStatusService;

    public DeliveryStatusController(DeliveryStatusService deliveryStatusService) {
        this.deliveryStatusService = deliveryStatusService;
    }

    @PutMapping("/{deliveryId}/status")
    public ResponseEntity<UpdateStatusResponse> updateStatus(
            @PathVariable
            @NotBlank
            @Size(min = 12, max = 12)
            @Pattern(regexp = "^[0-9A-Za-z]+$")
            String deliveryId,
            @Valid @RequestBody UpdateStatusRequest request) {
        LOGGER.info("delivery status API start. deliveryId={}, status={}", deliveryId, request.getStatus());
        UpdateStatusResponse response = deliveryStatusService.updateStatus(deliveryId, request);
        LOGGER.info("delivery status API end. deliveryId={}", deliveryId);
        return ResponseEntity.ok(response);
    }
}
