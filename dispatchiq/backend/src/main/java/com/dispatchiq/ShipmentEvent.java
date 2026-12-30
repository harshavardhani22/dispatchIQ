package com.dispatchiq;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "shipment_events")
public class ShipmentEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable=false) private Long shipmentId;
    @Column(nullable=false) private String description;
    private String location;
    @Column(nullable=false) private LocalDateTime eventTime;

    public ShipmentEvent() {}
    public ShipmentEvent(Long shipmentId, String description, String location) {
        this.shipmentId=shipmentId; this.description=description; this.location=location; this.eventTime=LocalDateTime.now();
    }
    @PrePersist void prePersist(){if(eventTime==null)eventTime=LocalDateTime.now();}
    public Long getId(){return id;} public Long getShipmentId(){return shipmentId;} public String getDescription(){return description;}
    public String getLocation(){return location;} public LocalDateTime getEventTime(){return eventTime;}
}
