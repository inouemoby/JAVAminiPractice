package jp.example.dms.entity;

/**
 * Delivery statuses defined by the basic design.
 * Status transition business rules are handled in Service.
 */
public enum DeliveryStatus {

    ACCEPTED,
    PICKED_UP,
    IN_TRANSIT,
    OUT_FOR_DELIVERY,
    DELIVERED,
    FAILED,
    RESCHEDULED
}
