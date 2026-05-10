package jp.example.dms.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jp.example.dms.dto.response.UpdateStatusResponse;
import jp.example.dms.exception.BusinessException;
import jp.example.dms.exception.ErrorCode;
import jp.example.dms.service.DeliveryStatusService;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(DeliveryStatusController.class)
class DeliveryStatusControllerTest {

    private static final String URL = "/api/v1/deliveries/{deliveryId}/status";
    private static final String DELIVERY_ID = "100000000002";
    private static final String UPDATED_AT = "2026-05-09T14:30:00+09:00";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DeliveryStatusService deliveryStatusService;

    @Test
    void updateStatus_正常リクエスト_200を返す() throws Exception {
        when(deliveryStatusService.updateStatus(eq(DELIVERY_ID), any()))
                .thenReturn(new UpdateStatusResponse(DELIVERY_ID, "DELIVERED", UPDATED_AT));

        mockMvc.perform(put(URL, DELIVERY_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(deliveredJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveryId").value(DELIVERY_ID))
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(jsonPath("$.updatedAt").value(UPDATED_AT));
    }

    @Test
    void updateStatus_deliveryIdが12桁でない_400とELG001を返す() throws Exception {
        mockMvc.perform(put(URL, "11111")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pickedUpJson()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("E-LG-001"));
    }

    @Test
    void updateStatus_status未指定_400とELG001を返す() throws Exception {
        mockMvc.perform(put(URL, DELIVERY_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "updatedAt": "2026-05-09T14:30:00+09:00"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("E-LG-001"));
    }

    @Test
    void updateStatus_updatedAt未指定_400とELG001を返す() throws Exception {
        mockMvc.perform(put(URL, DELIVERY_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "PICKED_UP"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("E-LG-001"));
    }

    @Test
    void updateStatus_noteが201文字_400とELG001を返す() throws Exception {
        String note201 = "a".repeat(201);
        mockMvc.perform(put(URL, DELIVERY_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "PICKED_UP",
                                  "updatedAt": "2026-05-09T14:30:00+09:00",
                                  "note": "%s"
                                }
                                """.formatted(note201)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("E-LG-001"));
    }

    @Test
    void updateStatus_status遷移不正_400とELG002を返す() throws Exception {
        when(deliveryStatusService.updateStatus(eq(DELIVERY_ID), any()))
                .thenThrow(new BusinessException(ErrorCode.INVALID_STATUS_TRANSITION));

        mockMvc.perform(put(URL, DELIVERY_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(deliveredJson()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("E-LG-002"));
    }

    @Test
    void updateStatus_deliveryId未存在_404とELG404を返す() throws Exception {
        when(deliveryStatusService.updateStatus(eq(DELIVERY_ID), any()))
                .thenThrow(new BusinessException(ErrorCode.DELIVERY_NOT_FOUND));

        mockMvc.perform(put(URL, DELIVERY_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pickedUpJson()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("E-LG-404"));
    }

    @Test
    void updateStatus_楽観ロック競合_409とELG409を返す() throws Exception {
        when(deliveryStatusService.updateStatus(eq(DELIVERY_ID), any()))
                .thenThrow(new BusinessException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT));

        mockMvc.perform(put(URL, DELIVERY_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pickedUpJson()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("E-LG-409"));
    }

    @Test
    void updateStatus_deliveryIdが半角英数字以外_400とELG001を返す() throws Exception {
        mockMvc.perform(put(URL, "!!!!!!!!!!!!")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pickedUpJson()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("E-LG-001"));
    }

    @Test
    void updateStatus_業務エラー_WARNログにerrorCodeとdeliveryIdが出力される() throws Exception {
        Logger handlerLogger = (Logger) LoggerFactory.getLogger("jp.example.dms.exception.GlobalExceptionHandler");
        ListAppender<ILoggingEvent> listAppender = new ListAppender<>();
        listAppender.start();
        handlerLogger.addAppender(listAppender);
        try {
            when(deliveryStatusService.updateStatus(eq(DELIVERY_ID), any()))
                    .thenThrow(new BusinessException(ErrorCode.INVALID_STATUS_TRANSITION));

            mockMvc.perform(put(URL, DELIVERY_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(deliveredJson()))
                    .andExpect(status().isBadRequest());

            List<ILoggingEvent> warnLogs = listAppender.list.stream()
                    .filter(e -> e.getLevel() == Level.WARN)
                    .toList();
            assertThat(warnLogs).anyMatch(e ->
                    e.getFormattedMessage().contains("E-LG-002")
                            && e.getFormattedMessage().contains(DELIVERY_ID));
        } finally {
            handlerLogger.detachAppender(listAppender);
        }
    }

    @Test
    void updateStatus_JSON形式不正_400とELG001を返す() throws Exception {
        mockMvc.perform(put(URL, DELIVERY_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("E-LG-001"));
    }

    private String deliveredJson() {
        return """
                {
                  "status": "DELIVERED",
                  "updatedAt": "2026-05-09T14:30:00+09:00",
                  "location": {
                    "lat": 35.681236,
                    "lng": 139.767125
                  },
                  "note": "ok"
                }
                """;
    }

    private String pickedUpJson() {
        return """
                {
                  "status": "PICKED_UP",
                  "updatedAt": "2026-05-09T14:30:00+09:00"
                }
                """;
    }
}
