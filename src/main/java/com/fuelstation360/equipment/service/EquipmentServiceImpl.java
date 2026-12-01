package com.fuelstation360.equipment.service;

import java.math.BigDecimal;
import java.util.Locale;

import com.fuelstation360.equipment.dto.request.EquipmentRequest.DispenserInput;
import com.fuelstation360.equipment.dto.request.EquipmentRequest.NozzleInput;
import com.fuelstation360.equipment.dto.request.EquipmentRequest.TankInput;
import com.fuelstation360.equipment.dto.response.EquipmentResponse.Configuration;
import com.fuelstation360.equipment.mapper.EquipmentMapper;

import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Profile("postgres")
@Service
public class EquipmentServiceImpl implements EquipmentService {
    private final EquipmentMapper equipment;

    public EquipmentServiceImpl(EquipmentMapper equipment) {
        this.equipment = equipment;
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Configuration configuration(long businessId, long actorId) {
        requireOwner(businessId, actorId);
        return new Configuration(
                equipment.products(), equipment.tanks(businessId), equipment.dispensers(businessId),
                equipment.nozzles(businessId));
    }

    @Override
    public void addTank(long businessId, long actorId, TankInput input) {
        requireOwner(businessId, actorId);
        TankInput tank = tank(input);
        save(() -> equipment.addTank(businessId, tank), "Select a valid fuel type.");
    }

    @Override
    public void editTank(long businessId, long id, long actorId, TankInput input) {
        requireOwner(businessId, actorId);
        TankInput tank = tank(input);
        save(() -> requireUpdated(equipment.editTank(businessId, id, tank)),
                "Choose a valid fuel type. Tanks with nozzle assignments retain their original fuel type.");
    }

    @Override
    public void addDispenser(long businessId, long actorId, DispenserInput input) {
        requireOwner(businessId, actorId);
        String code = code(input.code());
        save(() -> equipment.addDispenser(businessId, code), "Could not save this dispenser.");
    }

    @Override
    public void editDispenser(long businessId, long id, long actorId, DispenserInput input) {
        requireOwner(businessId, actorId);
        String code = code(input.code());
        save(() -> requireUpdated(equipment.editDispenser(businessId, id, code)), "Could not save this dispenser.");
    }

    @Override
    public void addNozzle(long businessId, long actorId, NozzleInput input) {
        requireOwner(businessId, actorId);
        NozzleInput nozzle = nozzle(input);
        save(() -> equipment.addNozzle(businessId, nozzle),
                "Choose an active tank with the same fuel type and, if provided, a dispenser at this pump.");
    }

    @Override
    public void editNozzle(long businessId, long id, long actorId, NozzleInput input) {
        requireOwner(businessId, actorId);
        NozzleInput nozzle = nozzle(input);
        save(() -> requireUpdated(equipment.editNozzle(businessId, id, nozzle)),
                "Choose an active tank with the same fuel type and, if provided, a dispenser at this pump.");
    }

    private void requireOwner(long businessId, long actorId) {
        if (!equipment.owns(businessId, actorId)) {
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
}
