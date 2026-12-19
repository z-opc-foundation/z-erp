package com.zifang.z.erp.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zifang.z.erp.core.common.exception.ErpBusinessException;
import com.zifang.z.erp.core.domain.entity.ErpInventoryDO;
import com.zifang.z.erp.core.domain.entity.ErpWarehouseDO;
import com.zifang.z.erp.core.domain.mapper.ErpInventoryMapper;
import com.zifang.z.erp.core.domain.mapper.ErpWarehouseMapper;
import com.zifang.z.erp.core.service.ErpWarehouseService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import jakarta.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 仓库服务实现.
 */
@Service
public class ErpWarehouseServiceImpl implements ErpWarehouseService {

    @Resource
    private ErpWarehouseMapper warehouseMapper;
    @Resource
    private ErpInventoryMapper inventoryMapper;

    @Override
    public List<ErpWarehouseDO> list(String keyword, String status) {
        QueryWrapper<ErpWarehouseDO> qw = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like("code", keyword).or().like("name", keyword).or().like("location", keyword));
        }
        if (StringUtils.hasText(status)) {
            qw.eq("status", status);
        }
        qw.orderByDesc("id");
        return warehouseMapper.selectList(qw);
    }

    @Override
    public ErpWarehouseDO getById(Long id) {
        if (id == null) {
            throw new ErpBusinessException("仓库 ID 不能为空");
        }
        ErpWarehouseDO warehouse = warehouseMapper.selectById(id);
        if (warehouse == null) {
            throw new ErpBusinessException(404, "仓库不存在: " + id);
        }
        return warehouse;
    }

    @Override
    public ErpWarehouseDO create(ErpWarehouseDO warehouse) {
        if (warehouse == null) {
            throw new ErpBusinessException("仓库内容不能为空");
        }
        if (!StringUtils.hasText(warehouse.getCode())) {
            throw new ErpBusinessException("仓库编码不能为空");
        }
        if (!StringUtils.hasText(warehouse.getName())) {
            throw new ErpBusinessException("仓库名称不能为空");
        }
        Long dup = warehouseMapper.selectCount(new QueryWrapper<ErpWarehouseDO>().eq("code", warehouse.getCode()));
        if (dup != null && dup > 0) {
            throw new ErpBusinessException("仓库编码已存在: " + warehouse.getCode());
        }
        if (!StringUtils.hasText(warehouse.getStatus())) {
            warehouse.setStatus("ENABLED");
        }
        Date now = new Date();
        warehouse.setId(null);
        warehouse.setCreateTime(now);
        warehouse.setUpdateTime(now);
        warehouseMapper.insert(warehouse);
        return warehouse;
    }

    @Override
    public ErpWarehouseDO update(Long id, ErpWarehouseDO warehouse) {
        ErpWarehouseDO existing = getById(id);
        if (warehouse == null) {
            throw new ErpBusinessException("更新内容不能为空");
        }
        if (warehouse.getCode() != null) {
            if (!StringUtils.hasText(warehouse.getCode())) {
                throw new ErpBusinessException("仓库编码不能为空");
            }
            Long dup = warehouseMapper.selectCount(new QueryWrapper<ErpWarehouseDO>()
                    .eq("code", warehouse.getCode()).ne("id", id));
            if (dup != null && dup > 0) {
                throw new ErpBusinessException("仓库编码已存在: " + warehouse.getCode());
            }
            existing.setCode(warehouse.getCode());
        }
        if (warehouse.getName() != null) {
            if (!StringUtils.hasText(warehouse.getName())) {
                throw new ErpBusinessException("仓库名称不能为空");
            }
            existing.setName(warehouse.getName());
        }
        if (warehouse.getLocation() != null) existing.setLocation(warehouse.getLocation());
        if (warehouse.getKeeper() != null) existing.setKeeper(warehouse.getKeeper());
        if (warehouse.getStatus() != null) existing.setStatus(warehouse.getStatus());
        if (warehouse.getRemark() != null) existing.setRemark(warehouse.getRemark());
        existing.setUpdateTime(new Date());
        warehouseMapper.updateById(existing);
        return existing;
    }

    @Override
    public boolean delete(Long id) {
        getById(id);
        Long inv = inventoryMapper.selectCount(new QueryWrapper<ErpInventoryDO>().eq("warehouse_id", id));
        if (inv != null && inv > 0) {
            throw new ErpBusinessException("仓库下仍有库存记录，无法删除");
        }
        return warehouseMapper.deleteById(id) > 0;
    }
}
