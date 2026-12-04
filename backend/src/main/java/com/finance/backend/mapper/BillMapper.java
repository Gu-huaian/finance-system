package com.finance.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.finance.backend.entity.Bill;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BillMapper extends BaseMapper<Bill> {
}