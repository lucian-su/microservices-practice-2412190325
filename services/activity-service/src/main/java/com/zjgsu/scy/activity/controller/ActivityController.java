package com.zjgsu.scy.activity.controller;
import com.zjgsu.scy.activity.dto.ActivityDtos.*;
import com.zjgsu.scy.activity.service.ActivityService;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
@RestController @RequestMapping("/api/activities")
public class ActivityController {
    private final ActivityService service;
    public ActivityController(ActivityService service){this.service=service;}
    @PostMapping public ResponseEntity<View> create(@Valid @RequestBody Create c){var v=service.create(c);return ResponseEntity.created(URI.create("/api/activities/"+v.id())).body(v);}
    @GetMapping public List<View> list(){return service.list();}
    @GetMapping("/{id}") public View get(@PathVariable Long id){return service.get(id);}
    @PostMapping("/{id}/reservations") public ReservationView reserve(@PathVariable Long id,@Valid @RequestBody Reserve r){return service.reserve(id,r);}
}
