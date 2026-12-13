package com.testmanager.system;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SystemMapper {

    /** Simple round-trip to Oracle: DB time, connected schema and PDB name. */
    DbStatus selectDbStatus();
}
