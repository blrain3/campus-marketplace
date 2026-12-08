# 校园二手交易平台 —— 后端实现说明

对应文档：`campus-secondhand-marketplace-course-design-final.docx`（第 9 章工程结构、附录 A/B/C）
实现状态：后端全部 29 个接口已实现，接口层测试 12/12 通过。

## 一、技术栈（与 9.1 节一致）

| 层 | 选型 |
|---|---|
| 框架 | Spring Boot 3.3.5（Java 21） |
| 持久层 | MyBatis-Plus 3.5.9 + MySQL 8.0 |
| 认证 | 自实现 HS256 JWT（只放 userId 与 role）+ BCrypt 存储密码 |
| 校验 | jakarta validation + 全局异常处理（`@RestControllerAdvice`） |
| 测试 | Spring Boot Test + MockMvc，跑在真实 MySQL 8.0 上 |

## 二、目录结构

```
server/
  pom.xml
  run_tests.sh                      # 起 MySQL → 导入 schema/data → mvn test
  src/main/java/com/campus/marketplace/
    Application.java
    common/     Result、BizException、GlobalExceptionHandler、JwtUtil
    config/     MybatisPlusConfig、WebConfig、AuthInterceptor、AuthContext
    entity/     SysUser、ProductCategory、Product、ProductImage、Favorite、
                TradeOrder、Review、ReportRecord、CreditLog（与 9 张表一一对应）
    mapper/     9 个 BaseMapper + StatsMapper（R1/R2/R3/R4/R5 报表 SQL）
    dto/        AuthDto、ProductDto、OrderDto、ReviewDto、ReportDto
    service/    AuthService、ProductService、OrderService、ReviewService、
                ReportService、StatsService、CategoryService
    controller/ AuthController、ProductController、OrderController、ReviewController、
                ReportController、AdminController、StatsController
  src/main/resources/
    application.yml
    schema.sql                      # 附录 A（9 表 + 2 视图 + 2 触发器 + 2 存储过程）
    data.sql                        # 附录 B 种子数据
  src/test/java/com/campus/marketplace/CampusMarketplaceApiTest.java
```

## 图片上传

`POST /api/upload`（multipart，字段名 `file`）：仅 jpg/png/webp、≤5MB，保存到 `app.upload.dir`（默认 `./uploads`），返回 `{url:"/uploads/xxx.png"}`；该路径由 `WebConfig` 映射为静态资源，前端直接展示。商品图片只存 URL，软删除商品不删文件。

## 三、接口清单（与附录 C 一致）

认证：`POST /api/auth/register`、`POST /api/auth/login`、`GET /api/users/me`、`GET /api/users/me/credit-logs`
商品：`GET /api/products`、`GET /api/products/search`、`GET /api/products/{id}`、`POST /api/products`、`PUT /api/products/{id}`、`PUT /api/products/{id}/off-shelf`、`PUT /api/products/{id}/on-sale`、`DELETE /api/products/{id}`、`POST /api/products/{id}/favorite`
订单：`POST /api/orders`、`GET /api/orders/buying`、`GET /api/orders/selling`、`PUT /api/orders/{id}/confirm`、`PUT /api/orders/{id}/reject`、`PUT /api/orders/{id}/complete`、`PUT /api/orders/{id}/cancel`
评价：`POST /api/reviews`、`GET /api/users/{id}/reviews`
举报：`POST /api/reports`、`GET /api/reports/mine`
管理：`GET /api/admin/reports/over-threshold`、`PUT /api/admin/reports/{id}/handle`、`PUT /api/admin/users/{id}/freeze`、`PUT /api/admin/users/{id}/unfreeze`
报表：`GET /api/stats/category`、`GET /api/stats/low-credit-sellers`、`GET /api/stats/sellers`、`GET /api/stats/monthly`、`GET /api/categories`

统一返回 `{code, message, data}`，分页参数 `page`/`size`，鉴权头 `Authorization: Bearer <token>`。

## 四、关键设计落地位置

| 设计要点 | 实现位置 |
|---|---|
| 软删除 + 视图过滤 | `ProductService.softDelete` 置 `is_deleted=1`；列表/详情查询统一带 `is_deleted=0` |
| 同一商品仅一笔成交 | 数据库生成列 `active_product_id` + 唯一索引；`OrderService.confirm` 调 `sp_confirm_order`，冲突转 409 |
| 一单一评 | 唯一索引 `uk_review_order_reviewer`；`ReviewService.create` 捕获冲突转 409，并按订单双方推导 `reviewee_id`（防伪造） |
| 信用分触发器 + 流水 | 附录 A 触发器 `trg_review_after_insert`；服务层只读结果 |
| 举报对象二选一 | 数据库 CHECK `chk_report_target`；服务层同时校验业务合法性 |
| 举报处理 | `sp_handle_report`（状态、下架/冻结、扣 5 分、写 `report_penalty` 流水） |
| 状态机 | `OrderService` 内校验 pending→confirmed→completed / rejected / cancelled 的合法迁移 |
| 权限 | `AuthInterceptor` 校验 JWT；`/api/admin/**` 需 role=admin |
| 冻结账号禁止登录 | `AuthService.login` 校验 `status='frozen'` → 403 |

## 五、运行方法

```bash
# 1. 依赖：JDK 21、Maven、Docker
# 2. 一键起库 + 导入 schema/data + 跑测试
cd server && bash run_tests.sh

# 3. 只启动服务（库已就绪时）
mvn spring-boot:run
# 服务地址 http://localhost:8080
```

数据库连接在 `src/main/resources/application.yml`（默认 `campus/campus123@127.0.0.1:3306/campus_marketplace`）。

## 六、测试结果

`mvn test` 结果：**Tests run: 12, Failures: 0, Errors: 0**，耗时约 8.6 秒，覆盖：

| 用例 | 内容 | 结果 |
|---|---|---|
| T01 | 注册/登录/资料读取、重复用户名 409 | 通过 |
| T02 | 发布商品、列表可见 | 通过 |
| T03 | 不能购买自己的商品（400） | 通过 |
| T04 | 同商品第二笔确认 409，商品置 reserved | 通过 |
| T05 | 完成订单→商品 sold，同商品其余请求 cancelled | 通过 |
| T06 | 双方互评、重复评价 409、非交易方 403、信用分 102/101 | 通过 |
| T07 | 软删除后详情 404、原表 is_deleted=1 | 通过 |
| T08 | 举报成立→下架、扣 5 分、写 report_penalty 流水 | 通过 |
| T09 | 冻结后登录 403，解冻恢复 | 通过 |
| T10 | 越权 403、未登录 401 | 通过 |
| T11 | R1/R2/R3/R5 报表接口返回数据 | 通过 |
| T12 | 关键词检索 | 通过 |

完整运行日志见 `接口层测试运行日志.txt`。

## 七、与文档的差异说明（答辩可主动交代）

1. **全文检索**：数据库层保留了 `FULLTEXT ... WITH PARSER ngram` 索引，但检索接口改用 `LIKE` 实现。原因见文档 10.5 节实测：ngram 在十余字短文本上过度命中。若老师要求必须走全文索引，可在 `ProductService.search` 中切换为 `MATCH ... AGAINST`。
2. **JWT**：未引入 Spring Security 全套，只用了 `spring-security-crypto` 做 BCrypt，JWT 自实现 HS256。这样做减少依赖，逻辑透明；若要求标准实现可换 `jjwt`。
3. **前端**：本次交付为后端 + 接口测试；前端页面按 9.2 节结构实现后另附。
