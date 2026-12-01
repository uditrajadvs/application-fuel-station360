package com.fuelstation360.bank.mapper;

import java.util.List;

import com.fuelstation360.bank.dto.response.BankAccountResponse;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface BankAccountMapper {
    Long ownedBusiness(@Param("businessId") long businessId, @Param("actorId") long actorId);
    Long lockOwnedBusiness(@Param("businessId") long businessId, @Param("actorId") long actorId);
    List<BankAccountResponse> accounts(long businessId);
    BankAccountResponse account(@Param("businessId") long businessId, @Param("id") long id);
    void create(@Param("businessId") long businessId, @Param("actorId") long actorId,
            @Param("code") String code, @Param("account") AccountWrite account);
    int update(@Param("businessId") long businessId, @Param("id") long id,
            @Param("actorId") long actorId, @Param("account") AccountWrite account);
    int changeStatus(@Param("businessId") long businessId, @Param("id") long id,
            @Param("actorId") long actorId, @Param("status") String status);

    record AccountWrite(String bankName, String accountHolderName, String accountType, String ifsc, String branchName,
            String accountNumber, String lastFour) {
        @Override
        public String toString() {
            return "AccountWrite[redacted]";
        }
    }
}
