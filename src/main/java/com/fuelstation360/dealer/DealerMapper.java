package com.fuelstation360.dealer;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
interface DealerMapper {
    @Select("""
            SELECT id FROM users
            WHERE id = #{id} AND user_type = 'APPLICATION_ADMIN' AND status = 'ACTIVE'
            FOR SHARE
            """)
    Long lockApplicationAdmin(long id);

    @Select(value = """
            INSERT INTO businesses (business_code, business_name, dealer_code, dealer_name, created_by)
            VALUES (#{dealerCode}, #{dealerName}, #{dealerCode}, #{dealerName}, #{adminId})
            RETURNING id
            """, affectData = true)
    long createBusiness(@Param("dealerCode") String dealerCode, @Param("dealerName") String dealerName,
            @Param("adminId") long adminId);

    @Select(value = """
            INSERT INTO users (business_id, username, password_hash, email, user_type, status)
            VALUES (#{businessId}, #{username}, #{hash}, #{email}, 'BUSINESS_USER', 'ACTIVE')
            RETURNING id
            """, affectData = true)
    long createOwner(@Param("businessId") long businessId, @Param("username") String username,
            @Param("hash") String hash, @Param("email") String email);

    @Insert("""
            INSERT INTO user_roles (user_id, role_id, assigned_by)
            SELECT #{userId}, id, #{adminId} FROM roles WHERE role_code = 'OWNER' AND is_active
            """)
    int assignOwner(@Param("userId") long userId, @Param("adminId") long adminId);

    String OWNED_BUSINESS = """
            SELECT u.business_id FROM users u
            JOIN user_roles ur ON ur.user_id = u.id
            JOIN roles r ON r.id = ur.role_id AND r.role_code = 'OWNER' AND r.is_active
            WHERE u.id = #{userId} AND u.user_type = 'BUSINESS_USER' AND u.status = 'ACTIVE'
            """;

    @Select("""
            SELECT id, business_name AS "businessName", dealer_code AS "dealerCode",
                dealer_name AS "dealerName", address, city, state, pin_code AS "pinCode",
                contact_number AS "contactNumber", email, primary_omc_name AS "primaryOmcName", status
            FROM businesses WHERE id = (
            """ + OWNED_BUSINESS + ")")
    Profile profile(@Param("userId") long userId);

    @Update("""
            UPDATE businesses SET business_name = #{profile.businessName}, address = #{profile.address},
                city = #{profile.city}, state = #{profile.state}, pin_code = #{profile.pinCode},
                contact_number = #{profile.contactNumber}, email = #{profile.email},
                primary_omc_name = #{profile.primaryOmcName},
                status = CASE WHEN status = 'DRAFT' THEN 'CONFIGURED' ELSE status END
            WHERE id = (
            """ + OWNED_BUSINESS + ")")
    int updateProfile(@Param("userId") long userId, @Param("profile") DealerController.ProfileInput profile);

    record Profile(long id, String businessName, String dealerCode, String dealerName, String address,
            String city, String state, String pinCode, String contactNumber, String email,
            String primaryOmcName, String status) {}
}
