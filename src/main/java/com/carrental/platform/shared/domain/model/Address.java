package com.carrental.platform.shared.domain.model;

public record Address(
        String street,
        String city,
        String postalCode,
        String country,
        double latitude,
        double longitude
) {
    public boolean hasValidCoordinates() {
        return latitude >= -90 && latitude <= 90
                && longitude >= -180 && longitude <= 180;
    }
}