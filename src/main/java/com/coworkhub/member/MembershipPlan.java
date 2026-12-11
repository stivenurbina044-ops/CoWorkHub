package com.coworkhub.member;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;

@Entity
@Table(name = "membership_plans")
public class MembershipPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, unique = true)
    private String name;

    @PositiveOrZero
    @Column(nullable = false)
    private int includedHoursPerMonth;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal overageDiscount;

    @Column(nullable = false)
    private int maxActiveBookings;

    protected MembershipPlan() {
    }

    MembershipPlan(String name, int includedHoursPerMonth, BigDecimal overageDiscount, int maxActiveBookings) {
        update(name, includedHoursPerMonth, overageDiscount, maxActiveBookings);
    }

    void update(String name, int includedHoursPerMonth, BigDecimal overageDiscount, int maxActiveBookings) {
        this.name = name;
        this.includedHoursPerMonth = includedHoursPerMonth;
        this.overageDiscount = overageDiscount;
        this.maxActiveBookings = maxActiveBookings;
    }

    public BigDecimal getOverageDiscount() {
        return overageDiscount;
    }

    public int getMaxActiveBookings() {
        return maxActiveBookings;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getIncludedHoursPerMonth() {
        return includedHoursPerMonth;
    }
}
