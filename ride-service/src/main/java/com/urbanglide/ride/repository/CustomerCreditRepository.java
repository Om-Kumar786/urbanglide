package com.urbanglide.ride.repository;

import com.urbanglide.ride.entity.CustomerCredit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerCreditRepository extends JpaRepository<CustomerCredit, Long> {
    Optional<CustomerCredit> findFirstByPassengerUsernameAndUsedFalseOrderByIdAsc(String passengerUsername);
    List<CustomerCredit> findByPassengerUsernameOrderByIdDesc(String passengerUsername);
}
