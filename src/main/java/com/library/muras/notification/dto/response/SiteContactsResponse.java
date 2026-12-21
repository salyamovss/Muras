package com.library.muras.notification.dto.response;

// email - и адрес на сайте, и почта, куда приходят обращения
public record SiteContactsResponse(String email, String phone, Address address) {

    public record Address(String ky, String ru, String en) {
    }
}
