package com.zifang.z.erp.core.domain.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zifang.z.erp.core.domain.entity.ErpInventoryDO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * ErpInventory Mapper.
 */
public interface ErpInventoryMapper extends BaseMapper<ErpInventoryDO> {

    /**
     * 当前读 + 行锁：必须用锁定读，避免 MySQL REPEATABLE_READ 下读到事务早先快照导致覆盖写。
     * 依赖唯一键 uk_inventory_warehouse_material(warehouse_id, material_id)。
     */
    @Select("SELECT id, warehouse_id AS warehouseId, material_id AS materialId, quantity, "
            + "create_time AS createTime, update_time AS updateTime "
            + "FROM z_erp_inventory WHERE warehouse_id = #{warehouseId} AND material_id = #{materialId} FOR UPDATE")
    ErpInventoryDO selectForUpdate(@Param("warehouseId") Long warehouseId, @Param("materialId") Long materialId);
}
