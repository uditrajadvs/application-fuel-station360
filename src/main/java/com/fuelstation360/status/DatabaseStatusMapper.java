package com.fuelstation360.status;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
interface DatabaseStatusMapper {
    @Select("SELECT 1")
    int ping();
}
