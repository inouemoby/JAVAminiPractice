package jp.example.dms.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.Optional;
import jp.example.dms.entity.Delivery;
import jp.example.dms.repository.DeliveryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = {"/schema.sql", "/data.sql"})
class DeliveryStatusIntegrationTest {

    private static final String URL = "/api/v1/deliveries/{deliveryId}/status";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DeliveryRepository deliveryRepository;

    @Test
    void updateStatus_OUT_FOR_DELIVERYからDELIVERED_DBを更新する() throws Exception {
        mockMvc.perform(put(URL, "100000000002")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "DELIVERED",
                                  "updatedAt": "2026-05-09T14:30:00+09:00",
                                  "location": {
                                    "lat": 35.681236,
                                    "lng": 139.767125
                                  },
                                  "note": "本人受取"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveryId").value("100000000002"))
                .andExpect(jsonPath("$.status").value("DELIVERED"));

        Optional<Delivery> updated = deliveryRepository.selectById("100000000002");
        assertThat(updated).isPresent();
        assertThat(updated.get().getStatus()).isEqualTo("DELIVERED");
        assertThat(updated.get().getLocationLat()).isEqualByComparingTo(new BigDecimal("35.681236"));
        assertThat(updated.get().getLocationLng()).isEqualByComparingTo(new BigDecimal("139.767125"));
        assertThat(updated.get().getNote()).isEqualTo("本人受取");
    }

    @Test
    void updateStatus_note200文字_200を返す() throws Exception {
        String note200 = "a".repeat(200);

        mockMvc.perform(put(URL, "100000000001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "PICKED_UP",
                                  "updatedAt": "2026-05-09T14:30:00+09:00",
                                  "note": "%s"
                                }
                                """.formatted(note200)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveryId").value("100000000001"))
                .andExpect(jsonPath("$.status").value("PICKED_UP"));

        Optional<Delivery> updated = deliveryRepository.selectById("100000000001");
        assertThat(updated).isPresent();
        assertThat(updated.get().getNote()).hasSize(200);
    }

    @Test
    void updateStatus_DELIVEREDでlocationなし_400とELG001を返す() throws Exception {
        mockMvc.perform(put(URL, "100000000002")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "DELIVERED",
                                  "updatedAt": "2026-05-09T14:30:00+09:00"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("E-LG-001"));
    }

    @Test
    void updateStatus_statusが許可値外_400とELG001を返す() throws Exception {
        mockMvc.perform(put(URL, "100000000001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "UNKNOWN",
                                  "updatedAt": "2026-05-09T14:30:00+09:00"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("E-LG-001"));
    }
}
