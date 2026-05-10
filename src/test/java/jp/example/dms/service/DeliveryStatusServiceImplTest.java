package jp.example.dms.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jp.example.dms.dto.request.LocationDto;
import jp.example.dms.dto.request.UpdateStatusRequest;
import jp.example.dms.dto.response.UpdateStatusResponse;
import jp.example.dms.entity.Delivery;
import jp.example.dms.exception.BusinessException;
import jp.example.dms.exception.ErrorCode;
import jp.example.dms.repository.DeliveryRepository;
import jp.example.dms.repository.DeliveryStatusUpdateParam;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;

@ExtendWith(MockitoExtension.class)
class DeliveryStatusServiceImplTest {

    private static final String DELIVERY_ID = "100000000002";
    private static final String UPDATED_AT = "2026-05-09T14:30:00+09:00";
    private static final LocalDateTime CURRENT_UPDATED_AT = LocalDateTime.of(2026, 5, 9, 10, 0, 0);

    @Mock
    private DeliveryRepository deliveryRepository;

    private DeliveryStatusServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DeliveryStatusServiceImpl(deliveryRepository);
    }

    @Test
    void updateStatus_OUT_FOR_DELIVERYからDELIVERED_正常レスポンスを返す() {
        UpdateStatusRequest request = deliveredRequest();
        when(deliveryRepository.selectById(DELIVERY_ID)).thenReturn(Optional.of(delivery("OUT_FOR_DELIVERY")));
        when(deliveryRepository.updateStatus(any(DeliveryStatusUpdateParam.class))).thenReturn(1);

        UpdateStatusResponse response = service.updateStatus(DELIVERY_ID, request);

        assertThat(response.deliveryId()).isEqualTo(DELIVERY_ID);
        assertThat(response.status()).isEqualTo("DELIVERED");
        assertThat(response.updatedAt()).isEqualTo(UPDATED_AT);
    }

    @Test
    void updateStatus_正常系_開始終了のINFOログが出力される() {
        Logger serviceLogger = (Logger) LoggerFactory.getLogger(DeliveryStatusServiceImpl.class);
        ListAppender<ILoggingEvent> listAppender = new ListAppender<>();
        listAppender.start();
        serviceLogger.addAppender(listAppender);
        try {
            UpdateStatusRequest request = deliveredRequest();
            when(deliveryRepository.selectById(DELIVERY_ID)).thenReturn(Optional.of(delivery("OUT_FOR_DELIVERY")));
            when(deliveryRepository.updateStatus(any(DeliveryStatusUpdateParam.class))).thenReturn(1);

            service.updateStatus(DELIVERY_ID, request);

            List<ILoggingEvent> infoLogs = listAppender.list.stream()
                    .filter(e -> e.getLevel() == Level.INFO)
                    .toList();
            assertThat(infoLogs).anyMatch(e ->
                    e.getFormattedMessage().contains("delivery status update start. deliveryId=" + DELIVERY_ID));
            assertThat(infoLogs).anyMatch(e ->
                    e.getFormattedMessage().contains("delivery status update end. deliveryId=" + DELIVERY_ID));
        } finally {
            serviceLogger.detachAppender(listAppender);
        }
    }

    @Test
    void updateStatus_statusが許可値外_BusinessExceptionが発生する() {
        UpdateStatusRequest request = request("UNKNOWN", UPDATED_AT, null, null);

        assertThatThrownBy(() -> service.updateStatus(DELIVERY_ID, request))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_ERROR));
    }

    @Test
    void updateStatus_updatedAtがISO8601でない_BusinessExceptionが発生する() {
        UpdateStatusRequest request = request("PICKED_UP", "2026/05/09 14:30:00", null, null);

        assertThatThrownBy(() -> service.updateStatus(DELIVERY_ID, request))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_ERROR));
    }

    @Test
    void updateStatus_DELIVEREDでlocationなし_BusinessExceptionが発生する() {
        UpdateStatusRequest request = request("DELIVERED", UPDATED_AT, null, null);

        assertThatThrownBy(() -> service.updateStatus(DELIVERY_ID, request))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_ERROR));
    }

    @Test
    void updateStatus_deliveryIdが存在しない_BusinessExceptionが発生する() {
        UpdateStatusRequest request = request("PICKED_UP", UPDATED_AT, null, null);
        when(deliveryRepository.selectById(DELIVERY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateStatus(DELIVERY_ID, request))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.DELIVERY_NOT_FOUND));
    }

    @Test
    void updateStatus_ACCEPTEDからDELIVERED_BusinessExceptionが発生する() {
        UpdateStatusRequest request = deliveredRequest();
        when(deliveryRepository.selectById(DELIVERY_ID)).thenReturn(Optional.of(delivery("ACCEPTED")));

        assertThatThrownBy(() -> service.updateStatus(DELIVERY_ID, request))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION));
    }

    @Test
    void updateStatus_DELIVEREDからOUT_FOR_DELIVERY_BusinessExceptionが発生する() {
        UpdateStatusRequest request = request("OUT_FOR_DELIVERY", UPDATED_AT, null, null);
        when(deliveryRepository.selectById(DELIVERY_ID)).thenReturn(Optional.of(delivery("DELIVERED")));

        assertThatThrownBy(() -> service.updateStatus(DELIVERY_ID, request))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION));
    }

    @Test
    void updateStatus_updateStatusが0件_BusinessExceptionが発生する() {
        UpdateStatusRequest request = request("PICKED_UP", UPDATED_AT, null, null);
        when(deliveryRepository.selectById(DELIVERY_ID)).thenReturn(Optional.of(delivery("ACCEPTED")));
        when(deliveryRepository.updateStatus(any(DeliveryStatusUpdateParam.class))).thenReturn(0);

        assertThatThrownBy(() -> service.updateStatus(DELIVERY_ID, request))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.OPTIMISTIC_LOCK_CONFLICT));
    }

    @Test
    void updateStatus_正常系_updateStatusに楽観ロック条件を渡す() {
        UpdateStatusRequest request = request("PICKED_UP", UPDATED_AT, null, "note");
        when(deliveryRepository.selectById(DELIVERY_ID)).thenReturn(Optional.of(delivery("ACCEPTED")));
        when(deliveryRepository.updateStatus(any(DeliveryStatusUpdateParam.class))).thenReturn(1);

        service.updateStatus(DELIVERY_ID, request);

        ArgumentCaptor<DeliveryStatusUpdateParam> captor = ArgumentCaptor.forClass(DeliveryStatusUpdateParam.class);
        verify(deliveryRepository).updateStatus(captor.capture());
        assertThat(captor.getValue().getDeliveryId()).isEqualTo(DELIVERY_ID);
        assertThat(captor.getValue().getStatus()).isEqualTo("PICKED_UP");
        assertThat(captor.getValue().getCurrentUpdatedAt()).isEqualTo(CURRENT_UPDATED_AT);
        assertThat(captor.getValue().getNote()).isEqualTo("note");
    }

    private UpdateStatusRequest deliveredRequest() {
        LocationDto location = new LocationDto();
        location.setLat(new BigDecimal("35.681236"));
        location.setLng(new BigDecimal("139.767125"));
        return request("DELIVERED", UPDATED_AT, location, null);
    }

    private UpdateStatusRequest request(String status, String updatedAt, LocationDto location, String note) {
        UpdateStatusRequest request = new UpdateStatusRequest();
        request.setStatus(status);
        request.setUpdatedAt(updatedAt);
        request.setLocation(location);
        request.setNote(note);
        return request;
    }

    @Test
    void updateStatus_ACCEPTEDからPICKED_UP_正常レスポンスを返す() {
        UpdateStatusRequest request = request("PICKED_UP", UPDATED_AT, null, null);
        when(deliveryRepository.selectById(DELIVERY_ID)).thenReturn(Optional.of(delivery("ACCEPTED")));
        when(deliveryRepository.updateStatus(any(DeliveryStatusUpdateParam.class))).thenReturn(1);

        UpdateStatusResponse response = service.updateStatus(DELIVERY_ID, request);

        assertThat(response.status()).isEqualTo("PICKED_UP");
    }

    @Test
    void updateStatus_PICKED_UPからIN_TRANSIT_正常レスポンスを返す() {
        UpdateStatusRequest request = request("IN_TRANSIT", UPDATED_AT, null, null);
        when(deliveryRepository.selectById(DELIVERY_ID)).thenReturn(Optional.of(delivery("PICKED_UP")));
        when(deliveryRepository.updateStatus(any(DeliveryStatusUpdateParam.class))).thenReturn(1);

        UpdateStatusResponse response = service.updateStatus(DELIVERY_ID, request);

        assertThat(response.status()).isEqualTo("IN_TRANSIT");
    }

    @Test
    void updateStatus_IN_TRANSITからOUT_FOR_DELIVERY_正常レスポンスを返す() {
        UpdateStatusRequest request = request("OUT_FOR_DELIVERY", UPDATED_AT, null, null);
        when(deliveryRepository.selectById(DELIVERY_ID)).thenReturn(Optional.of(delivery("IN_TRANSIT")));
        when(deliveryRepository.updateStatus(any(DeliveryStatusUpdateParam.class))).thenReturn(1);

        UpdateStatusResponse response = service.updateStatus(DELIVERY_ID, request);

        assertThat(response.status()).isEqualTo("OUT_FOR_DELIVERY");
    }

    @Test
    void updateStatus_OUT_FOR_DELIVERYからFAILED_正常レスポンスを返す() {
        UpdateStatusRequest request = request("FAILED", UPDATED_AT, null, null);
        when(deliveryRepository.selectById(DELIVERY_ID)).thenReturn(Optional.of(delivery("OUT_FOR_DELIVERY")));
        when(deliveryRepository.updateStatus(any(DeliveryStatusUpdateParam.class))).thenReturn(1);

        UpdateStatusResponse response = service.updateStatus(DELIVERY_ID, request);

        assertThat(response.status()).isEqualTo("FAILED");
    }

    @Test
    void updateStatus_FAILEDからRESCHEDULED_正常レスポンスを返す() {
        UpdateStatusRequest request = request("RESCHEDULED", UPDATED_AT, null, null);
        when(deliveryRepository.selectById(DELIVERY_ID)).thenReturn(Optional.of(delivery("FAILED")));
        when(deliveryRepository.updateStatus(any(DeliveryStatusUpdateParam.class))).thenReturn(1);

        UpdateStatusResponse response = service.updateStatus(DELIVERY_ID, request);

        assertThat(response.status()).isEqualTo("RESCHEDULED");
    }

    @Test
    void updateStatus_RESCHEDULEDからOUT_FOR_DELIVERY_正常レスポンスを返す() {
        UpdateStatusRequest request = request("OUT_FOR_DELIVERY", UPDATED_AT, null, null);
        when(deliveryRepository.selectById(DELIVERY_ID)).thenReturn(Optional.of(delivery("RESCHEDULED")));
        when(deliveryRepository.updateStatus(any(DeliveryStatusUpdateParam.class))).thenReturn(1);

        UpdateStatusResponse response = service.updateStatus(DELIVERY_ID, request);

        assertThat(response.status()).isEqualTo("OUT_FOR_DELIVERY");
    }

    @Test
    void updateStatus_DELIVEREDでlocationLatのみnull_BusinessExceptionが発生する() {
        LocationDto location = new LocationDto();
        location.setLat(null);
        location.setLng(new BigDecimal("139.767125"));
        UpdateStatusRequest request = request("DELIVERED", UPDATED_AT, location, null);

        assertThatThrownBy(() -> service.updateStatus(DELIVERY_ID, request))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_ERROR));
    }

    private Delivery delivery(String status) {
        Delivery delivery = new Delivery();
        delivery.setDeliveryId(DELIVERY_ID);
        delivery.setStatus(status);
        delivery.setUpdatedAt(CURRENT_UPDATED_AT);
        return delivery;
    }
}
