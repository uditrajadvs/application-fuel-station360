package com.fuelstation360.opening.mapper;

import java.time.OffsetDateTime;
import java.util.List;

import com.fuelstation360.opening.dto.response.OpeningBalanceResponse.Bank;
import com.fuelstation360.opening.dto.response.OpeningBalanceResponse.Tank;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface OpeningBalanceMapper {
    Business business(@Param("businessId") long businessId, @Param("userId") long userId);

    Business lockBusiness(@Param("businessId") long businessId, @Param("userId") long userId);

    List<Bank> banks(long businessId);

    List<Tank> tanks(long businessId);

    Snapshot snapshot(long businessId);

    void save(@Param("businessId") long businessId, @Param("userId") long userId, @Param("draft") String draft);

    int submit(@Param("businessId") long businessId, @Param("userId") long userId,
            @Param("references") String references);

    int approve(@Param("businessId") long businessId, @Param("userId") long userId);
    void recordApprovedBankBalances(long businessId);

    int recordReturn(@Param("businessId") long businessId, @Param("userId") long userId, @Param("reason") String reason);

    int returnToDraft(@Param("businessId") long businessId, @Param("userId") long userId);

    int activate(long businessId);

    record Business(String name, String status, String supplier, boolean owner) {}
    record Snapshot(String status, int revision, String draft, String referenceSnapshot,
            OffsetDateTime submittedAt, OffsetDateTime approvedAt) {}
}
