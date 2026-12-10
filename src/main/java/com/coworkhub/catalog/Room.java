package com.coworkhub.catalog;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;

@Entity
@Table(name = "rooms")
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private int capacity;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "location_id", nullable = false)
    private Location location;

    @ManyToMany
    @JoinTable(name = "room_equipment",
            joinColumns = @JoinColumn(name = "room_id"),
            inverseJoinColumns = @JoinColumn(name = "equipment_id"))
    private Set<Equipment> equipment = new HashSet<>();

    protected Room() {
    }

    public Long getId() {
        return id;
    }

    void update(String name, int capacity, Location location, Set<Equipment> equipment) {
        this.name = name;
        this.capacity = capacity;
        this.location = location;
        this.equipment.clear();
        this.equipment.addAll(equipment);
    }

    public Summary summary() {
        var equipmentIds = equipment.stream().map(Equipment::getId).sorted().toList();
        return new Summary(id, name, capacity, location.getId(), equipmentIds);
    }

    public record Summary(Long id, String name, int capacity, Long locationId, List<Long> equipmentIds) {
    }
}
