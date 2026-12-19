package com.zifang.z.erp.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zifang.z.erp.core.common.exception.ErpBusinessException;
import com.zifang.z.erp.core.domain.entity.ErpSupplierDO;
import com.zifang.z.erp.core.domain.mapper.ErpSupplierMapper;
import com.zifang.z.erp.core.service.ErpSupplierService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import jakarta.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 供应商服务实现.
 */
@Service
public class ErpSupplierServiceImpl implements ErpSupplierService {

    @Resource
    private ErpSupplierMapper supplierMapper;

    @Override
    public List<ErpSupplierDO> list(String keyword, String status) {
        QueryWrapper<ErpSupplierDO> qw = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like("code", keyword).or().like("name", keyword).or().like("contact_name", keyword));
        }
        if (StringUtils.hasText(status)) {
            qw.eq("status", status);
        }
        qw.orderByDesc("id");
        return supplierMapper.selectList(qw);
    }

    @Override
    public ErpSupplierDO getById(Long id) {
        if (id == null) {
            throw new ErpBusinessException("供应商 ID 不能为空");
        }
        ErpSupplierDO supplier = supplierMapper.selectById(id);
        if (supplier == null) {
            throw new ErpBusinessException(404, "供应商不存在: " + id);
        }
        return supplier;
    }

    @Override
    public ErpSupplierDO create(ErpSupplierDO supplier) {
        if (supplier == null) {
            throw new ErpBusinessException("供应商内容不能为空");
        }
        if (!StringUtils.hasText(supplier.getCode())) {
            throw new ErpBusinessException("供应商编码不能为空");
        }
        if (!StringUtils.hasText(supplier.getName())) {
            throw new ErpBusinessException("供应商名称不能为空");
        }
        Long dup = supplierMapper.selectCount(new QueryWrapper<ErpSupplierDO>().eq("code", supplier.getCode()));
        if (dup != null && dup > 0) {
            throw new ErpBusinessException("供应商编码已存在: " + supplier.getCode());
        }
        if (!StringUtils.hasText(supplier.getStatus())) {
            supplier.setStatus("ENABLED");
        }
        Date now = new Date();
        supplier.setId(null);
        supplier.setCreateTime(now);
        supplier.setUpdateTime(now);
        supplierMapper.insert(supplier);
        return supplier;
    }

    @Override
    public ErpSupplierDO update(Long id, ErpSupplierDO supplier) {
        ErpSupplierDO existing = getById(id);
        if (supplier == null) {
            throw new ErpBusinessException("更新内容不能为空");
        }
        if (supplier.getCode() != null) {
            if (!StringUtils.hasText(supplier.getCode())) {
                throw new ErpBusinessException("供应商编码不能为空");
            }
            Long dup = supplierMapper.selectCount(new QueryWrapper<ErpSupplierDO>()
                    .eq("code", supplier.getCode()).ne("id", id));
            if (dup != null && dup > 0) {
                throw new ErpBusinessException("供应商编码已存在: " + supplier.getCode());
            }
            existing.setCode(supplier.getCode());
        }
        if (supplier.getName() != null) {
            if (!StringUtils.hasText(supplier.getName())) {
                throw new ErpBusinessException("供应商名称不能为空");
            }
            existing.setName(supplier.getName());
        }
        if (supplier.getContactName() != null) existing.setContactName(supplier.getContactName());
        if (supplier.getPhone() != null) existing.setPhone(supplier.getPhone());
        if (supplier.getEmail() != null) existing.setEmail(supplier.getEmail());
        if (supplier.getAddress() != null) existing.setAddress(supplier.getAddress());
        if (supplier.getStatus() != null) existing.setStatus(supplier.getStatus());
        if (supplier.getRemark() != null) existing.setRemark(supplier.getRemark());
        existing.setUpdateTime(new Date());
        supplierMapper.updateById(existing);
        return existing;
    }

    @Override
    public boolean delete(Long id) {
        getById(id);
        return supplierMapper.deleteById(id) > 0;
    }
}
