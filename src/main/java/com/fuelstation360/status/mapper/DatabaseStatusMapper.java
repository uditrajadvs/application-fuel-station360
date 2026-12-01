package com.fuelstation360.status.mapper;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DatabaseStatusMapper {
    int ping();
}
