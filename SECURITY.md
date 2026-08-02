# 安全策略 / Security Policy

## 支持的版本 / Supported Versions

| 版本 | 支持状态 |
|------|---------|
| main 分支最新提交 | ✅ 接收安全报告 |
| 历史发布版本 | ❌ 不支持 |

## 报告漏洞 / Reporting a Vulnerability

如果你发现安全漏洞，**请不要在 GitHub Issue 中公开报告**。

请通过以下任一方式私密联系维护者：

- 📧 邮箱：tao_duanzhi@163.com
- 🔒 GitHub Security Advisory：[新建私密安全公告](https://github.com/TobyWave/toby_wms_public/security/advisories/new)

报告时请尽量包含：
1. 问题类型（SQL 注入、XSS、权限绕过、信息泄露等）
2. 复现步骤 / PoC
3. 影响范围
4. 建议的修复方向（可选）

**响应承诺**：收到报告后 72 小时内首次响应。

## 安全设计说明 / Security Design Notes

本仓库为**公开开源版本**，已通过历史清洗移除所有真实凭据。仓库内出现的所有敏感字段均为**占位符**，部署前必须替换：

| 字段 | 仓库内占位值 | 部署时必须替换为 |
|------|-------------|-----------------|
| 数据库密码 | `${DB_PASSWORD:changeme}` | 强密码（环境变量注入） |
| JWT 密钥 | `${JWT_SECRET:dev-only-jwt-secret-...}` | ≥32 字节随机串（环境变量注入） |
| Knife4j 控制台口令 | `password: changeit` | 强口令，或在生产环境关闭 |
| 服务器 IP | `203.0.113.123`（RFC 5737 文档专用段） | 你的真实服务器地址 |

**安全相关的设计**：

- ✅ **SQL 白名单校验**：所有动态 SQL 执行必过 `SqlParserUtil`，拒绝 `DROP/TRUNCATE/ALTER/CREATE/GRANT/REVOKE/EXEC`，参数统一 `#{name}` 占位符
- ✅ **JWT 启动校验**：`JwtUtils` fail-fast，拒绝空值 / 示例值 / <32 字节的密钥
- ✅ **凭据不进 jar**：`pom.xml` 打包时排除 `application*.yml`，运行时通过外置 `config/` 加载
- ✅ **统一异常处理**：`GlobalExceptionHandler` 不向前端泄露堆栈与内部细节
- ✅ **操作审计**：`@Log` AOP 切面落 `sys_oper_log`

## 免责声明 / Disclaimer

本仓库为低代码 WMS 平台框架，**具体业务页面由数据库中的菜单配置（SQL + JSON）驱动**。使用者需对自行配置的 SQL 与业务逻辑负责。维护者不对因配置不当导致的安全问题承担责任。
