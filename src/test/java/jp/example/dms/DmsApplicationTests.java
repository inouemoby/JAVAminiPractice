package jp.example.dms;

import jp.example.dms.repository.DeliveryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

@SpringBootTest
class DmsApplicationTests {

    @MockBean
    private DeliveryRepository deliveryRepository;

    @Test
    void contextLoads_最小構成_SpringContextが起動する() {
        // Spring context startup test only.
    }
}
