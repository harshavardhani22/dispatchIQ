package com.dispatchiq;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "shipments", uniqueConstraints = @UniqueConstraint(columnNames = "tracking_number"))
public class Shipment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "tracking_number", nullable = false, unique = true)
    private String trackingNumber;
    @Column(nullable = false) private String origin;
    @Column(nullable = false) private String destination;
    @Column(name = "customer_name", nullable = false) private String customerName;
    private String carrier;
    @Column(name = "expected_delivery", nullable = false) private LocalDate expectedDelivery;
    @Column(nullable = false) private String status;
    @Column(nullable = false) private LocalDate createdDate;

    public Shipment() {}
    public Shipment(String trackingNumber, String origin, String destination, String customerName, String carrier, LocalDate expectedDelivery, String status) {
        this.trackingNumber=trackingNumber; this.origin=origin; this.destination=destination; this.customerName=customerName;
        this.carrier=carrier; this.expectedDelivery=expectedDelivery; this.status=status; this.createdDate=LocalDate.now();
    }
    @PrePersist void onCreate() { if (createdDate == null) createdDate = LocalDate.now(); if (status == null || status.isBlank()) status = "IN_TRANSIT"; }
    public Long getId(){return id;} public String getTrackingNumber(){return trackingNumber;} public void setTrackingNumber(String v){trackingNumber=v;}
    public String getOrigin(){return origin;} public void setOrigin(String v){origin=v;}
    public String getDestination(){return destination;} public void setDestination(String v){destination=v;}
    public String getCustomerName(){return customerName;} public void setCustomerName(String v){customerName=v;}
    public String getCarrier(){return carrier;} public void setCarrier(String v){carrier=v;}
    public LocalDate getExpectedDelivery(){return expectedDelivery;} public void setExpectedDelivery(LocalDate v){expectedDelivery=v;}
    public String getStatus(){return status;} public void setStatus(String v){status=v;}
    public LocalDate getCreatedDate(){return createdDate;}
}
