package com.zjgsu.scy.boardgame.service;

import com.zjgsu.scy.boardgame.model.Boardgame;
import com.zjgsu.scy.boardgame.repository.BoardgameRepository;
import com.zjgsu.scy.boardgame.dto.BoardgameDtos.Create;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.List;

@Service
public class BoardgameService {

    private final BoardgameRepository repository;

    public BoardgameService(BoardgameRepository repository) {
        this.repository = repository;
    }

    public List<Boardgame> list() {
        return repository.findAll();
    }

    public Boardgame get(Long id) {
        return repository.findById(id).orElseThrow(
            () -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Boardgame not found"));
    }

    private Boardgame lock(Long id) {
        return repository.findForUpdate(id).orElseThrow(
            () -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Boardgame not found"));
    }

    @Transactional
    public Boardgame create(Create input) {
        Boardgame game = new Boardgame();
        game.name = input.name();
        game.category = input.category();
        game.totalQuantity = input.quantity();
        game.availableQuantity = input.quantity();
        return repository.save(game);
    }

    @Transactional
    public Boardgame update(Long id, Create input) {
        Boardgame game = lock(id);
        int borrowed = game.totalQuantity - game.availableQuantity;

        if (input.quantity() < borrowed) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Quantity below borrowed stock");
        }

        game.name = input.name();
        game.category = input.category();
        game.totalQuantity = input.quantity();
        game.availableQuantity = input.quantity() - borrowed;
        return repository.save(game);
    }

    @Transactional
    public void delete(Long id) {
        Boardgame game = lock(id);

        if (game.availableQuantity != game.totalQuantity) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Boardgame is still borrowed");
        }

        repository.delete(game);
    }

    @Transactional
    public Boardgame borrow(Long id) {
        Boardgame game = lock(id);

        if (game.availableQuantity <= 0) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "No available stock");
        }

        game.availableQuantity--;
        return repository.save(game);
    }

    @Transactional
    public Boardgame returnGame(Long id) {
        Boardgame game = lock(id);

        if (game.availableQuantity >= game.totalQuantity) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Nothing to return");
        }

        game.availableQuantity++;
        return repository.save(game);
    }
}
