package jp.example.dms.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Parameter object for updating deliveries.
 * Repository receives only DB access parameters and must not contain business logic.
 */
public class DeliveryStatusUpdateParam {

    private String deliveryId;
    private String status;
    private LocalDateTime updatedAt;
    private BigDecimal locationLat;
    private BigDecimal locationLng;
    private String note;
    private LocalDateTime currentUpdatedAt;

    public String getDeliveryId() {
        return deliveryId;
    }

    public void setDeliveryId(String deliveryId) {
        this.deliveryId = deliveryId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public BigDecimal getLocationLat() {
        return locationLat;
    }

    public void setLocationLat(BigDecimal locationLat) {
        this.locationLat = locationLat;
    }

    public BigDecimal getLocationLng() {
        return locationLng;
    }

    public void setLocationLng(BigDecimal locationLng) {
        this.locationLng = locationLng;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public LocalDateTime getCurrentUpdatedAt() {
        return currentUpdatedAt;
    }

    public void setCurrentUpdatedAt(LocalDateTime currentUpdatedAt) {
        this.currentUpdatedAt = currentUpdatedAt;
    }
}
