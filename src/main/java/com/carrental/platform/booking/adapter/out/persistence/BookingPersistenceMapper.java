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
                .paymentDeadline(booking.paymentDeadline())
                .confirmationDeadline(booking.confirmationDeadline())
                // version géré par Hibernate
                .build();
    }

    /**
     * Recopie l'état du domaine sur une entité existante (mise à jour).
     * id et version ne sont jamais touchés : l'id est immuable, la version est gérée par Hibernate.
     */
    public void updateEntity(BookingEntity entity, Booking booking) {
        entity.setVehicleId(booking.vehicleId());
        entity.setRenterId(booking.renterId());
        entity.setStartDate(booking.startDate());
        entity.setEndDate(booking.endDate());
        entity.setTotalPrice(booking.totalPrice());
        entity.setStatus(booking.status());
        entity.setClientRequestId(booking.clientRequestId());
        entity.setPaymentDeadline(booking.paymentDeadline());
        entity.setConfirmationDeadline(booking.confirmationDeadline());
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
                entity.getClientRequestId(),
                entity.getPaymentDeadline(),
                entity.getConfirmationDeadline()
        );
    }
}