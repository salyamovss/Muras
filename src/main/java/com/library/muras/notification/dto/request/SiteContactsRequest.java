package com.library.muras.notification.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record SiteContactsRequest(
        @Email
        @Size(max = 254)
        String email,

        @Size(max = 50)
        String phone,

        @Valid
        Address address
) {
    public record Address(
            @Size(max = 500) String ky,
            @Size(max = 500) String ru,
            @Size(max = 500) String en
    ) {
    }
}
