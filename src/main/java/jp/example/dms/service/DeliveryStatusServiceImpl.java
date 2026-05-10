package jp.example.dms.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import jp.example.dms.dto.request.LocationDto;
import jp.example.dms.dto.request.UpdateStatusRequest;
import jp.example.dms.dto.response.UpdateStatusResponse;
import jp.example.dms.entity.Delivery;
import jp.example.dms.entity.DeliveryStatus;
import jp.example.dms.exception.BusinessException;
import jp.example.dms.exception.ErrorCode;
import jp.example.dms.repository.DeliveryRepository;
import jp.example.dms.repository.DeliveryStatusUpdateParam;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business rules for the delivery status update API.
 */
@Service
public class DeliveryStatusServiceImpl implements DeliveryStatusService {

    private static final Logger LOGGER = LoggerFactory.getLogger(DeliveryStatusServiceImpl.class);
    private static final Map<DeliveryStatus, Set<DeliveryStatus>> ALLOWED_TRANSITIONS = createAllowedTransitions();

    private final DeliveryRepository deliveryRepository;

    public DeliveryStatusServiceImpl(DeliveryRepository deliveryRepository) {
        this.deliveryRepository = deliveryRepository;
    }

    @Override
    @Transactional
    public UpdateStatusResponse updateStatus(String deliveryId, UpdateStatusRequest request) {
        LOGGER.info("delivery status update start. deliveryId={}, status={}", deliveryId, request.getStatus());

        DeliveryStatus requestedStatus = parseStatus(request.getStatus());
        OffsetDateTime requestedUpdatedAt = parseUpdatedAt(request.getUpdatedAt());
        validateDeliveredLocation(requestedStatus, request.getLocation());

        Delivery currentDelivery = deliveryRepository.selectById(deliveryId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DELIVERY_NOT_FOUND));

        DeliveryStatus currentStatus = parseStatus(currentDelivery.getStatus());
        validateTransition(currentStatus, requestedStatus);

        DeliveryStatusUpdateParam updateParam = buildUpdateParam(
                deliveryId,
                requestedStatus,
                requestedUpdatedAt,
                request,
                currentDelivery.getUpdatedAt());
        int updatedCount = deliveryRepository.updateStatus(updateParam);
        if (updatedCount == 0) {
            throw new BusinessException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }

        LOGGER.info("delivery status update end. deliveryId={}", deliveryId);
        return new UpdateStatusResponse(deliveryId, requestedStatus.name(), request.getUpdatedAt());
    }

    private DeliveryStatus parseStatus(String status) {
        try {
            return DeliveryStatus.valueOf(status);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, ErrorCode.VALIDATION_ERROR.getDefaultMessage());
        }
    }

    private OffsetDateTime parseUpdatedAt(String updatedAt) {
        try {
            return OffsetDateTime.parse(updatedAt);
        } catch (DateTimeParseException ex) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, ErrorCode.VALIDATION_ERROR.getDefaultMessage());
        }
    }

    private void validateDeliveredLocation(DeliveryStatus requestedStatus, LocationDto location) {
        if (requestedStatus != DeliveryStatus.DELIVERED) {
            return;
        }
        if (location == null || location.getLat() == null || location.getLng() == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, ErrorCode.VALIDATION_ERROR.getDefaultMessage());
        }
    }

    private void validateTransition(DeliveryStatus currentStatus, DeliveryStatus requestedStatus) {
        Set<DeliveryStatus> allowedNextStatuses = ALLOWED_TRANSITIONS.getOrDefault(currentStatus, Set.of());
        if (!allowedNextStatuses.contains(requestedStatus)) {
            throw new BusinessException(ErrorCode.INVALID_STATUS_TRANSITION);
        }
    }

    private DeliveryStatusUpdateParam buildUpdateParam(
            String deliveryId,
            DeliveryStatus requestedStatus,
            OffsetDateTime requestedUpdatedAt,
            UpdateStatusRequest request,
            LocalDateTime currentUpdatedAt) {
        DeliveryStatusUpdateParam updateParam = new DeliveryStatusUpdateParam();
        LocationDto location = request.getLocation();
        updateParam.setDeliveryId(deliveryId);
        updateParam.setStatus(requestedStatus.name());
        updateParam.setUpdatedAt(requestedUpdatedAt.toLocalDateTime());
        updateParam.setLocationLat(extractLat(location));
        updateParam.setLocationLng(extractLng(location));
        updateParam.setNote(request.getNote());
        updateParam.setCurrentUpdatedAt(currentUpdatedAt);
        return updateParam;
    }

    private BigDecimal extractLat(LocationDto location) {
        return location == null ? null : location.getLat();
    }

    private BigDecimal extractLng(LocationDto location) {
        return location == null ? null : location.getLng();
    }

    private static Map<DeliveryStatus, Set<DeliveryStatus>> createAllowedTransitions() {
        Map<DeliveryStatus, Set<DeliveryStatus>> transitions = new EnumMap<>(DeliveryStatus.class);
        transitions.put(DeliveryStatus.ACCEPTED, EnumSet.of(DeliveryStatus.PICKED_UP));
        transitions.put(DeliveryStatus.PICKED_UP, EnumSet.of(DeliveryStatus.IN_TRANSIT));
        transitions.put(DeliveryStatus.IN_TRANSIT, EnumSet.of(DeliveryStatus.OUT_FOR_DELIVERY));
        transitions.put(DeliveryStatus.OUT_FOR_DELIVERY, EnumSet.of(DeliveryStatus.DELIVERED, DeliveryStatus.FAILED));
        transitions.put(DeliveryStatus.DELIVERED, Set.of());
        transitions.put(DeliveryStatus.FAILED, EnumSet.of(DeliveryStatus.RESCHEDULED));
        transitions.put(DeliveryStatus.RESCHEDULED, EnumSet.of(DeliveryStatus.OUT_FOR_DELIVERY));
        return Map.copyOf(transitions);
    }
}
