package jp.example.dms.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for the delivery status update API.
 * Business checks such as allowed status and DELIVERED location requirement are handled in Service.
 */
public class UpdateStatusRequest {

    @NotBlank
    @Size(max = 20)
    private String status;

    @NotBlank
    private String updatedAt;

    @Valid
    private LocationDto location;

    @Size(max = 200)
    private String note;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocationDto getLocation() {
        return location;
    }

    public void setLocation(LocationDto location) {
        this.location = location;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
