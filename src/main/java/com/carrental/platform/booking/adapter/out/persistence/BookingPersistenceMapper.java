package com.carrental.platform.booking.adapter.out.persistence;

import com.carrental.platform.booking.domain.model.Booking;
import org.springframework.stereotype.Component;

/**
 * Mapper Domaine ↔ Entity JPA.
 */
@Component
public class BookingPersistenceMapper {

    public BookingEntity toEntity(Booking booking) {
        if (booking == null) return null;

        return BookingEntity.builder()
                .id(booking.id())
                .vehicleId(booking.vehicleId())
                .renterId(booking.renterId())
                .startDate(booking.startDate())
                .endDate(booking.endDate())
                .totalPrice(booking.totalPrice())
                .status(booking.status())
                .clientRequestId(booking.clientRequestId())
                // version géré par Hibernate
                .build();
    }

    public Booking toDomain(BookingEntity entity) {
        if (entity == null) return null;

        return new Booking(
                entity.getId(),
                entity.getVehicleId(),
                entity.getRenterId(),
                entity.getStartDate(),
                entity.getEndDate(),
                entity.getTotalPrice(),
                entity.getStatus(),
                entity.getClientRequestId()
        );
    }
}