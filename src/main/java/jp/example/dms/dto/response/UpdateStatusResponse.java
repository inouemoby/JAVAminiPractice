package jp.example.dms.dto.response;

/**
 * Normal response DTO for the delivery status update API.
 */
public record UpdateStatusResponse(String deliveryId, String status, String updatedAt) {
}
