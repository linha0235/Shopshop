# 部署说明

本地部署（开发）
1. 修改 src/main/resources/application.properties（数据库、邮件配置）。
2. 导入 Maven 项目： mvn clean package
3. 运行： java -jar target/shopshop-0.0.1-SNAPSHOT.jar

服务器部署（示例）
- 将 jar 上传到服务器，设置 systemd 或使用 screen 启动。
- 或打包成 Docker 镜像，运行在云主机。

示例配置（请替换真实值）
- 部署地址： http://your-server.com/shopshop
- 测试账号： user1 / password1
- 管理员： admin / adminpass

邮件（SMTP）建议
- 开发阶段可使用 163/QQ/公司 SMTP 或使用 Mailtrap 等测试服务。

