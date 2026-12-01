package com.fuelstation360.opening.service;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.fuelstation360.opening.dto.OpeningBalanceDraft;
import com.fuelstation360.opening.dto.OpeningBalanceDraft.BankAmount;
import com.fuelstation360.opening.dto.OpeningBalanceDraft.Cash;
import com.fuelstation360.opening.dto.OpeningBalanceDraft.Obligation;
import com.fuelstation360.opening.dto.OpeningBalanceDraft.Stock;
import com.fuelstation360.opening.dto.OpeningBalanceDraft.Supplier;
import com.fuelstation360.opening.dto.request.OpeningBalanceRequest.ReturnRequest;
import com.fuelstation360.opening.dto.request.OpeningBalanceRequest.SaveDraft;
import com.fuelstation360.opening.dto.request.OpeningBalanceRequest.Transition;
import com.fuelstation360.opening.dto.response.OpeningBalanceResponse;
import com.fuelstation360.opening.dto.response.OpeningBalanceResponse.Bank;
import com.fuelstation360.opening.dto.response.OpeningBalanceResponse.References;
import com.fuelstation360.opening.dto.response.OpeningBalanceResponse.Tank;
import com.fuelstation360.opening.mapper.OpeningBalanceMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

@Profile("postgres")
@Service
public class OpeningBalanceServiceImpl implements OpeningBalanceService {
    private static final Set<String> OBLIGATION_TYPES = Set.of(
            "LOAN", "SUPPLIER_OUTSTANDING", "OTHER_LIABILITY", "CUSTOMER_CREDIT", "OTHER_RECEIVABLE");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("999999999999.99");
    private final OpeningBalanceMapper mapper;
    private final ObjectMapper json;

    public OpeningBalanceServiceImpl(OpeningBalanceMapper mapper, ObjectMapper json) {
        this.mapper = mapper;
        this.json = json;
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public OpeningBalanceResponse read(long businessId, long actorId) {
        var business = requireAccess(mapper.business(businessId, actorId));
        return view(businessId, business);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<Bank> eligibleBankAccounts(long businessId, long actorId) {
        requireAccess(mapper.business(businessId, actorId));
        return mapper.banks(businessId);
    }

    @Override
    @Transactional
    public OpeningBalanceResponse save(long businessId, long actorId,
            SaveDraft request) {
        var business = requireAccess(mapper.lockBusiness(businessId, actorId));
        var current = mapper.snapshot(businessId);
        checkRevision(current, request.revision());
        if (current != null && !"DRAFT".equals(current.status())) {
            throw conflict("Submitted opening balances are read-only.");
        }
        if ("ACTIVE".equals(business.status())) {
            throw conflict("This pump is already active.");
        }

        OpeningBalanceDraft draft = request.draft();
        validate(draft, references(businessId, business));
        mapper.save(businessId, actorId, json.writeValueAsString(draft));
        return view(businessId, business);
    }

    @Override
    @Transactional
    public OpeningBalanceResponse submit(long businessId, long actorId,
            Transition request) {
        var business = requireAccess(mapper.lockBusiness(businessId, actorId));
        var snapshot = mapper.snapshot(businessId);
        checkRevision(snapshot, request.revision());
        if (snapshot == null || !"DRAFT".equals(snapshot.status())) {
            throw conflict("Only a draft can be submitted.");
        }
        if (!"CONFIGURED".equals(business.status())) {
            throw conflict("Complete the business profile before submitting opening balances.");
        }
        OpeningBalanceDraft draft = json.readValue(snapshot.draft(), OpeningBalanceDraft.class);
        References references = references(businessId, business);
        validate(draft, references);
        if (draft.effectiveDate() == null || !draft.completedSteps().containsAll(Set.of(1, 2, 3, 4))) {
            throw invalid("Select the effective date and complete all four entry steps before submitting.");
        }
        mapper.submit(businessId, actorId, json.writeValueAsString(references));
        return view(businessId, business);
    }

    @Override
    @Transactional
    public OpeningBalanceResponse approve(long businessId, long actorId,
            Transition request) {
        var business = requireAccess(mapper.lockBusiness(businessId, actorId));
        if (!business.owner()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the business owner can approve opening balances.");
        }
        var snapshot = mapper.snapshot(businessId);
        checkRevision(snapshot, request.revision());
        if (snapshot == null || !"SUBMITTED".equals(snapshot.status()) || !"CONFIGURED".equals(business.status())) {
            throw conflict("A configured pump must have a submitted opening balance before approval.");
        }
        if (mapper.approve(businessId, actorId) != 1 || mapper.activate(businessId) != 1) {
            throw conflict("Opening balances changed. Reload and try again.");
        }
        mapper.recordApprovedBankBalances(businessId);
        return view(businessId, new OpeningBalanceMapper.Business(business.name(), "ACTIVE", business.supplier(), true));
    }

    @Override
    @Transactional
    public OpeningBalanceResponse returnToDraft(long businessId, long actorId,
            ReturnRequest request) {
        var business = requireAccess(mapper.lockBusiness(businessId, actorId));
        if (!business.owner()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the business owner can return opening balances to draft.");
        }
        var snapshot = mapper.snapshot(businessId);
        checkRevision(snapshot, request.revision());
        if (snapshot == null || !"SUBMITTED".equals(snapshot.status()) || !"CONFIGURED".equals(business.status())) {
            throw conflict("Only opening balances awaiting approval can be returned to draft.");
        }
        String reason = request.reason() == null ? "" : request.reason().strip();
        if (reason.isEmpty() || reason.length() > 500) {
            throw invalid("Enter a reason for returning opening balances, up to 500 characters.");
        }
        if (mapper.recordReturn(businessId, actorId, reason) != 1 || mapper.returnToDraft(businessId, actorId) != 1) {
            throw conflict("Opening balances changed. Reload and try again.");
        }
        return view(businessId, business);
    }

    private OpeningBalanceResponse view(long businessId, OpeningBalanceMapper.Business business) {
        var snapshot = mapper.snapshot(businessId);
        References references = snapshot != null && snapshot.referenceSnapshot() != null
                ? json.readValue(snapshot.referenceSnapshot(), References.class) : references(businessId, business);
        if (snapshot == null) {
            return new OpeningBalanceResponse("DRAFT", 0, business.status(), business.owner(), references,
                    new OpeningBalanceDraft(null, null, null, null, null, Set.of()), null, null);
        }
        return new OpeningBalanceResponse(snapshot.status(), snapshot.revision(), business.status(), business.owner(), references,
                json.readValue(snapshot.draft(), OpeningBalanceDraft.class), snapshot.submittedAt(), snapshot.approvedAt());
    }

    private References references(long businessId, OpeningBalanceMapper.Business business) {
        return new References(business.name(), business.supplier(), mapper.banks(businessId), mapper.tanks(businessId));
    }

    private static void validate(OpeningBalanceDraft draft, References refs) {
        if (draft == null || draft.completedSteps() == null
                || draft.completedSteps().stream().anyMatch(step -> step == null || step < 1 || step > 4)) {
            throw invalid("Opening balance draft or completed steps are invalid.");
        }
        Set<Integer> complete = draft.completedSteps();
        validateCash(draft.cash(), refs.banks(), complete.contains(1));
        validateStock(draft.stock(), refs.tanks(), complete.contains(2));
        validateSupplier(draft.supplier(), refs.supplier(), complete.contains(3));
        validateObligations(draft.obligations(), complete.contains(4));
    }

    private static void validateCash(Cash cash, List<Bank> accounts, boolean complete) {
        if (cash == null && !complete) return;
        if (cash == null || cash.banks() == null) throw invalid("Enter the cash and bank balances.");
        money(cash.inHand());
        Set<Long> expected = accounts.stream().map(Bank::id).collect(Collectors.toSet());
        Set<Long> ids = new HashSet<>();
        for (BankAmount item : cash.banks()) {
            if (item == null || !expected.contains(item.id()) || !ids.add(item.id())) {
                throw invalid("Bank accounts changed. Reload the setup and check the opening balances.");
            }
            money(item.amount());
            if (complete && item.amount() == null) throw invalid("Enter an opening amount for every bank account.");
        }
        if (complete && (cash.inHand() == null || !ids.equals(expected)
                || (expected.isEmpty() && !Boolean.TRUE.equals(cash.cashOnlyConfirmed())))) {
            throw invalid("Enter cash in hand and each bank balance, or confirm a cash-only opening.");
        }
    }

    private static void validateStock(List<Stock> stock, List<Tank> tanks, boolean complete) {
        if (stock == null && !complete) return;
        if (stock == null) throw invalid("Enter the physical stock for each tank.");
        Map<Long, Tank> expected = tanks.stream()
                .collect(Collectors.toMap(Tank::id, Function.identity()));
        Set<Long> ids = new HashSet<>();
        for (Stock item : stock) {
            var tank = item == null ? null : expected.get(item.id());
            if (tank == null || !ids.add(item.id())) {
                throw invalid("Tank configuration changed. Reload the setup and check physical stock.");
            }
            if (item.litres() != null && (item.litres().signum() < 0
                    || item.litres().compareTo(tank.capacityLitres()) > 0 || item.litres().stripTrailingZeros().scale() > 3)) {
                throw invalid("Stock for " + tank.code() + " must be within its capacity with up to three decimal places.");
            }
            if (complete && item.litres() == null) throw invalid("Enter physical stock for every tank, including zero.");
            text(item.remarks(), 500);
        }
        if (complete && (expected.isEmpty() || !ids.equals(expected.keySet()))) {
            throw invalid("Configure at least one tank and enter the physical stock for each tank.");
        }
    }

    private static void validateSupplier(Supplier supplier, String name, boolean complete) {
        if (supplier == null && !complete) return;
        if (supplier == null || (complete && (supplier.amount() == null || name == null || name.isBlank()))) {
            throw invalid("Configure the primary supplier and enter the advance amount, including zero.");
        }
        money(supplier.amount());
        text(supplier.reference(), 150);
        text(supplier.remarks(), 500);
    }

    private static void validateObligations(List<Obligation> obligations, boolean complete) {
        if (obligations == null && !complete) return;
        if (obligations == null) throw invalid("Review liabilities and receivables.");
        Set<String> types = new HashSet<>();
        for (Obligation item : obligations) {
            if (item == null || item.type() == null || !OBLIGATION_TYPES.contains(item.type()) || !types.add(item.type())) {
                throw invalid("Enter at most one amount per liability or receivable category.");
            }
            money(item.amount());
            text(item.remarks(), 500);
        }
    }

    private static void money(BigDecimal amount) {
        if (amount != null && (amount.signum() < 0 || amount.compareTo(MAX_AMOUNT) > 0
                || amount.stripTrailingZeros().scale() > 2)) {
            throw invalid("Enter a non-negative amount with at most two decimal places.");
        }
    }

    private static void text(String value, int limit) {
        if (value != null && value.length() > limit) throw invalid("A reference or remark exceeds the allowed length.");
    }

    private static OpeningBalanceMapper.Business requireAccess(OpeningBalanceMapper.Business business) {
        if (business == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Opening balances are unavailable.");
        return business;
    }

    private static void checkRevision(OpeningBalanceMapper.Snapshot current, int expected) {
        if ((current == null ? 0 : current.revision()) != expected) {
            throw conflict("Opening balances changed in another session. Reload before saving.");
        }
    }

    private static ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

}
