package com.fuelstation360.equipment;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import com.fuelstation360.auth.SessionUser;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Profile("postgres")
@RestController
@RequestMapping("/api/v1/businesses/{businessId}/equipment")
class EquipmentController {
    private final EquipmentMapper equipment;

    EquipmentController(EquipmentMapper equipment) {
        this.equipment = equipment;
    }

    @GetMapping
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ResponseEntity<Configuration> configuration(@PathVariable long businessId,
            @AuthenticationPrincipal SessionUser owner) {
        requireOwner(businessId, owner);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Configuration(
                equipment.products(), equipment.tanks(businessId), equipment.dispensers(businessId),
                equipment.nozzles(businessId)));
    }

    @PostMapping("/tanks")
    @ResponseStatus(HttpStatus.CREATED)
    void addTank(@PathVariable long businessId, @AuthenticationPrincipal SessionUser owner,
            @RequestBody TankInput input) {
        requireOwner(businessId, owner);
        TankInput tank = tank(input);
        save(() -> equipment.addTank(businessId, tank), "Select a valid fuel type.");
    }

    @PutMapping("/tanks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void editTank(@PathVariable long businessId, @PathVariable long id,
            @AuthenticationPrincipal SessionUser owner, @RequestBody TankInput input) {
        requireOwner(businessId, owner);
        TankInput tank = tank(input);
        save(() -> requireUpdated(equipment.editTank(businessId, id, tank)),
                "Choose a valid fuel type. Tanks with nozzle assignments retain their original fuel type.");
    }

    @PostMapping("/dispensers")
    @ResponseStatus(HttpStatus.CREATED)
    void addDispenser(@PathVariable long businessId, @AuthenticationPrincipal SessionUser owner,
            @RequestBody DispenserInput input) {
        requireOwner(businessId, owner);
        String code = code(input.code());
        save(() -> equipment.addDispenser(businessId, code), "Could not save this dispenser.");
    }

    @PutMapping("/dispensers/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void editDispenser(@PathVariable long businessId, @PathVariable long id,
            @AuthenticationPrincipal SessionUser owner, @RequestBody DispenserInput input) {
        requireOwner(businessId, owner);
        String code = code(input.code());
        save(() -> requireUpdated(equipment.editDispenser(businessId, id, code)), "Could not save this dispenser.");
    }

    @PostMapping("/nozzles")
    @ResponseStatus(HttpStatus.CREATED)
    void addNozzle(@PathVariable long businessId, @AuthenticationPrincipal SessionUser owner,
            @RequestBody NozzleInput input) {
        requireOwner(businessId, owner);
        NozzleInput nozzle = nozzle(input);
        save(() -> equipment.addNozzle(businessId, nozzle),
                "Choose an active tank with the same fuel type and, if provided, a dispenser at this pump.");
    }

    @PutMapping("/nozzles/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void editNozzle(@PathVariable long businessId, @PathVariable long id,
            @AuthenticationPrincipal SessionUser owner, @RequestBody NozzleInput input) {
        requireOwner(businessId, owner);
        NozzleInput nozzle = nozzle(input);
        save(() -> requireUpdated(equipment.editNozzle(businessId, id, nozzle)),
                "Choose an active tank with the same fuel type and, if provided, a dispenser at this pump.");
    }

    private void requireOwner(long businessId, SessionUser owner) {
        if (!equipment.owns(businessId, owner.id())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipment configuration is unavailable.");
        }
    }

    private static void requireUpdated(int updated) {
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipment record is unavailable.");
        }
    }

    private static void save(Runnable action, String invalidReferences) {
        try {
            action.run();
        } catch (DuplicateKeyException duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This equipment code is already in use at this pump.");
        } catch (DataIntegrityViolationException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, invalidReferences);
        }
    }

    private static TankInput tank(TankInput input) {
        BigDecimal capacity = input.capacityLitres();
        if (input.productId() <= 0 || capacity == null || capacity.signum() <= 0
                || capacity.stripTrailingZeros().scale() > 3
                || capacity.compareTo(new BigDecimal("999999999.999")) > 0 || input.active() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Select a fuel type and status. Enter a positive capacity with up to three decimal places.");
        }
        return new TankInput(code(input.code()), input.productId(), capacity, input.active());
    }

    private static NozzleInput nozzle(NozzleInput input) {
        if (input.productId() <= 0 || input.tankId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a fuel type and source tank.");
        }
        if (input.dispenserId() != null && input.dispenserId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a valid dispenser or leave it unassigned.");
        }
        return new NozzleInput(code(input.code()), input.dispenserId(), input.productId(), input.tankId());
    }

    private static String code(String input) {
        if (input == null || !input.strip().matches("[A-Za-z0-9][A-Za-z0-9 _.-]{0,49}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Enter a code up to 50 characters using letters, numbers, spaces, periods, underscores, or hyphens.");
        }
        return input.strip().toUpperCase(Locale.ROOT);
    }

    record Configuration(List<EquipmentMapper.Product> products, List<EquipmentMapper.Tank> tanks,
            List<EquipmentMapper.Dispenser> dispensers, List<EquipmentMapper.Nozzle> nozzles) {}
    record TankInput(String code, long productId, BigDecimal capacityLitres, Boolean active) {}
    record DispenserInput(String code) {}
    record NozzleInput(String code, Long dispenserId, long productId, long tankId) {}
}
