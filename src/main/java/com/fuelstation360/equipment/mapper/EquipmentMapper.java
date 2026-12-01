package com.fuelstation360.equipment.mapper;

import java.util.List;

import com.fuelstation360.equipment.dto.request.EquipmentRequest.NozzleInput;
import com.fuelstation360.equipment.dto.request.EquipmentRequest.TankInput;
import com.fuelstation360.equipment.dto.response.EquipmentResponse.Dispenser;
import com.fuelstation360.equipment.dto.response.EquipmentResponse.Nozzle;
import com.fuelstation360.equipment.dto.response.EquipmentResponse.Product;
import com.fuelstation360.equipment.dto.response.EquipmentResponse.Tank;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface EquipmentMapper {
    boolean owns(@Param("businessId") long businessId, @Param("userId") long userId);

    List<Product> products();

    List<Tank> tanks(long businessId);

    List<Dispenser> dispensers(long businessId);

    List<Nozzle> nozzles(long businessId);

    void addTank(@Param("businessId") long businessId, @Param("tank") TankInput tank);

    int editTank(@Param("businessId") long businessId, @Param("id") long id,
            @Param("tank") TankInput tank);

    void addDispenser(@Param("businessId") long businessId, @Param("code") String code);

    int editDispenser(@Param("businessId") long businessId, @Param("id") long id, @Param("code") String code);

    void addNozzle(@Param("businessId") long businessId, @Param("nozzle") NozzleInput nozzle);

    int editNozzle(@Param("businessId") long businessId, @Param("id") long id,
            @Param("nozzle") NozzleInput nozzle);

}
