package com.coworkhub.member;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Entity
@Table(name = "members")
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, unique = true)
    private String document;

    @NotBlank
    @Column(nullable = false)
    private String name;

    @NotBlank
    @Email
    @Column(nullable = false)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MemberStatus status = MemberStatus.ACTIVE;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private MembershipPlan plan;

    protected Member() {
    }

    public Member(String document, String name, String email, MembershipPlan plan) {
        this.document = document;
        this.name = name;
        this.email = email;
        this.plan = plan;
    }

    public boolean canBook() {
        return status == MemberStatus.ACTIVE;
    }

    public Long getId() {
        return id;
    }

    public long monthlyMinutes() {
        return plan.getIncludedHoursPerMonth() * 60L;
    }

    public BigDecimal overageDiscount() {
        return plan.getOverageDiscount();
    }

    public int maxActiveBookings() {
        return plan.getMaxActiveBookings();
    }

    void changeStatus(MemberStatus status) {
        this.status = status;
    }

    Profile profile() {
        return new Profile(id, document, name, email, status, plan.getId());
    }

    public record Profile(Long id, String document, String name, String email, MemberStatus status, Long planId) {
    }
}
