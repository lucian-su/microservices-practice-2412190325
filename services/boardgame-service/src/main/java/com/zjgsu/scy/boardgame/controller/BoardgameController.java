package com.zjgsu.scy.boardgame.controller;

import com.zjgsu.scy.boardgame.model.Boardgame;
import com.zjgsu.scy.boardgame.service.BoardgameService;
import com.zjgsu.scy.boardgame.dto.BoardgameDtos.Create;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/boardgames")
public class BoardgameController {

    private final BoardgameService service;

    public BoardgameController(BoardgameService service) {
        this.service = service;
    }

    @GetMapping
    public List<Boardgame> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public Boardgame get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<Boardgame> create(
            @Valid @RequestBody Create input) {
        Boardgame game = service.create(input);
        return ResponseEntity.created(
            URI.create("/api/boardgames/" + game.id)).body(game);
    }

    @PutMapping("/{id}")
    public Boardgame update(
            @PathVariable Long id,
            @Valid @RequestBody Create input) {
        return service.update(id, input);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/borrow")
    public Boardgame borrow(@PathVariable Long id) {
        return service.borrow(id);
    }

    @PostMapping("/{id}/return")
    public Boardgame returnGame(@PathVariable Long id) {
        return service.returnGame(id);
    }
}
