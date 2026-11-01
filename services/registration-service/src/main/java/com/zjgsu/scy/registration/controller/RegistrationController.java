package com.zjgsu.scy.registration.controller;
import com.zjgsu.scy.registration.dto.RegistrationDtos.*;
import com.zjgsu.scy.registration.service.RegistrationService;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
@RestController @RequestMapping("/api/registrations")
public class RegistrationController {
    private final RegistrationService service;
    public RegistrationController(RegistrationService s){service=s;}
    @PostMapping public ResponseEntity<View> create(@Valid @RequestBody Create c){var v=service.create(c);return ResponseEntity.created(URI.create("/api/registrations/"+v.id())).body(v);}
    @GetMapping public List<View> list(){return service.list();}
    @GetMapping("/{id}") public View get(@PathVariable Long id){return service.get(id);}
}
