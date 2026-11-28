package com.zjgsu.scy.registration.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@FeignClient(name = "member-service")
public interface MemberClient {
    record MemberView(Long id, boolean active) {}
    @GetMapping("/api/members/{id}")
    ResponseEntity<MemberView> get(@PathVariable("id") Long id);
}
