package com.zjgsu.scy.member.controller;
import com.zjgsu.scy.member.dto.MemberDtos.*;
import com.zjgsu.scy.member.service.MemberService;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
@RestController @RequestMapping("/api/members")
public class MemberController {
    private final MemberService service;
    public MemberController(MemberService service){this.service=service;}
    @PostMapping public ResponseEntity<View> create(@Valid @RequestBody Create input){var v=service.create(input);return ResponseEntity.created(URI.create("/api/members/"+v.id())).body(v);}
    @GetMapping public List<View> list(){return service.list();}
    @GetMapping("/{id}") public View get(@PathVariable Long id){return service.get(id);}
}
