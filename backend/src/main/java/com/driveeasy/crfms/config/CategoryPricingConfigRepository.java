package com.driveeasy.crfms.config;

import com.driveeasy.crfms.vehicle.VehicleCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CategoryPricingConfigRepository extends JpaRepository<CategoryPricingConfig, Long> {
    Optional<CategoryPricingConfig> findByCategory(VehicleCategory category);
}
