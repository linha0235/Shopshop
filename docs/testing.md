# 功能测试

测试环境准备
- 配置 application.properties 中的数据库与邮件账户（见 docs/deployment.md）。
- 导入 schema.sql 建表并插入测试数据（products、users）。

示例账号
- 顾客：user1 / password1
- 管理员：admin / adminpass

主要测试用例
1. 注册与登录
   - POST /api/auth/register -> 返回 201
   - POST /api/auth/login -> 返回 session 或 token
2. 浏览商品
   - GET /api/products -> 返回商品列表
3. 购物流程
   - POST /api/cart/add {productId, qty}
   - POST /api/cart/checkout -> 创建订单并发送邮件（检查收件箱）
4. 订单历史
   - GET /api/orders -> 返回用户历史
5. 管理员商品 CRUD
   - POST/PUT/DELETE /api/admin/products

结果记录
- 请在测试过程中截图关键页面（登录、商品列表、邮件确认、订单列表）并放入 docs/screenshots 下（此处仅给出说明）。

