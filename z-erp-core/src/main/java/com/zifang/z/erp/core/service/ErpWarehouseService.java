package com.zifang.z.erp.core.service;

import com.zifang.z.erp.core.domain.entity.ErpWarehouseDO;

import java.util.List;

/**
 * 仓库服务.
 */
public interface ErpWarehouseService {

    List<ErpWarehouseDO> list(String keyword, String status);

    ErpWarehouseDO getById(Long id);

    ErpWarehouseDO create(ErpWarehouseDO warehouse);

    ErpWarehouseDO update(Long id, ErpWarehouseDO warehouse);

    boolean delete(Long id);
}
