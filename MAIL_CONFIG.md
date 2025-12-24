# 邮件服务配置指南

本项目已集成了邮件服务功能，支持在用户下单后自动发送订单确认邮件。以下是配置真实邮件服务的详细步骤。

## 支持的邮件服务商

### 1. Gmail 配置

1. **开启两步验证**：
   - 访问 Google 账户设置
   - 启用两步验证

2. **生成应用专用密码**：
   - 在安全设置中找到"应用专用密码"
   - 生成一个用于邮件的应用密码（16位字符）

3. **配置 application.properties**：
   ```properties
   spring.mail.host=smtp.gmail.com
   spring.mail.port=587
   spring.mail.username=your_gmail_account@gmail.com
   spring.mail.password=your_16_digit_app_password
   spring.mail.properties.mail.smtp.auth=true
   spring.mail.properties.mail.smtp.starttls.enable=true
   ```

### 2. QQ 邮箱配置

1. **开启 SMTP 服务**：
   - 登录 QQ 邮箱网页版
   - 进入"设置" -> "账户"
   - 找到"POP3/IMAP/SMTP/Exchange/CardDAV/CalDAV服务"
   - 开启"IMAP/SMTP服务"
   - 获取授权码（这将作为你的邮件密码）

2. **获取授权码**：
   - 在开启IMAP/SMTP服务后，会提示使用手机发送短信
   - 发送短信后，你会获得一个16位的授权码
   - 这个授权码将作为`spring.mail.password`的值

3. **配置 application.properties**：
   ```properties
   spring.mail.host=smtp.qq.com
   spring.mail.port=587
   spring.mail.username=your_qq_email@qq.com
   spring.mail.password=your_16_digit_authorization_code
   spring.mail.properties.mail.smtp.auth=true
   spring.mail.properties.mail.smtp.starttls.enable=true
   # 可选：配置超时时间
   spring.mail.properties.mail.smtp.connectiontimeout=5000
   spring.mail.properties.mail.smtp.timeout=5000
   spring.mail.properties.mail.smtp.writetimeout=5000
   ```

### 3. 163 邮箱配置

1. **开启 SMTP 服务**：
   - 登录 163 邮箱
   - 进入"设置" -> "POP3/SMTP/IMAP"
   - 开启相应服务并设置客户端授权密码

2. **配置 application.properties**：
   ```properties
   spring.mail.host=smtp.163.com
   spring.mail.port=25
   spring.mail.username=your_163_email@163.com
   spring.mail.password=your_authorization_code
   spring.mail.properties.mail.smtp.auth=true
   spring.mail.properties.mail.smtp.starttls.enable=true
   ```

## 配置步骤

1. **选择邮件服务商**：根据需求选择合适的邮件服务商

2. **修改配置文件**：
   - 打开 `src/main/resources/application.properties`
   - 将对应服务商的配置取消注释
   - 将 `spring.mail.username` 替换为你的邮箱地址
   - 将 `spring.mail.password` 替换为你的授权码或应用密码
   - 注释掉其他服务商的配置（用#开头）

3. **测试邮件功能**：
   - 启动应用
   - 完成一次购买流程
   - 检查指定邮箱是否收到订单确认邮件

## QQ邮箱配置示例

如果你想使用QQ邮箱，请将 `application.properties` 配置为：

```properties
# QQ邮箱示例配置（取消注释并修改以下配置以使用QQ邮箱）
spring.mail.host=smtp.qq.com
spring.mail.port=587
spring.mail.username=your_qq_email@qq.com  # 替换为你的QQ邮箱
spring.mail.password=your_16_digit_authorization_code  # 替换为你的授权码
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
# 邮件发送超时配置
spring.mail.properties.mail.smtp.connectiontimeout=5000
spring.mail.properties.mail.smtp.timeout=5000
spring.mail.properties.mail.smtp.writetimeout=5000

# 注释掉其他邮箱服务商的配置
#spring.mail.host=smtp.gmail.com
#spring.mail.port=587
#...
```

## 注意事项

- **安全性**：请勿将真实密码提交到版本控制系统
- **授权码**：对于 QQ 邮箱，需要使用授权码而非账户登录密码
- **端口设置**：QQ邮箱通常使用端口 587 (STARTTLS) 或 465 (SSL)
- **防火墙**：某些网络环境可能阻止 SMTP 端口，需检查网络设置

## 常见问题

### 1. 认证失败
- 检查用户名和授权码是否正确
- 确认是否使用了授权码而非登录密码（如 QQ 邮箱）
- 验证邮件服务商的 SMTP 设置是否正确开启

### 2. 连接超时
- 检查网络连接
- 确认防火墙设置没有阻止 SMTP 端口
- 尝试使用 SSL 端口（如 465）或 TLS 端口（如 587）

### 3. 邮件被标记为垃圾邮件
- 检查邮件内容是否符合服务商规范
- 确认发送频率是否在服务商限制范围内
- 考虑使用自定义邮件模板提高邮件质量

## 邮件内容定制

邮件内容在 `HtmlEmailService` 类中定义，可以根据需要修改邮件模板来定制邮件内容。

## 生产环境建议

在生产环境中，建议：
- 使用专门的邮件服务（如 SendGrid、Amazon SES 等）
- 配置邮件发送重试机制
- 添加邮件发送状态监控
- 使用模板引擎生成更美观的邮件内容