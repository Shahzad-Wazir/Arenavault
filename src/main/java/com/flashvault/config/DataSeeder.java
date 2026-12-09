package com.flashvault.config;

import com.flashvault.dto.CreateInventoryRequest;
import com.flashvault.model.AppUser;
import com.flashvault.model.UserRole;
import com.flashvault.repository.InventoryRepository;
import com.flashvault.repository.UserRepository;
import com.flashvault.service.InventoryService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private final InventoryRepository inventoryRepository;
    private final InventoryService inventoryService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            InventoryRepository inventoryRepository,
            InventoryService inventoryService,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.inventoryRepository = inventoryRepository;
        this.inventoryService = inventoryService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.findByEmail("shahzad@arenavault.in").isEmpty()) {
            userRepository.save(new AppUser(
                    "shahzad@arenavault.in", "Shahzad Wazir",
                    passwordEncoder.encode("Pass@123"), UserRole.USER));
        }
        if (userRepository.findByEmail("admin@arenavault.in").isEmpty()) {
            userRepository.save(new AppUser(
                    "admin@arenavault.in", "ArenaVault Organizer",
                    passwordEncoder.encode("Admin@123"), UserRole.ORGANIZER));
        }

        if (inventoryRepository.findBySkuCode("ARENA-IPL-VIP").isEmpty()) {
            inventoryService.createItem(new CreateInventoryRequest(
                    "ARENA-IPL-VIP", "IPL Final - Platinum Hospitality Box", 25, 1499900L));
        }
        if (inventoryRepository.findBySkuCode("ARENA-LAN-FINALS").isEmpty()) {
            inventoryService.createItem(new CreateInventoryRequest(
                    "ARENA-LAN-FINALS", "Valorant & BGMI LAN - Front Row Pass", 40, 249900L));
        }
        if (inventoryRepository.findBySkuCode("ARENA-JERSEY-26").isEmpty()) {
            inventoryService.createItem(new CreateInventoryRequest(
                    "ARENA-JERSEY-26", "Signed Championship Match Jersey (Limited)", 15, 499900L));
        }
        if (inventoryRepository.findBySkuCode("ARENA-DUGOUT-MEET").isEmpty()) {
            inventoryService.createItem(new CreateInventoryRequest(
                    "ARENA-DUGOUT-MEET", "Post-Match Dugout & Player Meet Pass", 10, 899900L));
        }
    }
}