package com.fuelstation360.supplier.service;

import java.util.List;
import java.util.Locale;

import com.fuelstation360.supplier.dto.request.SupplierRequest;
import com.fuelstation360.supplier.dto.response.SupplierResponse;
import com.fuelstation360.supplier.mapper.SupplierMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("postgres")
class SupplierServiceImpl implements SupplierService {
    private final SupplierMapper mapper;

    SupplierServiceImpl(SupplierMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public SupplierResponse get(long businessId, long actorId) {
        var supplier = mapper.find(businessId, actorId);
        requireAccess(supplier != null);
        return supplier;
    }

    @Override
    public void update(long businessId, long actorId, SupplierRequest request) {
        requireAccess(mapper.update(businessId, actorId, validate(request, false)) == 1);
    }

    @Override
    public List<SupplierResponse> others(long businessId, long actorId) {
        get(businessId, actorId);
        return mapper.others(businessId, actorId);
    }

    @Override
    public void saveOther(long businessId, long actorId, Long id, SupplierRequest request) {
        var supplier = validate(request, true);
        int saved = id == null ? mapper.createOther(businessId, actorId, supplier)
                : mapper.updateOther(businessId, actorId, id, supplier);
        requireAccess(saved == 1);
    }

    private static SupplierRequest validate(SupplierRequest request, boolean other) {
        String name = optional(request.name());
        String phone = optional(request.phone());
        String email = optional(request.email());
        if (name == null || name.length() > 150) {
            throw invalid("Enter a supplier name of up to 150 characters.");
        }
        if (phone != null && (phone.length() > 30 || !phone.matches("[+(). 0-9-]*[0-9][(). 0-9-]*"))) {
            throw invalid("Enter a valid contact number of up to 30 characters.");
        }
        if (email != null && (email.length() > 254 || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))) {
            throw invalid("Enter a valid email address of up to 254 characters.");
        }
        String category = limited(request.category(), 80, "Category");
        if (other && category == null) {
            throw invalid("Enter a supplier category.");
        }
        String gstin = limited(request.gstin(), 15, "GSTIN");
        if (gstin != null) {
            gstin = gstin.toUpperCase(Locale.ROOT);
            if (!gstin.matches("[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][A-Z0-9]Z[A-Z0-9]")) {
                throw invalid("Enter a valid 15-character GSTIN.");
            }
        }
        return new SupplierRequest(name, phone, email, limited(request.code(), 20, "Supplier code"),
                limited(request.contactPerson(), 150, "Contact person"), gstin,
                limited(request.address(), 350, "Address"), category, !Boolean.FALSE.equals(request.active()));
    }

    private static String limited(String input, int max, String label) {
        String value = optional(input);
        if (value != null && value.length() > max) {
            throw invalid(label + " must be at most " + max + " characters.");
        }
        return value;
    }

    private static ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static String optional(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static void requireAccess(boolean allowed) {
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier configuration is unavailable.");
        }
    }
}
