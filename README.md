# ShopShop 电商系统

一个基于 Spring Boot 的完整电商系统，提供从前端界面到后端服务的完整功能。系统支持用户管理、商品管理、购物车和订单处理等核心电商功能。

## 功能特性

### 用户功能
- **用户注册/登录**：支持邮箱注册和JWT身份验证
- **JWT令牌管理**：安全的用户身份验证和会话管理
- **用户权限控制**：区分普通用户和管理员权限

### 商品功能
- **商品浏览**：用户可查看商品列表和详情
- **商品管理**：管理员可对商品进行增删改查操作
- **库存管理**：实时更新商品库存信息
- **商品状态**：支持商品上下架操作

### 购物功能
- **购物车管理**：支持商品添加、删除、修改数量
- **多模式购物车**：兼容登录/未登录用户购物车功能
- **订单处理**：完整的下单流程和订单状态管理
- **邮件通知**：下单成功后发送邮件确认

### 管理功能
- **管理员面板**：提供完整的商品和订单管理界面
- **用户管理**：查看和管理注册用户信息
- **订单管理**：查看和更新订单状态
- **操作日志**：记录系统用户操作日志
- **销售统计**：按时间段查询订单数量和收入

## 技术栈

- **后端框架**：Spring Boot 2.7.12
- **数据库**：H2 内存数据库（开发环境）
- **持久层**：Spring Data JPA
- **安全框架**：Spring Security
- **身份验证**：JWT (JSON Web Token)
- **邮件服务**：Spring Mail
- **前端技术**：HTML, CSS, JavaScript
- **构建工具**：Maven

## 系统架构

### 后端组件
- [CustomerController](file:///D:/develop/IdeaProjects/itheima_web_project/shopshop/src/main/java/com/itheima/shopshop/controller/CustomerController.java#L17-L157)：处理用户注册、登录和认证
- [ProductController](file:///D:/develop/IdeaProjects/itheima_web_project/shopshop/src/main/java/com/itheima/shopshop/controller/ProductController.java#L15-L127)：处理商品相关操作
- [CartController](file:///D:/develop/IdeaProjects/itheima_web_project/shopshop/src/main/java/com/itheima/shopshop/controller/CartController.java#L15-L177)：处理购物车和订单功能
- [AdminController](file:///D:/develop/IdeaProjects/itheima_web_project/shopshop/src/main/java/com/itheima/shopshop/controller/AdminController.java#L17-L175)：管理员功能接口
- [JwtAuthenticationFilter](file:///D:/develop/IdeaProjects/itheima_web_project/shopshop/src/main/java/com/itheima/shopshop/config/JwtAuthenticationFilter.java#L13-L82)：JWT身份验证过滤器

### 前端组件
- [index.html](file:///D:/develop/IdeaProjects/itheima_web_project/shopshop/src/main/resources/static/index.html)：商品展示首页
- [login.html](file:///D:/develop/IdeaProjects/itheima_web_project/shopshop/src/main/resources/static/login.html)：用户登录页面
- [admin.html](file:///D:/develop/IdeaProjects/itheima_web_project/shopshop/src/main/resources/static/admin.html)：管理员后台
- [cart.html](file:///D:/develop/IdeaProjects/itheima_web_project/shopshop/src/main/resources/static/cart.html)：购物车页面
- [app.js](file:///D:/develop/IdeaProjects/itheima_web_project/shopshop/src/main/resources/static/app.js)：前端业务逻辑

## 快速开始

### 环境要求
- Java 8+
- Maven 3.6+
- Node.js (可选，用于前端开发)

### 本地运行

1. **克隆项目**
   ```bash
   git clone <your-repo-url>
   cd shopshop
   ```

2. **构建项目**
   ```bash
   mvn clean package -DskipTests
   ```

3. **运行应用**
   ```bash
   # 方式一：使用Maven插件
   mvn spring-boot:run
   
   # 方式二：运行JAR文件
   java -jar target/shopshop-1.0-SNAPSHOT.jar
   ```

4. **访问应用**
   - 前台首页：http://localhost:8081/index.html
   - 用户登录：http://localhost:8081/login.html
   - 管理后台：http://localhost:8081/admin.html
   - H2数据库控制台：http://localhost:8081/h2-console

### 预置账号
- 管理员：admin@example.com / admin
- 普通用户：user@example.com / user

## 邮件服务配置

系统支持邮件发送功能，可在 [application.properties](file:///D:/develop/IdeaProjects/itheima_web_project/shopshop/src/main/resources/application.properties) 中配置SMTP服务：

```properties
# QQ邮箱配置示例
spring.mail.host=smtp.qq.com
spring.mail.port=587
spring.mail.username=your_email@qq.com
spring.mail.password=your_authorization_code
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

## 阿里云服务器部署指南

### 1. 准备工作

#### 服务器环境
- 云服务器：阿里云ECS（推荐配置：2核4G，Ubuntu 18.04/20.04）
- 域名：已备案的域名（可选，但推荐）

#### 安装运行环境
```bash
# 更新系统
sudo apt update && sudo apt upgrade -y

# 安装Java 8
sudo apt install openjdk-8-jdk -y

# 验证Java安装
java -version

# 安装Maven（可选，如果需要在服务器上构建）
sudo apt install maven -y
```

### 2. 项目部署

#### 方法一：直接部署JAR文件

1. **构建项目**
   ```bash
   mvn clean package -DskipTests
   ```

2. **上传JAR文件到服务器**
   ```bash
   # 使用SCP或FTP工具将target/shopshop-1.0-SNAPSHOT.jar上传到服务器
   scp target/shopshop-1.0-SNAPSHOT.jar user@your-server-ip:/home/user/
   ```

3. **在服务器上运行应用**
   ```bash
   # 进入文件目录
   cd /home/user/
   
   # 运行应用（后台运行）
   nohup java -jar shopshop-1.0-SNAPSHOT.jar > app.log 2>&1 &
   
   # 查看运行状态
   ps aux | grep shopshop
   ```

#### 方法二：使用Systemd服务

1. **上传JAR文件到服务器**
   ```bash
   # 上传到/opt目录
   sudo cp shopshop-1.0-SNAPSHOT.jar /opt/
   sudo chown root:root /opt/shopshop-1.0-SNAPSHOT.jar
   sudo chmod +x /opt/shopshop-1.0-SNAPSHOT.jar
   ```

2. **创建Systemd服务文件**
   ```bash
   sudo nano /etc/systemd/system/shopshop.service
   ```

3. **添加服务配置**
   ```ini
   [Unit]
   Description=ShopShop Application
   After=network.target

   [Service]
   Type=exec
   User=shopshop
   ExecStart=/usr/bin/java -jar /opt/shopshop-1.0-SNAPSHOT.jar
   Restart=always
   RestartSec=10
   StandardOutput=journal
   StandardError=journal

   [Install]
   WantedBy=multi-user.target
   ```

4. **启动服务**
   ```bash
   # 重新加载systemd配置
   sudo systemctl daemon-reload
   
   # 启动服务
   sudo systemctl start shopshop
   
   # 设置开机自启
   sudo systemctl enable shopshop
   
   # 查看服务状态
   sudo systemctl status shopshop
   ```

### 3. 数据库配置（生产环境）

当前使用H2内存数据库，生产环境建议使用MySQL或PostgreSQL：

1. **修改 [pom.xml](file:///D:/develop/IdeaProjects/itheima_web_project/shopshop/pom.xml) 添加MySQL依赖**
   ```xml
   <dependency>
       <groupId>mysql</groupId>
       <artifactId>mysql-connector-java</artifactId>
       <scope>runtime</scope>
   </dependency>
   ```

2. **修改 [application.properties](file:///D:/develop/IdeaProjects/itheima_web_project/shopshop/src/main/resources/application.properties) 配置**
   ```properties
   # MySQL数据库配置
   spring.datasource.url=jdbc:mysql://localhost:3306/shopshop?useSSL=false&serverTimezone=UTC&characterEncoding=utf8
   spring.datasource.username=your_mysql_username
   spring.datasource.password=your_mysql_password
   spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
   
   # JPA配置
   spring.jpa.hibernate.ddl-auto=update
   spring.jpa.show-sql=true
   spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQL8Dialect
   spring.jpa.properties.hibernate.format_sql=true
   ```

### 4. 反向代理配置（Nginx）

1. **安装Nginx**
   ```bash
   sudo apt install nginx -y
   ```

2. **配置Nginx反向代理**
   ```bash
   sudo nano /etc/nginx/sites-available/shopshop
   ```

3. **添加配置**
   ```nginx
   server {
       listen 80;
       server_name your-domain.com;  # 替换为你的域名

       location / {
           proxy_pass http://localhost:8081;
           proxy_set_header Host $host;
           proxy_set_header X-Real-IP $remote_addr;
           proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
           proxy_set_header X-Forwarded-Proto $scheme;
       }
   }
   ```

4. **启用站点**
   ```bash
   sudo ln -s /etc/nginx/sites-available/shopshop /etc/nginx/sites-enabled/
   sudo nginx -t  # 测试配置
   sudo systemctl restart nginx
   ```

### 5. SSL证书配置（HTTPS）

1. **使用Let's Encrypt免费证书**
   ```bash
   sudo apt install certbot python3-certbot-nginx -y
   sudo certbot --nginx -d your-domain.com
   ```

### 6. 安全配置

1. **配置防火墙**
   ```bash
   sudo ufw enable
   sudo ufw allow ssh
   sudo ufw allow 'Nginx Full'
   ```

2. **更新JWT密钥**
   在生产环境中，务必更新 [application.properties](file:///D:/develop/IdeaProjects/itheima_web_project/shopshop/src/main/resources/application.properties) 中的JWT密钥：
   ```properties
   app.jwt.secret=YourStrongProductionSecretKeyHere
   ```

### 7. 监控和日志

1. **查看应用日志**
   ```bash
   # 如果使用Systemd
   sudo journalctl -u shopshop -f
   
   # 如果使用nohup
   tail -f /home/user/app.log
   ```

2. **设置日志轮转**
   ```bash
   sudo nano /etc/logrotate.d/shopshop
   ```
   
   添加以下内容：
   ```
   /home/user/app.log {
       daily
       rotate 7
       compress
       missingok
       notifempty
   }
   ```

## 项目结构

```
shopshop/
├── src/main/java/com/itheima/shopshop/
│   ├── controller/          # 控制器层
│   ├── model/              # 实体模型
│   ├── repository/         # 数据访问层
│   ├── service/            # 业务逻辑层
│   ├── config/             # 配置类
│   └── util/               # 工具类
├── src/main/resources/
│   ├── static/             # 静态资源
│   │   ├── index.html      # 首页
│   │   ├── login.html      # 登录页
│   │   ├── admin.html      # 管理页
│   │   └── app.js          # 前端脚本
│   └── application.properties # 配置文件
├── pom.xml                 # Maven配置
└── README.md
```

## 开发说明

### JWT配置
- 令牌有效期：24小时（86400000毫秒）
- 密钥：存储在 [application.properties](file:///D:/develop/IdeaProjects/itheima_web_project/shopshop/src/main/resources/application.properties) 中
- 算法：HS512

### 安全措施
- 密码使用BCrypt加密存储
- JWT令牌验证和刷新机制
- SQL注入防护（使用JPA）
- XSS防护（前端输入验证）

## 维护和扩展

### 性能优化
- 数据库索引优化
- 缓存机制（可集成Redis）
- 静态资源压缩

### 功能扩展
- 支付集成（支付宝、微信支付）
- 物流跟踪
- 商品评价系统
- 搜索功能优化

## 故障排除

### 常见问题

1. **端口被占用**
   ```bash
   # 查找占用端口的进程
   netstat -tulpn | grep 8081
   # 或使用
   lsof -i :8081
   ```

2. **内存不足**
   ```bash
   # 运行时增加JVM内存
   java -Xmx2g -jar shopshop-1.0-SNAPSHOT.jar
   ```

3. **数据库连接问题**
   - 检查数据库服务是否运行
   - 验证连接参数是否正确

### 调试信息
- 应用日志：[logs/application.log](file:///D:/develop/IdeaProjects/itheima_web_project/shopshop/logs/application.log)
- 数据库控制台：http://your-server-ip:8081/h2-console

## 作者信息

- 学号：202330450361
- 姓名：戴霖
- 项目描述：电商系统演示项目

## 许可证

本项目仅供学习和演示使用。