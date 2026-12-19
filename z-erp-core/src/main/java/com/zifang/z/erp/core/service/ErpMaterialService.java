package com.zifang.z.erp.core.service;

import com.zifang.z.erp.core.domain.entity.ErpMaterialDO;

import java.util.List;

/**
 * 物料服务.
 */
public interface ErpMaterialService {

    List<ErpMaterialDO> list(String keyword, String category, String status);

    ErpMaterialDO getById(Long id);

    ErpMaterialDO create(ErpMaterialDO material);

    ErpMaterialDO update(Long id, ErpMaterialDO material);

    boolean delete(Long id);
}
