package com.zifang.z.erp.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zifang.z.erp.core.common.exception.ErpBusinessException;
import com.zifang.z.erp.core.domain.entity.ErpMaterialDO;
import com.zifang.z.erp.core.domain.mapper.ErpMaterialMapper;
import com.zifang.z.erp.core.service.ErpMaterialService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import jakarta.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 物料服务实现.
 */
@Service
public class ErpMaterialServiceImpl implements ErpMaterialService {

    @Resource
    private ErpMaterialMapper materialMapper;

    @Override
    public List<ErpMaterialDO> list(String keyword, String category, String status) {
        QueryWrapper<ErpMaterialDO> qw = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like("code", keyword).or().like("name", keyword).or().like("spec", keyword));
        }
        if (StringUtils.hasText(category)) {
            qw.eq("category", category);
        }
        if (StringUtils.hasText(status)) {
            qw.eq("status", status);
        }
        qw.orderByDesc("id");
        return materialMapper.selectList(qw);
    }

    @Override
    public ErpMaterialDO getById(Long id) {
        if (id == null) {
            throw new ErpBusinessException("物料 ID 不能为空");
        }
        ErpMaterialDO material = materialMapper.selectById(id);
        if (material == null) {
            throw new ErpBusinessException(404, "物料不存在: " + id);
        }
        return material;
    }

    @Override
    public ErpMaterialDO create(ErpMaterialDO material) {
        if (material == null) {
            throw new ErpBusinessException("物料内容不能为空");
        }
        if (!StringUtils.hasText(material.getCode())) {
            throw new ErpBusinessException("物料编码不能为空");
        }
        if (!StringUtils.hasText(material.getName())) {
            throw new ErpBusinessException("物料名称不能为空");
        }
        Long dup = materialMapper.selectCount(new QueryWrapper<ErpMaterialDO>().eq("code", material.getCode()));
        if (dup != null && dup > 0) {
            throw new ErpBusinessException("物料编码已存在: " + material.getCode());
        }
        if (!StringUtils.hasText(material.getStatus())) {
            material.setStatus("ENABLED");
        }
        Date now = new Date();
        material.setId(null);
        material.setCreateTime(now);
        material.setUpdateTime(now);
        materialMapper.insert(material);
        return material;
    }

    @Override
    public ErpMaterialDO update(Long id, ErpMaterialDO material) {
        ErpMaterialDO existing = getById(id);
        if (material == null) {
            throw new ErpBusinessException("更新内容不能为空");
        }
        if (material.getCode() != null) {
            if (!StringUtils.hasText(material.getCode())) {
                throw new ErpBusinessException("物料编码不能为空");
            }
            Long dup = materialMapper.selectCount(new QueryWrapper<ErpMaterialDO>()
                    .eq("code", material.getCode()).ne("id", id));
            if (dup != null && dup > 0) {
                throw new ErpBusinessException("物料编码已存在: " + material.getCode());
            }
            existing.setCode(material.getCode());
        }
        if (material.getName() != null) {
            if (!StringUtils.hasText(material.getName())) {
                throw new ErpBusinessException("物料名称不能为空");
            }
            existing.setName(material.getName());
        }
        if (material.getCategory() != null) existing.setCategory(material.getCategory());
        if (material.getSpec() != null) existing.setSpec(material.getSpec());
        if (material.getUnit() != null) existing.setUnit(material.getUnit());
        if (material.getPrice() != null) existing.setPrice(material.getPrice());
        if (material.getCostPrice() != null) existing.setCostPrice(material.getCostPrice());
        if (material.getSafetyStock() != null) existing.setSafetyStock(material.getSafetyStock());
        if (material.getStatus() != null) existing.setStatus(material.getStatus());
        if (material.getRemark() != null) existing.setRemark(material.getRemark());
        existing.setUpdateTime(new Date());
        materialMapper.updateById(existing);
        return existing;
    }

    @Override
    public boolean delete(Long id) {
        getById(id);
        return materialMapper.deleteById(id) > 0;
    }
}
