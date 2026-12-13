package com.example.vacct.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import com.example.vacct.dto.IssueReq;

@Mapper
public interface VirtualAccountMapper {

    @Select("SELECT 'VA' || LPAD(SEQ_VACCT.NEXTVAL, 10, '0') FROM DUAL")
    String nextAccountNo();

    int insertAccount(IssueReq req);

    int updateStatus(@Param("acctNo") String acctNo, @Param("status") String status);

    List<String> selectByCourt(@Param("courtCode") String courtCode);

    int deleteOld();
}
