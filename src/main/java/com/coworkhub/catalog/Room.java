package com.coworkhub.catalog;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;

@Entity
@Table(name = "rooms", uniqueConstraints = @UniqueConstraint(columnNames = {"location_id", "name"}))
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private int capacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RoomType type;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal hourlyRate;

    @Column(nullable = false)
    private boolean active;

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

    public boolean accommodates(int attendees) {
        return active && attendees <= capacity;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public Location getLocation() {
        return location;
    }

    void update(String name, RoomType type, int capacity, BigDecimal hourlyRate, boolean active,
                Location location, Set<Equipment> equipment) {
        this.name = name;
        this.type = type;
        this.capacity = capacity;
        this.hourlyRate = hourlyRate;
        this.active = active;
        this.location = location;
        this.equipment.clear();
        this.equipment.addAll(equipment);
    }

    public Summary summary() {
        var equipmentIds = equipment.stream().map(Equipment::getId).sorted().toList();
        return new Summary(id, name, type, capacity, hourlyRate, active, location.getId(), equipmentIds);
    }

    public record Summary(Long id, String name, RoomType type, int capacity, BigDecimal hourlyRate, boolean active,
                          Long locationId, List<Long> equipmentIds) {
    }
}
