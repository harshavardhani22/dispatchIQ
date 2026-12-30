package com.dispatchiq;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.time.LocalDate;

@Component
public class DemoDataLoader implements CommandLineRunner {
    private final ShipmentRepository shipments;
    private final ShipmentEventRepository events;
    public DemoDataLoader(ShipmentRepository shipments, ShipmentEventRepository events){this.shipments=shipments;this.events=events;}
    @Override public void run(String... args) {
        if(shipments.count()>0)return;
        add("DIQ-24011","Hyderabad","Bengaluru","Northstar Retail","BlueDart",1,"IN_TRANSIT","Departed Hyderabad hub");
        add("DIQ-24012","Chennai","Hyderabad","Urban Market","Delhivery",-1,"DELAYED","Weather disruption near regional hub");
        add("DIQ-24013","Pune","Chennai","Aster Supplies","DHL",0,"OUT_FOR_DELIVERY","Out for delivery");
        add("DIQ-24014","Mumbai","Hyderabad","Nova Electronics","BlueDart",-2,"EXCEPTION","Delivery address verification required");
        add("DIQ-24015","Bengaluru","Mysuru","GreenBasket","Ecom Express",-1,"DELIVERED","Delivered to recipient");
        add("DIQ-24016","Delhi","Pune","Apex Components","DTDC",2,"IN_TRANSIT","Arrived at sorting facility");
        add("DIQ-24017","Kolkata","Delhi","Meridian Goods","Delhivery",1,"IN_TRANSIT","Departed origin facility");
        add("DIQ-24018","Hyderabad","Vijayawada","Acme Retail","BlueDart",0,"DELAYED","Awaiting transfer at destination hub");
    }
    private void add(String tracking,String origin,String dest,String customer,String carrier,int days,String status,String note) {
        Shipment s=shipments.save(new Shipment(tracking,origin,dest,customer,carrier,LocalDate.now().plusDays(days),status));
        events.save(new ShipmentEvent(s.getId(),"Shipment created · "+status,origin));
        events.save(new ShipmentEvent(s.getId(),note,dest));
    }
}
