package com.urbanglide.ride.repository;

import com.urbanglide.ride.entity.PenaltyRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PenaltyRecordRepository extends JpaRepository<PenaltyRecord, Long> {
    List<PenaltyRecord> findByRideId(Long rideId);
}
