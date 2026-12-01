package com.fuelstation360.equipment.service;

import com.fuelstation360.equipment.dto.request.EquipmentRequest.DispenserInput;
import com.fuelstation360.equipment.dto.request.EquipmentRequest.NozzleInput;
import com.fuelstation360.equipment.dto.request.EquipmentRequest.TankInput;
import com.fuelstation360.equipment.dto.response.EquipmentResponse.Configuration;

public interface EquipmentService {
    Configuration configuration(long businessId, long actorId);
    void addTank(long businessId, long actorId, TankInput input);
    void editTank(long businessId, long id, long actorId, TankInput input);
    void addDispenser(long businessId, long actorId, DispenserInput input);
    void editDispenser(long businessId, long id, long actorId, DispenserInput input);
    void addNozzle(long businessId, long actorId, NozzleInput input);
    void editNozzle(long businessId, long id, long actorId, NozzleInput input);
}
