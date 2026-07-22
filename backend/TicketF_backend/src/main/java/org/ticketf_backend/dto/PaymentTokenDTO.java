package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@AllArgsConstructor
public class PaymentTokenDTO {
    private String clientSecret;
}
