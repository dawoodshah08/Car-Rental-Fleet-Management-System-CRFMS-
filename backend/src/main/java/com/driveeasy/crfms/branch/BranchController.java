package com.driveeasy.crfms.branch;

import com.driveeasy.crfms.config.CategoryPricingConfig;
import com.driveeasy.crfms.config.CategoryPricingConfigRepository;
import com.driveeasy.crfms.vehicle.VehicleCategory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api")
public class BranchController {

    private final BranchRepository branchRepository;
    private final CategoryPricingConfigRepository pricingConfigRepository;

    public BranchController(BranchRepository branchRepository,
                            CategoryPricingConfigRepository pricingConfigRepository) {
        this.branchRepository = branchRepository;
        this.pricingConfigRepository = pricingConfigRepository;
    }

    @GetMapping("/branches")
    public List<Branch> getAllBranches() {
        return branchRepository.findAll();
    }

    @PostMapping("/branches")
    @PreAuthorize("hasRole('ADMIN')")
    public Branch createBranch(@RequestBody Branch branch) {
        return branchRepository.save(branch);
    }

    @PutMapping("/branches/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Branch updateBranch(@PathVariable Long id, @RequestBody Branch updated) {
        Branch b = branchRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Branch not found"));
        b.setName(updated.getName());
        b.setCity(updated.getCity());
        b.setAddress(updated.getAddress());
        b.setPhone(updated.getPhone());
        b.setActive(updated.isActive());
        b.setLateFinePerHour(updated.getLateFinePerHour());
        b.setCrossBranchReturnFee(updated.getCrossBranchReturnFee());
        return branchRepository.save(b);
    }

    @GetMapping("/pricing")
    public List<CategoryPricingConfig> getAllPricing() {
        return pricingConfigRepository.findAll();
    }

    public record PricingUpdateRequest(
            BigDecimal defaultDailyRate,
            BigDecimal defaultDepositAmount,
            BigDecimal lateFinePerHour,
            BigDecimal crossBranchReturnFee,
            int freeKmPerDay,
            BigDecimal extraKmRate
    ) {}

    @PutMapping("/pricing/{category}")
    @PreAuthorize("hasRole('ADMIN')")
    public CategoryPricingConfig updatePricing(@PathVariable VehicleCategory category,
                                             @RequestBody PricingUpdateRequest req) {
        CategoryPricingConfig config = pricingConfigRepository.findByCategory(category)
                .orElseThrow(() -> new NoSuchElementException("Pricing config not found for " + category));
        config.setDefaultDailyRate(req.defaultDailyRate());
        config.setDefaultDepositAmount(req.defaultDepositAmount());
        config.setLateFinePerHour(req.lateFinePerHour());
        config.setCrossBranchReturnFee(req.crossBranchReturnFee());
        config.setFreeKmPerDay(req.freeKmPerDay());
        config.setExtraKmRate(req.extraKmRate());
        return pricingConfigRepository.save(config);
    }
}
