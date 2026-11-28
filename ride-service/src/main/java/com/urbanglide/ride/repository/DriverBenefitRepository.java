package com.urbanglide.ride.repository;

import com.urbanglide.ride.entity.DriverBenefit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DriverBenefitRepository extends JpaRepository<DriverBenefit, Long> {
    List<DriverBenefit> findByDriverIdOrderByIdDesc(Long driverId);
}
