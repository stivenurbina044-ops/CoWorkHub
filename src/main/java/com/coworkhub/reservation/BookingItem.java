package com.coworkhub.reservation;

import java.math.BigDecimal;

import com.coworkhub.catalog.AdditionalService;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "booking_items", uniqueConstraints =
        @UniqueConstraint(name = "uk_reservation_service", columnNames = {"booking_id", "service_id"}))
public class BookingItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Reservation reservation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private AdditionalService service;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal appliedUnitPrice;


    protected BookingItem() {
    }

    BookingItem(Reservation reservation, AdditionalService service, int quantity) {
        this.reservation = reservation;
        this.service = service;
        this.quantity = quantity;
        this.appliedUnitPrice = service.getUnitPrice();
    }

    Long serviceId() {
        return service.getId();
    }

    BigDecimal cost() {
        return appliedUnitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    BookingService.ServiceLine view() {
        return new BookingService.ServiceLine(serviceId(), quantity, appliedUnitPrice, cost());
    }
}
