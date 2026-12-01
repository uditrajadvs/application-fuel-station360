package com.fuelstation360.bank.service;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import com.fuelstation360.bank.dto.request.BankAccountRequest;
import com.fuelstation360.bank.dto.response.BankAccountResponse;
import com.fuelstation360.bank.mapper.BankAccountMapper;
import com.fuelstation360.bank.mapper.BankAccountMapper.AccountWrite;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Profile("postgres")
@Service
public class BankAccountServiceImpl implements BankAccountService {
    private static final Set<String> ACCOUNT_TYPES = Set.of("CURRENT", "SAVINGS");
    private final BankAccountMapper mapper;

    BankAccountServiceImpl(BankAccountMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<BankAccountResponse> list(long businessId, long actorId) {
        requireAccount(mapper.ownedBusiness(businessId, actorId) != null);
        return mapper.accounts(businessId);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BankAccountResponse details(long businessId, long id, long actorId) {
        requireAccount(mapper.ownedBusiness(businessId, actorId) != null);
        return account(businessId, id);
    }

    @Override
    @Transactional
    public void create(long businessId, long actorId, BankAccountRequest request) {
        requireAccount(mapper.lockOwnedBusiness(businessId, actorId) != null);
        var account = validate(request, true);
        try {
            mapper.create(businessId, actorId, UUID.randomUUID().toString(), account);
        } catch (DuplicateKeyException duplicate) {
            throw duplicateAccount();
        }
    }

    @Override
    @Transactional
    public void update(long businessId, long id, long actorId, BankAccountRequest request) {
        requireAccount(mapper.lockOwnedBusiness(businessId, actorId) != null);
        var current = account(businessId, id);
        var account = validate(request, !current.numberConfigured());
        try {
            requireAccount(mapper.update(businessId, id, actorId, account) == 1);
        } catch (DuplicateKeyException duplicate) {
            throw duplicateAccount();
        }
    }

    @Override
    @Transactional
    public void changeStatus(long businessId, long id, long actorId, boolean active) {
        requireAccount(mapper.lockOwnedBusiness(businessId, actorId) != null);
        requireAccount(mapper.changeStatus(businessId, id, actorId, active ? "ACTIVE" : "INACTIVE") == 1);
    }

    private BankAccountResponse account(long businessId, long id) {
        var account = mapper.account(businessId, id);
        requireAccount(account != null);
        return account;
    }

    private AccountWrite validate(BankAccountRequest request, boolean requireNumber) {
        String bank = required(request.bankName(), 150, "Bank name");
        String holder = required(request.accountHolderName(), 150, "Account holder name");
        String ifsc = required(request.ifsc(), 11, "IFSC").toUpperCase(Locale.ROOT);
        if (!ifsc.matches("[A-Z]{4}0[A-Z0-9]{6}")) {
            throw invalid("Enter an 11-character IFSC code.");
        }
        String type = optional(request.accountType());
        if (type == null || !ACCOUNT_TYPES.contains(type)) {
            throw invalid("Select Current Account or Savings Account.");
        }
        String branch = optional(request.branchName());
        if (branch != null && branch.length() > 150) {
            throw invalid("Branch name must be at most 150 characters.");
        }
        String number = optional(request.accountNumber());
        String confirm = optional(request.confirmAccountNumber());
        if (!requireNumber && number == null && confirm == null) {
            return new AccountWrite(bank, holder, type, ifsc, branch, null, null);
        }
        if (number == null || !number.matches("[0-9]{6,34}")) {
            throw invalid("Enter a bank account number using 6 to 34 digits.");
        }
        if (!number.equals(confirm)) {
            throw invalid("The account numbers must match.");
        }
        return new AccountWrite(bank, holder, type, ifsc, branch, number, number.substring(number.length() - 4));
    }

    private static String optional(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static String required(String value, int limit, String label) {
        String normalized = optional(value);
        if (normalized == null || normalized.length() > limit) {
            throw invalid(label + " is required and must be at most " + limit + " characters.");
        }
        return normalized;
    }

    private static void requireAccount(boolean available) {
        if (!available) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Bank account setup is unavailable.");
        }
    }

    private static ResponseStatusException duplicateAccount() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "This account number is already registered at this pump.");
    }

    private static ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
