package com.zifang.z.erp.core.domain.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zifang.z.erp.core.domain.entity.ErpMaterialDO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * ErpMaterial Mapper.
 */
public interface ErpMaterialMapper extends BaseMapper<ErpMaterialDO> {

    /**
     * 按物料行加锁：库存行不存在（首次入库）时无法锁库存行，用物料行做串行化互斥，
     * 保证同物料的“读当前库存→校验→写入”不会并发穿透（防止超卖 / 重复建库存行）。
     */
    @Select("SELECT id FROM z_erp_material WHERE id = #{id} FOR UPDATE")
    Long selectIdForUpdate(@Param("id") Long id);
}
