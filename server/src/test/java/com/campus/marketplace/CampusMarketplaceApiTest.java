package com.campus.marketplace;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 接口层验收测试：覆盖文档 10.2 节 T01–T12 中的接口层部分，以及数据库层关键约束在接口上的表现。
 * 运行前需保证 MySQL 中已执行 schema.sql 与 data.sql（种子数据）。
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class CampusMarketplaceApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired BCryptPasswordEncoder encoder;

    static final ObjectMapper JSON = new ObjectMapper();
    static String sellerToken;
    static String buyerToken;
    static String buyer2Token;
    static String adminToken;
    static Long productId;
    static Long productDeletedId;
    static Long sellerId;
    static Long buyerId;
    static Long order1;
    static Long order2;
    static Long reportId;

    private static final String PWD = "pass123456";

    @BeforeAll
    static void banner() {
        System.out.println("=== 接口层验收测试开始 ===");
    }

    @Test @Order(1)
    @DisplayName("T01 注册与登录：用户名唯一、冻结账号禁止登录的前置校验")
    void registerAndLogin() throws Exception {
        sellerId = Long.valueOf(register("seller01", "20260001", "卖家甲"));
        buyerId = Long.valueOf(register("buyer01", "20260002", "买家乙"));
        buyerToken = login("buyer01");
        buyer2Token = register("buyer02", "20260003", "买家丙");

        // 重复用户名 → 409
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"seller01\",\"password\":\"pass123456\",\"nickname\":\"重复\"}"))
                .andExpect(status().isConflict());

        // 登录拿 token
        sellerToken = login("seller01");
        buyerToken = login("buyer01");
        buyer2Token = login("buyer02");

        // 管理员账号：种子数据里是占位哈希，这里重置为可登录密码
        jdbc.update("UPDATE sys_user SET password_hash=? WHERE user_id=6", encoder.encode("admin123456"));
        adminToken = login("admin", "admin123456");

        MvcResult me = mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk()).andReturn();
        assertThat(body(me).get("data").get("creditScore").asInt()).isEqualTo(100);
        System.out.println("T01 通过：注册/登录/资料读取正常，重复用户名被拒");
    }

    @Test @Order(2)
    @DisplayName("T02 发布商品与列表可见")
    void publishProduct() throws Exception {
        MvcResult r = mvc.perform(post("/api/products").header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"高等数学教材 同济版\",\"description\":\"九成新\",\"price\":25.00,"
                                + "\"originalPrice\":59.00,\"conditionLevel\":\"good\",\"categoryId\":5,"
                                + "\"images\":[\"http://img/1.jpg\"]}"))
                .andExpect(status().isOk()).andReturn();
        productId = body(r).get("data").get("productId").asLong();

        MvcResult list = mvc.perform(get("/api/products?page=1&size=10")
                .header("Authorization", "Bearer " + buyerToken)).andExpect(status().isOk()).andReturn();
        JsonNode records = body(list).get("data").get("records");
        assertThat(records.size()).isGreaterThan(0);
        boolean found = false;
        for (JsonNode n : records) if (n.get("productId").asLong() == productId) found = true;
        assertThat(found).isTrue();
        System.out.println("T02 通过：商品发布成功，列表可见，productId=" + productId);
    }

    @Test @Order(3)
    @DisplayName("T03 不能购买自己发布的商品")
    void cannotBuyOwnProduct() throws Exception {
        mvc.perform(post("/api/orders").header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + productId + "}"))
                .andExpect(status().isBadRequest());
        System.out.println("T03 通过：购买自己的商品被拒（400）");
    }

    @Test @Order(4)
    @DisplayName("T04 同商品仅一笔成交：第二个确认返回 409")
    void onlyOneDealPerProduct() throws Exception {
        order1 = createOrder(buyerToken, productId);
        order2 = createOrder(buyer2Token, productId);

        // 卖家确认第一笔
        mvc.perform(put("/api/orders/" + order1 + "/confirm").header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk());
        String productStatus = jdbc.queryForObject(
                "SELECT status FROM product WHERE product_id=?", String.class, productId);
        assertThat(productStatus).isEqualTo("reserved");

        // 确认第二笔 → 唯一约束冲突
        mvc.perform(put("/api/orders/" + order2 + "/confirm").header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isConflict());
        System.out.println("T04 通过：第一笔确认成功（商品 reserved），第二笔 409 冲突");
    }

    @Test @Order(5)
    @DisplayName("T05 交易完成：商品置 sold，其余待确认请求自动关闭")
    void completeOrder() throws Exception {
        mvc.perform(put("/api/orders/" + order1 + "/complete").header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"remark\":\"当面验货后成交\"}"))
                .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT status FROM product WHERE product_id=?", String.class, productId))
                .isEqualTo("sold");
        assertThat(jdbc.queryForObject("SELECT status FROM trade_order WHERE order_id=?", String.class, order2))
                .isEqualTo("cancelled");
        assertThat(jdbc.queryForObject("SELECT completed_at FROM trade_order WHERE order_id=?", Object.class, order1))
                .isNotNull();
        System.out.println("T05 通过：订单 completed、商品 sold、同商品其余请求 cancelled");
    }

    @Test @Order(6)
    @DisplayName("T06 评价：双方互评、重复评价 409、非交易方 403、信用分联动")
    void reviewRules() throws Exception {
        MvcResult r = mvc.perform(post("/api/reviews").header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":" + order1 + ",\"rating\":5,\"content\":\"教材很新\"}"))
                .andExpect(status().isOk()).andReturn();
        int sellerCredit = jdbc.queryForObject("SELECT credit_score FROM sys_user WHERE username='seller01'", Integer.class);
        assertThat(sellerCredit).isEqualTo(102);

        // 同一评价人重复 → 409
        mvc.perform(post("/api/reviews").header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":" + order1 + ",\"rating\":4}"))
                .andExpect(status().isConflict());

        // 非交易方 → 403
        mvc.perform(post("/api/reviews").header("Authorization", "Bearer " + buyer2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":" + order1 + ",\"rating\":1}"))
                .andExpect(status().isForbidden());

        // 卖家回评买家
        mvc.perform(post("/api/reviews").header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":" + order1 + ",\"rating\":4,\"content\":\"买家爽快\"}"))
                .andExpect(status().isOk());
        int buyerCredit = jdbc.queryForObject("SELECT credit_score FROM sys_user WHERE username='buyer01'", Integer.class);
        assertThat(buyerCredit).isEqualTo(101);
        System.out.println("T06 通过：双方互评成功，重复评价 409，非交易方 403，信用分 卖家102/买家101");
    }

    @Test @Order(7)
    @DisplayName("T07 软删除：列表不可见、详情 404、原表保留")
    void softDelete() throws Exception {
        MvcResult r = mvc.perform(post("/api/products").header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"待删除商品\",\"price\":10.00,\"conditionLevel\":\"good\",\"categoryId\":3}"))
                .andExpect(status().isOk()).andReturn();
        productDeletedId = body(r).get("data").get("productId").asLong();

        mvc.perform(delete("/api/products/" + productDeletedId).header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk());
        mvc.perform(get("/api/products/" + productDeletedId).header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isNotFound());
        Integer deleted = jdbc.queryForObject("SELECT is_deleted FROM product WHERE product_id=?", Integer.class, productDeletedId);
        assertThat(deleted).isEqualTo(1);
        System.out.println("T07 通过：软删除后详情 404，原表 is_deleted=1");
    }

    @Test @Order(8)
    @DisplayName("T08 举报、超阈值列表、处理成立后下架并扣分")
    void reportFlow() throws Exception {
        MvcResult r = mvc.perform(post("/api/reports").header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"product\",\"targetProductId\":" + productId
                                + ",\"reasonType\":\"fake\",\"reasonDetail\":\"描述不符\"}"))
                .andExpect(status().isOk()).andReturn();
        reportId = body(r).get("data").get("reportId").asLong();

        // 再补两条举报，凑到阈值 3
        jdbc.update("INSERT INTO report_record(reporter_id,target_type,target_product_id,reason_type,status) "
                + "VALUES (2,'product',?,'fake','pending'),(3,'product',?,'fraud','pending')", productId, productId);

        MvcResult over = mvc.perform(get("/api/admin/reports/over-threshold?threshold=3")
                .header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk()).andReturn();
        assertThat(body(over).get("data").size()).isGreaterThan(0);

        int before = jdbc.queryForObject("SELECT credit_score FROM sys_user WHERE username='seller01'", Integer.class);
        mvc.perform(put("/api/admin/reports/" + reportId + "/handle").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valid\":true,\"result\":\"举报成立，商品下架\"}"))
                .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT status FROM product WHERE product_id=?", String.class, productId))
                .isEqualTo("off_shelf");
        int after = jdbc.queryForObject("SELECT credit_score FROM sys_user WHERE username='seller01'", Integer.class);
        assertThat(after).isEqualTo(before - 5);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM credit_log WHERE user_id=? AND source_type='report_penalty'",
                Integer.class, sellerId)).isGreaterThanOrEqualTo(1);
        System.out.println("T08 通过：举报成立→商品下架、卖家扣 5 分并写 report_penalty 流水");
    }

    @Test @Order(9)
    @DisplayName("T09 冻结用户后禁止登录")
    void freezeUser() throws Exception {
        mvc.perform(put("/api/admin/users/" + buyerId + "/freeze").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"buyer01\",\"password\":\"pass123456\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/users/" + buyerId + "/unfreeze").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        System.out.println("T09 通过：冻结后登录 403，解冻后恢复");
    }

    @Test @Order(10)
    @DisplayName("T10 权限校验：普通用户访问管理接口 403")
    void permission() throws Exception {
        mvc.perform(get("/api/admin/reports/over-threshold").header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
        System.out.println("T10 通过：越权访问 403，未登录 401");
    }

    @Test @Order(11)
    @DisplayName("T11 报表接口：R1/R2/R3/R5 可执行并返回数据")
    void stats() throws Exception {
        String[] urls = {"/api/stats/category", "/api/stats/low-credit-sellers", "/api/stats/sellers", "/api/stats/monthly"};
        for (String u : urls) {
            MvcResult r = mvc.perform(get(u).header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk()).andReturn();
            assertThat(body(r).get("data").isArray()).isTrue();
            System.out.println("  " + u + " → " + body(r).get("data").size() + " 行");
        }
        System.out.println("T11 通过");
    }

    @Test @Order(12)
    @DisplayName("T12 关键词检索")
    void search() throws Exception {
        MvcResult r = mvc.perform(get("/api/products/search?keyword=教材")
                .header("Authorization", "Bearer " + buyerToken)).andExpect(status().isOk()).andReturn();
        System.out.println("  search 命中 " + body(r).get("data").size() + " 条");
        System.out.println("T12 通过");
    }

    // ---------- helpers ----------
    private String register(String username, String studentNo, String nickname) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + PWD + "\","
                                + "\"nickname\":\"" + nickname + "\",\"studentNo\":\"" + studentNo + "\"}"))
                .andExpect(status().isOk()).andReturn();
        return body(r).get("data").get("userId").asText();
    }

    private String login(String username) throws Exception { return login(username, PWD); }

    private String login(String username, String pwd) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + pwd + "\"}"))
                .andExpect(status().isOk()).andReturn();
        return body(r).get("data").get("token").asText();
    }

    private Long createOrder(String token, Long pid) throws Exception {
        MvcResult r = mvc.perform(post("/api/orders").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + pid + "}"))
                .andExpect(status().isOk()).andReturn();
        return body(r).get("data").get("orderId").asLong();
    }

    private JsonNode body(MvcResult r) throws Exception {
        return JSON.readTree(r.getResponse().getContentAsString());
    }
}
