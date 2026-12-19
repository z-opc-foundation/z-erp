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

    @Test
    void purchase_return_sales_return_transfer_stocktake_chain_through_http() throws Exception {
        // 1) 物料 / 供应商 / 两个仓库
        Map<String, Object> mat = data(json(request("POST", "/api/erp/material/add",
                "{\"code\":\"MR-001\",\"name\":\"退回测试物料\",\"unit\":\"件\",\"price\":20,\"costPrice\":10}")));
        long matId = asLong(mat.get("id"));
        Map<String, Object> sup = data(json(request("POST", "/api/erp/supplier/add",
                "{\"code\":\"SR-001\",\"name\":\"退回测试供应商\"}")));
        long supId = asLong(sup.get("id"));
        Map<String, Object> whA = data(json(request("POST", "/api/erp/warehouse/add",
                "{\"code\":\"WR-A\",\"name\":\"退回源仓\"}")));
        long whAId = asLong(whA.get("id"));
        Map<String, Object> whB = data(json(request("POST", "/api/erp/warehouse/add",
                "{\"code\":\"WR-B\",\"name\":\"退回目标仓\"}")));
        long whBId = asLong(whB.get("id"));

        try {
            // 2) 采购入库 10 件到 whA
            String poBody = "{\"order\":{\"supplierId\":" + supId + ",\"warehouseId\":" + whAId + ",\"owner\":\"alice\"},"
                    + "\"items\":[{\"materialId\":" + matId + ",\"quantity\":10,\"unitPrice\":10}]}";
            Map<String, Object> poDetail = data(json(request("POST", "/api/erp/purchase/add", poBody)));
            long poId = asLong(((Map<String, Object>) poDetail.get("order")).get("id"));
            data(json(request("POST", "/api/erp/purchase/receive?id=" + poId + "&operator=alice", null)));
            assertEquals(10L, stockOf(whAId, matId));

            // 3) 采购退货：草稿 -> 退货出库扣库存
            String prBody = "{\"order\":{\"supplierId\":" + supId + ",\"warehouseId\":" + whAId
                    + ",\"orderId\":" + poId + ",\"owner\":\"alice\"},"
                    + "\"items\":[{\"materialId\":" + matId + ",\"quantity\":3,\"unitPrice\":10}]}";
            Map<String, Object> prDetail = data(json(request("POST", "/api/erp/purchase-return/add", prBody)));
            Map<String, Object> pr = (Map<String, Object>) prDetail.get("order");
            long prId = asLong(pr.get("id"));
            assertEquals("DRAFT", pr.get("status"));
            assertNotNull(pr.get("returnNo"));
            assertEquals(0, new BigDecimal("30.00").compareTo(asDecimal(pr.get("totalAmount"))));
            Map<String, Object> prOut = data(json(request("POST",
                    "/api/erp/purchase-return/return-out?id=" + prId + "&operator=alice", null)));
            assertEquals("RETURNED", ((Map<String, Object>) prOut.get("order")).get("status"));
            assertNotNull(((Map<String, Object>) prOut.get("order")).get("returnedTime"));
            assertEquals(7L, stockOf(whAId, matId));
            // 已退货不能重复出库、不能删除；存在 PURCHASE_RETURN 流水
            assertEquals(Boolean.FALSE, json(request("POST", "/api/erp/purchase-return/return-out?id=" + prId, null)).get("success"));
            assertEquals(Boolean.FALSE, json(request("POST", "/api/erp/purchase-return/delete?id=" + prId, null)).get("success"));
            List<Map<String, Object>> prRecords = data(json(request("GET",
                    "/api/erp/inventory/records?warehouseId=" + whAId + "&recordType=OUT", null)));
            assertTrue(prRecords.stream().anyMatch(r -> "PURCHASE_RETURN".equals(r.get("refType")) && asLong(r.get("refId")) == prId));

            // 4) 采购退货库存不足：出库失败，库存不变、单据仍 DRAFT；可取消并删除
            String prOverBody = "{\"order\":{\"supplierId\":" + supId + ",\"warehouseId\":" + whAId + "},"
                    + "\"items\":[{\"materialId\":" + matId + ",\"quantity\":99,\"unitPrice\":10}]}";
            Map<String, Object> prOverDetail = data(json(request("POST", "/api/erp/purchase-return/add", prOverBody)));
            long prOverId = asLong(((Map<String, Object>) prOverDetail.get("order")).get("id"));
            Map<String, Object> prOverFail = json(request("POST", "/api/erp/purchase-return/return-out?id=" + prOverId, null));
            assertEquals(Boolean.FALSE, prOverFail.get("success"));
            assertEquals(400, asLong(prOverFail.get("code")));
            assertEquals(7L, stockOf(whAId, matId));
            Map<String, Object> prOverAfter = data(json(request("GET",
                    "/api/erp/purchase-return/get?id=" + prOverId, null)));
            assertEquals("DRAFT", ((Map<String, Object>) prOverAfter.get("order")).get("status"));
            Map<String, Object> prOverCancelled = data(json(request("POST", "/api/erp/purchase-return/cancel?id=" + prOverId, null)));
            assertEquals("CANCELLED", prOverCancelled.get("status"));

            // 5) 销售退货：草稿 -> 退货入库加库存
            String srBody = "{\"order\":{\"customerName\":\"退回客户\",\"warehouseId\":" + whAId + ",\"owner\":\"bob\"},"
                    + "\"items\":[{\"materialId\":" + matId + ",\"quantity\":4}]}";
            Map<String, Object> srDetail = data(json(request("POST", "/api/erp/sales-return/add", srBody)));
            Map<String, Object> sr = (Map<String, Object>) srDetail.get("order");
            long srId = asLong(sr.get("id"));
            assertEquals("DRAFT", sr.get("status"));
            // 默认取物料售价：4*20=80
            assertEquals(0, new BigDecimal("80.00").compareTo(asDecimal(sr.get("totalAmount"))));
            Map<String, Object> srIn = data(json(request("POST",
                    "/api/erp/sales-return/return-in?id=" + srId + "&operator=bob", null)));
            assertEquals("RETURNED", ((Map<String, Object>) srIn.get("order")).get("status"));
            assertEquals(11L, stockOf(whAId, matId));
            assertEquals(Boolean.FALSE, json(request("POST", "/api/erp/sales-return/return-in?id=" + srId, null)).get("success"));
            List<Map<String, Object>> srRecords = data(json(request("GET",
                    "/api/erp/inventory/records?warehouseId=" + whAId + "&recordType=IN", null)));
            assertTrue(srRecords.stream().anyMatch(r -> "SALE_RETURN".equals(r.get("refType")) && asLong(r.get("refId")) == srId));
            // 草稿销售退货可取消删除
            Map<String, Object> srDraft = data(json(request("POST", "/api/erp/sales-return/add", srBody)));
            long srDraftId = asLong(((Map<String, Object>) srDraft.get("order")).get("id"));
            Map<String, Object> srDraftCancelled = data(json(request("POST", "/api/erp/sales-return/cancel?id=" + srDraftId, null)));
            assertEquals("CANCELLED", srDraftCancelled.get("status"));

            // 6) 库存调拨：同仓被拒；源仓 -> 目标仓
            String trSame = "{\"transfer\":{\"fromWarehouseId\":" + whAId + ",\"toWarehouseId\":" + whAId + "},"
                    + "\"items\":[{\"materialId\":" + matId + ",\"quantity\":1}]}";
            assertEquals(Boolean.FALSE, json(request("POST", "/api/erp/stock-transfer/add", trSame)).get("success"));
            String trBody = "{\"transfer\":{\"fromWarehouseId\":" + whAId + ",\"toWarehouseId\":" + whBId
                    + ",\"owner\":\"carol\"},"
                    + "\"items\":[{\"materialId\":" + matId + ",\"quantity\":5}]}";
            // 调拨单明细复用 ErpOrderItemCommand 结构（materialId/quantity/unitPrice）
            Map<String, Object> trDetail = data(json(request("POST", "/api/erp/stock-transfer/add", trBody)));
            Map<String, Object> tr = (Map<String, Object>) trDetail.get("transfer");
            long trId = asLong(tr.get("id"));
            assertEquals("DRAFT", tr.get("status"));
            assertNotNull(tr.get("transferNo"));
            assertEquals(1, ((List<?>) trDetail.get("items")).size());
            Map<String, Object> trDone = data(json(request("POST",
                    "/api/erp/stock-transfer/complete?id=" + trId + "&operator=carol", null)));
            assertEquals("DONE", ((Map<String, Object>) trDone.get("transfer")).get("status"));
            assertEquals(6L, stockOf(whAId, matId));
            assertEquals(5L, stockOf(whBId, matId));
            // 调拨流水两笔 TRANSFER（源仓 OUT / 目标仓 IN）
            List<Map<String, Object>> trRecA = data(json(request("GET",
                    "/api/erp/inventory/records?warehouseId=" + whAId + "&materialId=" + matId + "&recordType=OUT", null)));
            assertTrue(trRecA.stream().anyMatch(r -> "TRANSFER".equals(r.get("refType")) && asLong(r.get("refId")) == trId));
            List<Map<String, Object>> trRecB = data(json(request("GET",
                    "/api/erp/inventory/records?warehouseId=" + whBId + "&materialId=" + matId + "&recordType=IN", null)));
            assertTrue(trRecB.stream().anyMatch(r -> "TRANSFER".equals(r.get("refType")) && asLong(r.get("refId")) == trId));
            // 源仓不足：整体回滚
            String trOver = "{\"transfer\":{\"fromWarehouseId\":" + whAId + ",\"toWarehouseId\":" + whBId + "},"
                    + "\"items\":[{\"materialId\":" + matId + ",\"quantity\":100}]}";
            Map<String, Object> trOverDetail = data(json(request("POST", "/api/erp/stock-transfer/add", trOver)));
            long trOverId = asLong(((Map<String, Object>) trOverDetail.get("transfer")).get("id"));
            assertEquals(Boolean.FALSE, json(request("POST", "/api/erp/stock-transfer/complete?id=" + trOverId, null)).get("success"));
            assertEquals(6L, stockOf(whAId, matId));
            assertEquals(5L, stockOf(whBId, matId));
            Map<String, Object> trOverCancelled = data(json(request("POST", "/api/erp/stock-transfer/cancel?id=" + trOverId, null)));
            assertEquals("CANCELLED", trOverCancelled.get("status"));
            // 非草稿不可删；草稿调拨单可删
            assertEquals(Boolean.FALSE, json(request("POST", "/api/erp/stock-transfer/delete?id=" + trOverId, null)).get("success"));
            Map<String, Object> trDraftDetail = data(json(request("POST", "/api/erp/stock-transfer/add",
                    "{\"transfer\":{\"fromWarehouseId\":" + whAId + ",\"toWarehouseId\":" + whBId + "},"
                            + "\"items\":[{\"materialId\":" + matId + ",\"quantity\":1}]}")));
            long trDraftId = asLong(((Map<String, Object>) trDraftDetail.get("transfer")).get("id"));
            assertEquals(Boolean.TRUE, json(request("POST", "/api/erp/stock-transfer/delete?id=" + trDraftId, null)).get("success"));

            // 7) 库存盘点：按账面快照生成明细，录入实盘，完成调整（盘盈 IN / 盘亏 OUT）
            Map<String, Object> stDetail = data(json(request("POST", "/api/erp/stocktake/add",
                    "{\"stocktake\":{\"warehouseId\":" + whAId + ",\"owner\":\"dave\"}}")));
            Map<String, Object> st = (Map<String, Object>) stDetail.get("stocktake");
            long stId = asLong(st.get("id"));
            assertEquals("DRAFT", st.get("status"));
            assertNotNull(st.get("stocktakeNo"));
            List<Map<String, Object>> stItems = (List<Map<String, Object>>) stDetail.get("items");
            assertEquals(1, stItems.size());
            assertEquals(0, new BigDecimal("6").compareTo(asDecimal(stItems.get(0).get("bookQty"))));
            assertEquals(0, new BigDecimal("0").compareTo(asDecimal(stItems.get(0).get("diffQty"))));
            // 录入实盘 8（盘盈 +2）
            Map<String, Object> stUpdated = data(json(request("POST", "/api/erp/stocktake/update-items?id=" + stId,
                    "{\"items\":[{\"materialId\":" + matId + ",\"actualQty\":8}]}")));
            List<Map<String, Object>> stUpdatedItems = (List<Map<String, Object>>) stUpdated.get("items");
            assertEquals(0, new BigDecimal("2").compareTo(asDecimal(stUpdatedItems.get(0).get("diffQty"))));
            Map<String, Object> stDone = data(json(request("POST",
                    "/api/erp/stocktake/complete?id=" + stId + "&operator=dave", null)));
            assertEquals("DONE", ((Map<String, Object>) stDone.get("stocktake")).get("status"));
            assertEquals(8L, stockOf(whAId, matId));
            // 已完成不能再录实盘/不能重复完成
            assertEquals(Boolean.FALSE, json(request("POST", "/api/erp/stocktake/update-items?id=" + stId,
                    "{\"items\":[{\"materialId\":" + matId + ",\"actualQty\":1}]}")).get("success"));
            assertEquals(Boolean.FALSE, json(request("POST", "/api/erp/stocktake/complete?id=" + stId, null)).get("success"));
            // 第二次盘点：实盘 5（盘亏 -3）
            Map<String, Object> st2Detail = data(json(request("POST", "/api/erp/stocktake/add",
                    "{\"stocktake\":{\"warehouseId\":" + whAId + "},"
                            + "\"items\":[{\"materialId\":" + matId + ",\"actualQty\":5}]}")));
            long st2Id = asLong(((Map<String, Object>) st2Detail.get("stocktake")).get("id"));
            data(json(request("POST", "/api/erp/stocktake/complete?id=" + st2Id, null)));
            assertEquals(5L, stockOf(whAId, matId));
            List<Map<String, Object>> stRecords = data(json(request("GET",
                    "/api/erp/inventory/records?warehouseId=" + whAId + "&materialId=" + matId, null)));
            assertTrue(stRecords.stream().anyMatch(r -> "STOCKTAKE".equals(r.get("refType")) && "IN".equals(r.get("recordType"))));
            assertTrue(stRecords.stream().anyMatch(r -> "STOCKTAKE".equals(r.get("refType")) && "OUT".equals(r.get("recordType"))));
            // 草稿盘点单可取消/删除
            Map<String, Object> stDraft = data(json(request("POST", "/api/erp/stocktake/add",
                    "{\"stocktake\":{\"warehouseId\":" + whBId + "}}")));
            long stDraftId = asLong(((Map<String, Object>) stDraft.get("stocktake")).get("id"));
            assertEquals(Boolean.TRUE, json(request("POST", "/api/erp/stocktake/delete?id=" + stDraftId, null)).get("success"));

            // 8) 总览统计包含新板块字段
            Map<String, Object> stats = data(json(request("GET", "/api/erp/dashboard/stats", null)));
            Map<String, Object> prByStatus = (Map<String, Object>) stats.get("purchaseReturnByStatus");
            Map<String, Object> returnedBucket = (Map<String, Object>) prByStatus.get("RETURNED");
            assertTrue(((Number) returnedBucket.get("count")).intValue() >= 1);
            Map<String, Object> srByStatus = (Map<String, Object>) stats.get("salesReturnByStatus");
            assertTrue(((Number) ((Map<String, Object>) srByStatus.get("RETURNED")).get("count")).intValue() >= 1);
            Map<String, Object> trByStatus = (Map<String, Object>) stats.get("transferByStatus");
            assertTrue(((Number) ((Map<String, Object>) trByStatus.get("DONE")).get("count")).intValue() >= 1);
            Map<String, Object> stByStatus = (Map<String, Object>) stats.get("stocktakeByStatus");
            assertTrue(((Number) ((Map<String, Object>) stByStatus.get("DONE")).get("count")).intValue() >= 2);
            assertTrue(stats.containsKey("totalPurchaseReturns"));
            assertTrue(stats.containsKey("totalSalesReturns"));
            assertTrue(stats.containsKey("totalStockTransfers"));
            assertTrue(stats.containsKey("totalStocktakes"));
        } finally {
            cleanupIsolatedData(whAId, whBId, matId, supId, -1L);
        }
    }

    private void cleanupIsolatedData(long whAId, long whBId, long matId, long supId, long poId) {
        try (Connection c = DriverManager.getConnection(H2_URL, "sa", "");
             Statement st = c.createStatement()) {
            String wids = whAId + "," + whBId;
            // 清掉本测试涉及的流水/库存/单据，避免污染总览全局计数
            st.executeUpdate("DELETE FROM z_erp_stock_record WHERE warehouse_id IN (" + wids + ")");
            st.executeUpdate("DELETE FROM z_erp_inventory WHERE warehouse_id IN (" + wids + ")");
            st.executeUpdate("DELETE FROM z_erp_purchase_return_item WHERE return_id IN (SELECT id FROM z_erp_purchase_return WHERE warehouse_id IN (" + wids + "))");
            st.executeUpdate("DELETE FROM z_erp_purchase_return WHERE warehouse_id IN (" + wids + ")");
            st.executeUpdate("DELETE FROM z_erp_sales_return_item WHERE return_id IN (SELECT id FROM z_erp_sales_return WHERE warehouse_id IN (" + wids + "))");
            st.executeUpdate("DELETE FROM z_erp_sales_return WHERE warehouse_id IN (" + wids + ")");
            st.executeUpdate("DELETE FROM z_erp_stock_transfer_item WHERE transfer_id IN (SELECT id FROM z_erp_stock_transfer WHERE from_warehouse_id IN (" + wids + ") OR to_warehouse_id IN (" + wids + "))");
            st.executeUpdate("DELETE FROM z_erp_stock_transfer WHERE from_warehouse_id IN (" + wids + ") OR to_warehouse_id IN (" + wids + ")");
            st.executeUpdate("DELETE FROM z_erp_stocktake_item WHERE stocktake_id IN (SELECT id FROM z_erp_stocktake WHERE warehouse_id IN (" + wids + "))");
            st.executeUpdate("DELETE FROM z_erp_stocktake WHERE warehouse_id IN (" + wids + ")");
            st.executeUpdate("DELETE FROM z_erp_purchase_item WHERE order_id IN (SELECT id FROM z_erp_purchase_order WHERE warehouse_id IN (" + wids + "))");
            st.executeUpdate("DELETE FROM z_erp_purchase_order WHERE warehouse_id IN (" + wids + ")");
            st.executeUpdate("DELETE FROM z_erp_material WHERE id=" + matId);
            st.executeUpdate("DELETE FROM z_erp_supplier WHERE id=" + supId);
            st.executeUpdate("DELETE FROM z_erp_warehouse WHERE id IN (" + wids + ")");
        } catch (Exception e) {
            throw new RuntimeException("cleanup failed", e);
        }
    }

}
