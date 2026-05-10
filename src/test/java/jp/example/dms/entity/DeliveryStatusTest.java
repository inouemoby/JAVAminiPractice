package jp.example.dms.entity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DeliveryStatusTest {

    @Test
    void values_設計書の許可ステータスのみ定義されている() {
        assertThat(DeliveryStatus.values())
                .containsExactly(
                        DeliveryStatus.ACCEPTED,
                        DeliveryStatus.PICKED_UP,
                        DeliveryStatus.IN_TRANSIT,
                        DeliveryStatus.OUT_FOR_DELIVERY,
                        DeliveryStatus.DELIVERED,
                        DeliveryStatus.FAILED,
                        DeliveryStatus.RESCHEDULED);
    }
}
