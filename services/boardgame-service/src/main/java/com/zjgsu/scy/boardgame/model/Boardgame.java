package com.zjgsu.scy.boardgame.model;

import jakarta.persistence.*;

@Entity
@Table(name = "boardgames")
public class Boardgame {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false)
    public String name;

    public String category;

    public int totalQuantity;
    public int availableQuantity;

    @Version
    public Long version;
}
