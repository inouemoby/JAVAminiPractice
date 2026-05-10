package jp.example.dms.service;

import jp.example.dms.dto.request.UpdateStatusRequest;
import jp.example.dms.dto.response.UpdateStatusResponse;

/**
 * Service for delivery status update business processing.
 */
public interface DeliveryStatusService {

    UpdateStatusResponse updateStatus(String deliveryId, UpdateStatusRequest request);
}
