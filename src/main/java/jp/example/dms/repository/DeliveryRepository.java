package jp.example.dms.repository;

import java.util.Optional;
import jp.example.dms.entity.Delivery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * Repository for deliveries table access.
 * Core operations are selectById and updateStatus only.
 */
@Mapper
public interface DeliveryRepository {

    @Select("""
            SELECT delivery_id, status, updated_at, location_lat, location_lng, note
            FROM deliveries
            WHERE delivery_id = #{deliveryId}
            """)
    @Results(id = "deliveryResultMap", value = {
            @Result(column = "delivery_id", property = "deliveryId"),
            @Result(column = "status", property = "status"),
            @Result(column = "updated_at", property = "updatedAt"),
            @Result(column = "location_lat", property = "locationLat"),
            @Result(column = "location_lng", property = "locationLng"),
            @Result(column = "note", property = "note")
    })
    Optional<Delivery> selectById(@Param("deliveryId") String deliveryId);

    @Update("""
            UPDATE deliveries
            SET status = #{status},
                updated_at = #{updatedAt},
                location_lat = #{locationLat},
                location_lng = #{locationLng},
                note = #{note}
            WHERE delivery_id = #{deliveryId}
              AND updated_at = #{currentUpdatedAt}
            """)
    int updateStatus(DeliveryStatusUpdateParam updateParam);
}
