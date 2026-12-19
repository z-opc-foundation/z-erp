package com.zifang.z.erp.test;

import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zifang.z.erp.admin.ZErpAdminApplication;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 隔离 H2 库上的 z-erp 真实写入链路验收：HTTP 控制器 -> service -> mapper -> H2，
 * 覆盖 物料/供应商/仓库 -> 采购下单 -> 收货入库 -> 销售下单 -> 发货扣减 -> 库存不足回滚 -> 总览统计。
 */
class ErpIsolatedWriteChainTest {

    private static final String H2_URL =
            "jdbc:h2:mem:zerp_isolated;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE";
    private static ConfigurableApplicationContext context;
    private static int port;
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Configuration
    @MapperScan(basePackages = "com.zifang.z.erp.core.domain.mapper", sqlSessionFactoryRef = "sqlSessionFactoryErp")
    static class H2ErpDataSourceConfig {
        @Bean(name = "dataSourceErp")
        public DataSource dataSourceErp() {
            JdbcDataSource ds = new JdbcDataSource();
            ds.setURL(H2_URL);
            ds.setUser("sa");
            return ds;
        }

        @Bean(name = "sqlSessionFactoryErp")
        public MybatisSqlSessionFactoryBean sqlSessionFactoryErp(DataSource dataSourceErp) throws Exception {
            MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
            factory.setDataSource(dataSourceErp);
            return factory;
        }
    }

    @BeforeAll
    static void start() throws Exception {
        String ddl = Files.readString(Path.of("src/test/resources/h2-schema.sql"), StandardCharsets.UTF_8);
        try (Connection c = DriverManager.getConnection(H2_URL, "sa", "");
             Statement st = c.createStatement()) {
            for (String stmt : ddl.split(";")) {
                if (!stmt.trim().isEmpty()) {
                    st.execute(stmt);
                }
            }
        }
        SpringApplication app = new SpringApplication(ZErpAdminApplication.class, H2ErpDataSourceConfig.class);
        context = app.run(
                "--server.port=0",
                "--spring.main.banner-mode=off",
                "--z.ext.console.enabled=false",
                "--spring.autoconfigure.exclude=com.zifang.z.erp.web.config.ErpModuleDataSource");
        port = ((WebServerApplicationContext) context).getWebServer().getPort();
    }

    @AfterAll
    static void stop() {
        if (context != null) context.close();
    }

    private String base() {
        return "http://127.0.0.1:" + port;
    }

    private HttpResponse<String> request(String method, String path, String json) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base() + path))
                .timeout(Duration.ofSeconds(15));
        if (json == null) {
            b.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            b.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8));
        }
        return HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> json(HttpResponse<String> resp) throws Exception {
        assertEquals(200, resp.statusCode(), resp.body());
        return MAPPER.readValue(resp.body(), Map.class);
    }

    @SuppressWarnings("unchecked")
    private static <T> T data(Map<String, Object> env) {
        assertEquals(Boolean.TRUE, env.get("success"), String.valueOf(env));
        return (T) env.get("data");
    }

    private static long asLong(Object v) {
        return ((Number) v).longValue();
    }

    private static BigDecimal asDecimal(Object v) {
        return new BigDecimal(String.valueOf(v));
    }

    private long stockOf(long warehouseId, long materialId) throws Exception {
        List<Map<String, Object>> list = data(json(request("GET",
                "/api/erp/inventory/list?warehouseId=" + warehouseId + "&materialId=" + materialId, null)));
        if (list.isEmpty()) return 0L;
        return asDecimal(list.get(0).get("quantity")).longValue();
    }

    @Test
    void material_supplier_warehouse_purchase_receive_sales_ship_stock_rollback_dashboard_chain() throws Exception {
        // 1) 新建物料 A（安全库存 10，售价 100，成本 60）与物料 B
        Map<String, Object> m1 = data(json(request("POST", "/api/erp/material/add",
                "{\"code\":\"M-001\",\"name\":\"测试物料A\",\"category\":\"电子\",\"unit\":\"件\",\"price\":100,"
                        + "\"costPrice\":60,\"safetyStock\":10}")));
        long mat1 = asLong(m1.get("id"));
        assertEquals("ENABLED", m1.get("status"));

        Map<String, Object> m2 = data(json(request("POST", "/api/erp/material/add",
                "{\"code\":\"M-002\",\"name\":\"测试物料B\",\"unit\":\"箱\",\"price\":50,\"costPrice\":30}")));
        long mat2 = asLong(m2.get("id"));

        // 物料编码重复应被拒
        Map<String, Object> dupMat = json(request("POST", "/api/erp/material/add",
                "{\"code\":\"M-001\",\"name\":\"重复\"}"));
        assertEquals(Boolean.FALSE, dupMat.get("success"));

        // 2) 新建供应商、仓库
        Map<String, Object> sup = data(json(request("POST", "/api/erp/supplier/add",
                "{\"code\":\"S-001\",\"name\":\"测试供应商\",\"contactName\":\"李四\",\"phone\":\"13900000000\"}")));
        long supplierId = asLong(sup.get("id"));

        Map<String, Object> wh = data(json(request("POST", "/api/erp/warehouse/add",
                "{\"code\":\"W-001\",\"name\":\"主仓库\",\"location\":\"上海\",\"keeper\":\"王五\"}")));
        long warehouseId = asLong(wh.get("id"));

        // 3) 新建采购单（2 行明细：物料A 20 件 @60，物料B 5 箱 @30）
        String purchaseBody = "{\"order\":{\"supplierId\":" + supplierId + ",\"warehouseId\":" + warehouseId
                + ",\"owner\":\"alice\",\"remark\":\"首批采购\"},"
                + "\"items\":[{\"materialId\":" + mat1 + ",\"quantity\":20,\"unitPrice\":60},"
                + "{\"materialId\":" + mat2 + ",\"quantity\":5,\"unitPrice\":30}]}";
        Map<String, Object> purchaseDetail = data(json(request("POST", "/api/erp/purchase/add", purchaseBody)));
        Map<String, Object> purchaseOrder = (Map<String, Object>) purchaseDetail.get("order");
        long purchaseId = asLong(purchaseOrder.get("id"));
        assertEquals("DRAFT", purchaseOrder.get("status"));
        assertNotNull(purchaseOrder.get("orderNo"));
        // 20*60 + 5*30 = 1350
        assertEquals(0, new BigDecimal("1350.00").compareTo(asDecimal(purchaseOrder.get("totalAmount"))));
        List<?> purchaseItems = (List<?>) purchaseDetail.get("items");
        assertEquals(2, purchaseItems.size());

        // 4) 采购收货 -> 库存增加 + IN 流水
        Map<String, Object> received = data(json(request("POST",
                "/api/erp/purchase/receive?id=" + purchaseId + "&operator=alice", null)));
        assertEquals("RECEIVED", ((Map<String, Object>) received.get("order")).get("status"));
        assertEquals(20L, stockOf(warehouseId, mat1));
        assertEquals(5L, stockOf(warehouseId, mat2));
        List<Map<String, Object>> inRecords = data(json(request("GET",
                "/api/erp/inventory/records?warehouseId=" + warehouseId + "&recordType=IN", null)));
        assertEquals(2, inRecords.size());
        // 已收货的采购单不能再次收货，也不能删除
        assertEquals(Boolean.FALSE, json(request("POST", "/api/erp/purchase/receive?id=" + purchaseId, null)).get("success"));
        assertEquals(Boolean.FALSE, json(request("POST", "/api/erp/purchase/delete?id=" + purchaseId, null)).get("success"));

        // 5) 新建销售单（物料A 8 件 @100，物料B 2 箱 @50 = 900）
        String salesBody = "{\"order\":{\"customerName\":\"客户甲\",\"warehouseId\":" + warehouseId
                + ",\"owner\":\"bob\",\"remark\":\"首单\"},"
                + "\"items\":[{\"materialId\":" + mat1 + ",\"quantity\":8},"
                + "{\"materialId\":" + mat2 + ",\"quantity\":2}]}";
        Map<String, Object> salesDetail = data(json(request("POST", "/api/erp/sales/add", salesBody)));
        Map<String, Object> salesOrder = (Map<String, Object>) salesDetail.get("order");
        long salesId = asLong(salesOrder.get("id"));
        assertEquals("DRAFT", salesOrder.get("status"));
        // 默认取物料 price：8*100 + 2*50 = 900
        assertEquals(0, new BigDecimal("900.00").compareTo(asDecimal(salesOrder.get("totalAmount"))));

        // 6) 销售发货 -> 库存扣减 + OUT 流水
        Map<String, Object> shipped = data(json(request("POST",
                "/api/erp/sales/ship?id=" + salesId + "&operator=bob", null)));
        assertEquals("SHIPPED", ((Map<String, Object>) shipped.get("order")).get("status"));
        assertEquals(12L, stockOf(warehouseId, mat1));
        assertEquals(3L, stockOf(warehouseId, mat2));
        List<Map<String, Object>> outRecords = data(json(request("GET",
                "/api/erp/inventory/records?warehouseId=" + warehouseId + "&recordType=OUT", null)));
        assertEquals(2, outRecords.size());

        // 7) 库存不足的销售单：物料A 100 件（库存仅 12）发货应失败，订单保持 DRAFT、库存不变
        String oversellBody = "{\"order\":{\"customerName\":\"客户乙\",\"warehouseId\":" + warehouseId + "},"
                + "\"items\":[{\"materialId\":" + mat1 + ",\"quantity\":100}]}";
        Map<String, Object> oversellDetail = data(json(request("POST", "/api/erp/sales/add", oversellBody)));
        long oversellId = asLong(((Map<String, Object>) oversellDetail.get("order")).get("id"));
        Map<String, Object> shipFail = json(request("POST", "/api/erp/sales/ship?id=" + oversellId, null));
        assertEquals(Boolean.FALSE, shipFail.get("success"));
        assertEquals(400, asLong(shipFail.get("code")));
        assertEquals(12L, stockOf(warehouseId, mat1));
        Map<String, Object> oversellAfter = data(json(request("GET", "/api/erp/sales/get?id=" + oversellId, null)));
        assertEquals("DRAFT", ((Map<String, Object>) oversellAfter.get("order")).get("status"));

        // 8) 多行明细部分不足：第一行够、第二行不够 -> 整体回滚，第一行库存也不得被扣
        String partialBody = "{\"order\":{\"customerName\":\"客户丙\",\"warehouseId\":" + warehouseId + "},"
                + "\"items\":[{\"materialId\":" + mat1 + ",\"quantity\":2},"
                + "{\"materialId\":" + mat2 + ",\"quantity\":999}]}";
        Map<String, Object> partialDetail = data(json(request("POST", "/api/erp/sales/add", partialBody)));
        long partialId = asLong(((Map<String, Object>) partialDetail.get("order")).get("id"));
        assertEquals(Boolean.FALSE, json(request("POST", "/api/erp/sales/ship?id=" + partialId, null)).get("success"));
        assertEquals(12L, stockOf(warehouseId, mat1));

        // 9) 取消 / 删除草稿单
        Map<String, Object> cancelled = data(json(request("POST", "/api/erp/sales/cancel?id=" + oversellId, null)));
        assertEquals("CANCELLED", cancelled.get("status"));
        assertEquals(Boolean.TRUE, json(request("POST", "/api/erp/sales/delete?id=" + partialId, null)).get("success"));

        // 10) 总览统计
        Map<String, Object> stats = data(json(request("GET", "/api/erp/dashboard/stats", null)));
        assertEquals(2L, asLong(stats.get("totalMaterials")));
        assertEquals(1L, asLong(stats.get("totalSuppliers")));
        assertEquals(1L, asLong(stats.get("totalWarehouses")));
        assertEquals(2L, asLong(stats.get("totalInventoryRecords")));
        assertEquals(0, new BigDecimal("15").compareTo(asDecimal(stats.get("totalInventoryQuantity"))));
        // 物料A 库存 12 >= 安全库存 10，不触发低库存预警
        assertEquals(0L, asLong(stats.get("lowStockCount")));
        assertEquals(1L, asLong(stats.get("totalPurchaseOrders")));
        assertEquals(2L, asLong(stats.get("totalSalesOrders")));
        assertEquals(0, new BigDecimal("1350.00").compareTo(asDecimal(stats.get("totalPurchaseAmount"))));

        // 11) 手工出库：库存不足被拒；足够则扣减并记流水
        Map<String, Object> adjFail = json(request("POST", "/api/erp/inventory/stock-out",
                "{\"warehouseId\":" + warehouseId + ",\"materialId\":" + mat1
                        + ",\"quantity\":999,\"remark\":\"盘亏\"}"));
        assertEquals(Boolean.FALSE, adjFail.get("success"));
        Map<String, Object> adjOk = data(json(request("POST", "/api/erp/inventory/stock-out",
                "{\"warehouseId\":" + warehouseId + ",\"materialId\":" + mat1
                        + ",\"quantity\":5,\"remark\":\"盘亏\",\"operator\":\"carol\"}")));
        assertEquals(0, new BigDecimal("7").compareTo(asDecimal(adjOk.get("quantity"))));

        // 12) 有库存的仓库不允许删除
        assertEquals(Boolean.FALSE, json(request("POST", "/api/erp/warehouse/delete?id=" + warehouseId, null)).get("success"));

        // 13) H2 侧直查流水与订单数
        try (Connection c = DriverManager.getConnection(H2_URL, "sa", "");
             Statement st = c.createStatement()) {
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM z_erp_stock_record WHERE ref_type='ADJUST'")) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1));
            }
            try (ResultSet rs = st.executeQuery("SELECT SUM(quantity) FROM z_erp_inventory")) {
                assertTrue(rs.next());
                assertEquals(0, new BigDecimal("10").compareTo(rs.getBigDecimal(1)));
            }
        }
    }
}
