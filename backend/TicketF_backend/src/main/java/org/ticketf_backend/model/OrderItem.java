package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name="order_item", schema="ticketf")
@NoArgsConstructor
@Getter
@Setter
public class OrderItem {
    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    @Column(name = "order_item_id")
    private Long orderItemId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    @JsonIgnore
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_sector_id")
    @JsonIgnore
    private EventSector eventSector;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_seat_id")
    @JsonIgnore
    private EventSeat eventSeat;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "purchase_price", nullable = false)
    private BigDecimal purchasePrice;

    public OrderItem(Order order, EventSeat eventSeat, BigDecimal purchasePrice) {
        this.order = order;
        this.eventSeat = eventSeat;
        this.quantity = 1;
        this.purchasePrice = purchasePrice.multiply(BigDecimal.valueOf(quantity));
    }

    public OrderItem(Order order, EventSector eventSector, Integer quantity, BigDecimal purchasePrice) {
        this.order = order;
        this.eventSector = eventSector;
        this.eventSeat = null;
        this.quantity = quantity;
        this.purchasePrice = purchasePrice.multiply(BigDecimal.valueOf(quantity));
    }
}