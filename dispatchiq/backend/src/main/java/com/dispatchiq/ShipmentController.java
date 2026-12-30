package com.dispatchiq;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class ShipmentController {
    private final ShipmentRepository shipments;
    private final ShipmentEventRepository events;

    public ShipmentController(ShipmentRepository shipments, ShipmentEventRepository events) {
        this.shipments=shipments; this.events=events;
    }

    record CreateShipment(@NotBlank String trackingNumber, @NotBlank String origin, @NotBlank String destination,
                          @NotBlank String customerName, String carrier, @NotNull LocalDate expectedDelivery, String status) {}
    record StatusUpdate(@NotBlank String status, String note) {}
    record EventCreate(@NotBlank String description, String location) {}

    @GetMapping("/shipments")
    public List<Shipment> all() {
        return shipments.findAll().stream().sorted(Comparator.comparing(Shipment::getId).reversed()).collect(Collectors.toList());
    }

    @GetMapping("/shipments/{id}")
    public Shipment one(@PathVariable Long id) { return getShipment(id); }

    @PostMapping("/shipments")
    @ResponseStatus(HttpStatus.CREATED)
    public Shipment create(@Valid @RequestBody CreateShipment body) {
        if (shipments.findByTrackingNumber(body.trackingNumber()).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Tracking number already exists");
        String status = normalizeStatus(body.status());
        Shipment s = shipments.save(new Shipment(body.trackingNumber().trim(), body.origin().trim(), body.destination().trim(),
                body.customerName().trim(), body.carrier(), body.expectedDelivery(), status));
        events.save(new ShipmentEvent(s.getId(), "Shipment created · " + status, s.getOrigin()));
        return s;
    }

    @PatchMapping("/shipments/{id}/status")
    public Shipment updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdate body) {
        Shipment s=getShipment(id);
        String status=normalizeStatus(body.status());
        s.setStatus(status);
        Shipment saved=shipments.save(s);
        String note=(body.note()==null || body.note().isBlank()) ? "Status updated to " + status : body.note().trim();
        events.save(new ShipmentEvent(id, note, s.getDestination()));
        return saved;
    }

    @GetMapping("/shipments/{id}/events")
    public List<ShipmentEvent> shipmentEvents(@PathVariable Long id) {
        getShipment(id);
        return events.findByShipmentIdOrderByEventTimeDesc(id);
    }

    @PostMapping("/shipments/{id}/events")
    @ResponseStatus(HttpStatus.CREATED)
    public ShipmentEvent addEvent(@PathVariable Long id, @Valid @RequestBody EventCreate body) {
        Shipment s=getShipment(id);
        return events.save(new ShipmentEvent(id, body.description().trim(), body.location()==null?s.getDestination():body.location()));
    }

    @GetMapping("/exceptions")
    public List<Shipment> exceptions() {
        return shipments.findAll().stream().filter(s -> Set.of("DELAYED","EXCEPTION").contains(s.getStatus()) ||
                (!"DELIVERED".equals(s.getStatus()) && s.getExpectedDelivery().isBefore(LocalDate.now())))
                .collect(Collectors.toList());
    }

    @GetMapping("/metrics")
    public Map<String,Object> metrics() {
        List<Shipment> all=shipments.findAll();
        long delivered=all.stream().filter(s->"DELIVERED".equals(s.getStatus())).count();
        long exceptionCount=all.stream().filter(s->Set.of("DELAYED","EXCEPTION").contains(s.getStatus())).count();
        long active=all.stream().filter(s->!"DELIVERED".equals(s.getStatus())).count();
        return Map.of("total",all.size(),"active",active,"delivered",delivered,"exceptions",exceptionCount,
                "onTimeRate", all.isEmpty()?0:Math.round(delivered*100.0/all.size()));
    }

    private Shipment getShipment(Long id) {
        return shipments.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Shipment not found"));
    }
    private String normalizeStatus(String status) {
        String s=(status==null || status.isBlank())?"IN_TRANSIT":status.trim().toUpperCase(Locale.ROOT);
        if(!Set.of("CREATED","IN_TRANSIT","OUT_FOR_DELIVERY","DELAYED","DELIVERED","EXCEPTION").contains(s))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unsupported shipment status");
        return s;
    }
}
