package com.fuelstation360.equipment;

import java.math.BigDecimal;
import java.util.List;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
interface EquipmentMapper {
    @Select("""
            SELECT EXISTS (
                SELECT 1 FROM users u
                JOIN user_roles ur ON ur.user_id = u.id
                JOIN roles r ON r.id = ur.role_id
                WHERE u.id = #{userId} AND u.business_id = #{businessId}
                  AND u.status = 'ACTIVE' AND u.user_type = 'BUSINESS_USER'
                  AND r.role_code = 'OWNER' AND r.is_active
            )
            """)
    boolean owns(@Param("businessId") long businessId, @Param("userId") long userId);

    @Select("SELECT id, name FROM fuel_products ORDER BY id")
    List<Product> products();

    @Select("""
            SELECT id, code, product_id AS "productId", capacity_litres AS "capacityLitres", active
            FROM storage_tanks WHERE business_id = #{businessId} ORDER BY code
            """)
    List<Tank> tanks(long businessId);

    @Select("""
            SELECT d.id, d.code, count(n.id) AS "nozzleCount" FROM dispensers d
            LEFT JOIN nozzles n ON n.business_id = d.business_id AND n.dispenser_id = d.id
            WHERE d.business_id = #{businessId} GROUP BY d.id ORDER BY d.code
            """)
    List<Dispenser> dispensers(long businessId);

    @Select("""
            SELECT id, code, dispenser_id AS "dispenserId", product_id AS "productId", tank_id AS "tankId"
            FROM nozzles WHERE business_id = #{businessId} ORDER BY code
            """)
    List<Nozzle> nozzles(long businessId);

    @Insert("""
            INSERT INTO storage_tanks (business_id, code, product_id, capacity_litres, active)
            VALUES (#{businessId}, #{tank.code}, #{tank.productId}, #{tank.capacityLitres}, #{tank.active})
            """)
    void addTank(@Param("businessId") long businessId, @Param("tank") EquipmentController.TankInput tank);

    @Update("""
            UPDATE storage_tanks SET code = #{tank.code}, product_id = #{tank.productId},
                capacity_litres = #{tank.capacityLitres}, active = #{tank.active}
            WHERE business_id = #{businessId} AND id = #{id}
            """)
    int editTank(@Param("businessId") long businessId, @Param("id") long id,
            @Param("tank") EquipmentController.TankInput tank);

    @Insert("INSERT INTO dispensers (business_id, code) VALUES (#{businessId}, #{code})")
    void addDispenser(@Param("businessId") long businessId, @Param("code") String code);

    @Update("UPDATE dispensers SET code = #{code} WHERE business_id = #{businessId} AND id = #{id}")
    int editDispenser(@Param("businessId") long businessId, @Param("id") long id, @Param("code") String code);

    @Insert("""
            INSERT INTO nozzles (business_id, code, dispenser_id, product_id, tank_id)
            VALUES (#{businessId}, #{nozzle.code}, #{nozzle.dispenserId,jdbcType=BIGINT}, #{nozzle.productId}, #{nozzle.tankId})
            """)
    void addNozzle(@Param("businessId") long businessId, @Param("nozzle") EquipmentController.NozzleInput nozzle);

    @Update("""
            UPDATE nozzles SET code = #{nozzle.code}, dispenser_id = #{nozzle.dispenserId,jdbcType=BIGINT},
                product_id = #{nozzle.productId}, tank_id = #{nozzle.tankId}
            WHERE business_id = #{businessId} AND id = #{id}
            """)
    int editNozzle(@Param("businessId") long businessId, @Param("id") long id,
            @Param("nozzle") EquipmentController.NozzleInput nozzle);

    record Product(long id, String name) {}
    record Tank(long id, String code, long productId, BigDecimal capacityLitres, boolean active) {}
    record Dispenser(long id, String code, long nozzleCount) {}
    record Nozzle(long id, String code, Long dispenserId, long productId, long tankId) {}
}
