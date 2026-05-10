package jp.example.dms.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import jp.example.dms.entity.Delivery;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

@MybatisTest
@Sql(scripts = {"/schema.sql", "/data.sql"})
class DeliveryRepositoryTest {

    @Autowired
    private DeliveryRepository deliveryRepository;

    @Test
    void selectById_deliveryIdが存在する_Deliveryを返す() {
        Optional<Delivery> actual = deliveryRepository.selectById("100000000001");

        assertThat(actual).isPresent();
        assertThat(actual.get().getDeliveryId()).isEqualTo("100000000001");
        assertThat(actual.get().getStatus()).isEqualTo("ACCEPTED");
    }

    @Test
    void selectById_deliveryIdが存在しない_空を返す() {
        Optional<Delivery> actual = deliveryRepository.selectById("999999999999");

        assertThat(actual).isEmpty();
    }

    @Test
    void updateStatus_updatedAtが一致する_1件更新する() {
        DeliveryStatusUpdateParam param = pickedUpParam(LocalDateTime.of(2026, 5, 9, 9, 0, 0));

        int actual = deliveryRepository.updateStatus(param);

        assertThat(actual).isEqualTo(1);
        Optional<Delivery> updated = deliveryRepository.selectById("100000000001");
        assertThat(updated).isPresent();
        assertThat(updated.get().getStatus()).isEqualTo("PICKED_UP");
        assertThat(updated.get().getUpdatedAt()).isEqualTo(LocalDateTime.of(2026, 5, 9, 14, 30, 0));
        assertThat(updated.get().getNote()).isEqualTo("note");
    }

    @Test
    void updateStatus_updatedAtが一致しない_0件更新する() {
        DeliveryStatusUpdateParam param = pickedUpParam(LocalDateTime.of(2026, 5, 9, 8, 0, 0));

        int actual = deliveryRepository.updateStatus(param);

        assertThat(actual).isZero();
        Optional<Delivery> notUpdated = deliveryRepository.selectById("100000000001");
        assertThat(notUpdated).isPresent();
        assertThat(notUpdated.get().getStatus()).isEqualTo("ACCEPTED");
    }

    @Test
    void updateStatus_DELIVEREDの場合_位置情報も更新する() {
        DeliveryStatusUpdateParam param = deliveredParam(LocalDateTime.of(2026, 5, 9, 10, 0, 0));

        int actual = deliveryRepository.updateStatus(param);

        assertThat(actual).isEqualTo(1);
        Optional<Delivery> updated = deliveryRepository.selectById("100000000002");
        assertThat(updated).isPresent();
        assertThat(updated.get().getStatus()).isEqualTo("DELIVERED");
        assertThat(updated.get().getLocationLat()).isEqualByComparingTo(new BigDecimal("35.681236"));
        assertThat(updated.get().getLocationLng()).isEqualByComparingTo(new BigDecimal("139.767125"));
    }

    private DeliveryStatusUpdateParam pickedUpParam(LocalDateTime currentUpdatedAt) {
        DeliveryStatusUpdateParam param = new DeliveryStatusUpdateParam();
        param.setDeliveryId("100000000001");
        param.setStatus("PICKED_UP");
        param.setUpdatedAt(LocalDateTime.of(2026, 5, 9, 14, 30, 0));
        param.setNote("note");
        param.setCurrentUpdatedAt(currentUpdatedAt);
        return param;
    }

    private DeliveryStatusUpdateParam deliveredParam(LocalDateTime currentUpdatedAt) {
        DeliveryStatusUpdateParam param = new DeliveryStatusUpdateParam();
        param.setDeliveryId("100000000002");
        param.setStatus("DELIVERED");
        param.setUpdatedAt(LocalDateTime.of(2026, 5, 9, 14, 30, 0));
        param.setLocationLat(new BigDecimal("35.681236"));
        param.setLocationLng(new BigDecimal("139.767125"));
        param.setNote("本人受取");
        param.setCurrentUpdatedAt(currentUpdatedAt);
        return param;
    }
}
