package jp.example.dms.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;

/**
 * Location request DTO.
 * lat/lng are required only when requested status is DELIVERED; that conditional rule is checked in Service.
 */
public class LocationDto {

    @DecimalMin(value = "-90")
    @DecimalMax(value = "90")
    private BigDecimal lat;

    @DecimalMin(value = "-180")
    @DecimalMax(value = "180")
    private BigDecimal lng;

    public BigDecimal getLat() {
        return lat;
    }

    public void setLat(BigDecimal lat) {
        this.lat = lat;
    }

    public BigDecimal getLng() {
        return lng;
    }

    public void setLng(BigDecimal lng) {
        this.lng = lng;
    }
}
