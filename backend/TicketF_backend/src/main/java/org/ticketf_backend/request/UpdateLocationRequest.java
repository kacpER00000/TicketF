package org.ticketf_backend.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateLocationRequest {
    private Long locationId;
    private Long cityId;
    private String street;
    private String name;
    private Boolean imageChanged;
    private String imgId;
    private String imgUrl;
}
