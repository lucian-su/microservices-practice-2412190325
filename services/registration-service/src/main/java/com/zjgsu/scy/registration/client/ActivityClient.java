package com.zjgsu.scy.registration.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@FeignClient(name = "activity-service")
public interface ActivityClient {
    record Reserve(String requestKey) {}
    record ReservationView(Long reservationId, Long activityId) {}
    @PostMapping("/api/activities/{id}/reservations")
    ResponseEntity<ReservationView> reserve(@PathVariable("id") Long id, @RequestBody Reserve input);
}
