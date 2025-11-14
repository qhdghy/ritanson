package com.ritanson.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "wallet")
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "balance_coin", nullable = false)
    private Long balanceCoin;

    @Column(name = "total_recharge", nullable = false)
    private Long totalRecharge;

    @Column(name = "total_consumption", nullable = false)
    private Long totalConsumption;

    @Column(name = "points", nullable = false)
    private Long points;

    @Version
    @Column(name = "version", nullable = false)
    private Integer version;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getBalanceCoin() { return balanceCoin; }
    public void setBalanceCoin(Long balanceCoin) { this.balanceCoin = balanceCoin; }
    public Long getTotalRecharge() { return totalRecharge; }
    public void setTotalRecharge(Long totalRecharge) { this.totalRecharge = totalRecharge; }
    public Long getTotalConsumption() { return totalConsumption; }
    public void setTotalConsumption(Long totalConsumption) { this.totalConsumption = totalConsumption; }
    public Long getPoints() { return points; }
    public void setPoints(Long points) { this.points = points; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}


