package com.example.carshop.repository;

import com.example.carshop.entity.ShopUser;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShopUserRepository extends JpaRepository<ShopUser, String> {
}
