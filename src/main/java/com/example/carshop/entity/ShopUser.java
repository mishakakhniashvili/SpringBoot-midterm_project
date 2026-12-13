package com.example.carshop.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "shop_users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShopUser {
    @Id
    @Column(length = 80)
    private String username;

    @Column(nullable = false, length = 60)
    private String passwordHash;

    public ShopUser(String username, String passwordHash) {
        this.username = username;
        this.passwordHash = passwordHash;
    }
}
