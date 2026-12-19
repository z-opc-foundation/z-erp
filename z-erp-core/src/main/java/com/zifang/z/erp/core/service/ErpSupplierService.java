package com.zifang.z.erp.core.service;

import com.zifang.z.erp.core.domain.entity.ErpSupplierDO;

import java.util.List;

/**
 * 供应商服务.
 */
public interface ErpSupplierService {

    List<ErpSupplierDO> list(String keyword, String status);

    ErpSupplierDO getById(Long id);

    ErpSupplierDO create(ErpSupplierDO supplier);

    ErpSupplierDO update(Long id, ErpSupplierDO supplier);

    boolean delete(Long id);
}
