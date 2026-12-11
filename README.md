<p align="center">
	<img alt="logo" src="https://oscimg.oschina.net/oscnet/up-b99b286755aef70355a7084753f89cdb7c9.png">
</p>
<h1 align="center" style="margin: 30px 0 30px; font-weight: bold;">Winter-Cloud v1.0.0</h1>
<h4 align="center">基于 Vue/Element UI 与 Spring Boot / Spring Cloud & Alibaba 的前后端分离微服务平台</h4>
<p align="center">
	<img src="https://img.shields.io/badge/Winter--Cloud-v1.0.0-brightgreen.svg">
	<img src="https://img.shields.io/badge/Based%20on-RuoYi--Cloud%20v3.6.7-blue.svg">
	<img src="https://img.shields.io/badge/Spring%20Boot-2.x-green.svg">
	<img src="https://img.shields.io/badge/License-MIT-yellow.svg">
</p>

## 平台简介

**Winter-Cloud** 是在 [RuoYi-Cloud v3.6.7](https://gitee.com/y_project/RuoYi-Cloud) 基础上改造与扩展的微服务脚手架，保留权限、系统管理与代码生成等核心能力，并增强数据源同步、XXL-JOB 调度、对象存储、即时通讯、EasyExcel 导入导出等业务能力；前端采用冰雪主题视觉。

* 当前版本：**v1.0.0**
* 基线版本：RuoYi-Cloud **v3.6.7**（Spring Boot 2.x / JDK 8+）
* 后端：Spring Boot、Spring Cloud & Alibaba
* 注册中心 / 配置中心：Nacos
* 鉴权缓存：Redis；流量治理：Sentinel；分布式事务：Seata（可选）
* 前端：Vue 2 + Element UI（`winter-cloud-ui`，Winter 品牌 + 冰雪风格）
* 任务调度：内嵌 **XXL-JOB Admin**（已移除原 Quartz `winter-cloud-job` 模块）
* Excel：业务侧统一 **EasyExcelUtil**；旧 POI 实现为 `OldExcelUtil`（已 `@Deprecated`）

> 上游文档与社区说明可参考：http://doc.ruoyi.vip

## 系统模块

```
com.winter.cloud
├── winter-cloud-ui                 // 前端 [8088 开发 / 80 部署]
├── winter-cloud-gateway            // 网关 [8080]
├── winter-cloud-auth               // 认证中心 [9200]
├── winter-cloud-api                // Feign API
│       └── winter-cloud-api-system             // 系统服务接口
│       └── winter-cloud-api-xxljob             // XXL-JOB 服务接口
│       └── winter-cloud-api-chat               // 即时通讯通知接口
├── winter-cloud-common             // 通用能力
│       └── winter-cloud-common-core            // 核心工具 / EasyExcel / 导入解密等
│       └── winter-cloud-common-datascope       // 数据权限
│       └── winter-cloud-common-datasource      // 动态多数据源
│       └── winter-cloud-common-log             // 操作日志
│       └── winter-cloud-common-redis           // Redis 缓存
│       └── winter-cloud-common-seata           // Seata
│       └── winter-cloud-common-security        // 安全鉴权
│       └── winter-cloud-common-sensitive       // 数据脱敏
│       └── winter-cloud-common-swagger         // 接口文档
│       └── winter-cloud-common-mybatis        // MyBatis-Plus 封装
│       └── winter-cloud-file-storage           // 文件存储（MinIO 等）
│       └── winter-cloud-dingtalk               // 钉钉集成
│       └── winter-cloud-web                    // Web 通用处理
│       └── winter-cloud-common-export          // Excel 同步/异步导出公共组件
├── winter-cloud-modules            // 业务服务
│       └── winter-cloud-system                 // 系统管理 [9201]
│       └── winter-cloud-gen                    // 代码生成 [9202]
│       └── winter-cloud-datasource             // 数据源 / 同步作业 [9204]
│       └── winter-cloud-xxljob                 // XXL-JOB 调度中心 [9205]
│       └── winter-cloud-chat                   // 即时通讯（私聊/群聊/客服）[9206]
│       └── winter-cloud-file                   // 文件服务 [9300]
├── winter-cloud-visual             // 可视化
│       └── winter-cloud-monitor                // 监控中心 [9100]
├── winter-dependencies             // 依赖 BOM
├── sql                             // 初始化与变更脚本
└── pom.xml
```

## 架构说明

沿用 RuoYi-Cloud 网关鉴权 + Nacos 注册配置 + 业务微服务拆分模式：

```
浏览器 → winter-cloud-ui → winter-cloud-gateway
                              ├─ winter-auth
                              ├─ winter-system
                              ├─ winter-gen / winter-file
                              ├─ winter-datasource  ←→  winter-xxljob（调度）
                              ├─ winter-chat（即时通讯 WebSocket）
                              └─ winter-monitor
```

<img src="https://oscimg.oschina.net/oscnet/up-82e9722ecb846786405a904bafcf19f73f3.png"/>

## 内置功能

### 若依基线能力

1. 用户 / 部门 / 岗位 / 菜单 / 角色 / 字典 / 参数 / 通知公告
2. 操作日志、登录日志、在线用户
3. 代码生成（前后端 CRUD）
4. 系统接口文档（SpringDoc / Knife4j 网关聚合）
5. 服务监控、表单构建、连接池监视

### Winter-Cloud 扩展能力

6. **XXL-JOB 调度中心**（`winter-cloud-xxljob`）
   - 任务管理、执行器、调度日志、运行报表
   - 批量启停 / 删除、任务参数可视化编辑、GLUE 管理
   - 对业务服务开放 Feign API（`winter-cloud-api-xxljob`）

7. **数据源管理与同步**（`winter-cloud-datasource`）
   - JDBC 数据源配置与连接测试
   - 远程库表结构 / 表数据维护、只读 SQL 查询
   - **API 数据源**（HTTP / WebService SOAP），支持多依赖有序别名与占位符
   - **作业信息**：字段映射、分页同步、启停 / 批量启停、手动执行
   - 作业日志（可关联 XXL 日志并终止）、作业统计
   - 调度与 XXL-JOB 绑定（本地保存 `xxlJobId`）

8. **文件服务**
   - `winter-cloud-file` + `winter-cloud-file-storage`
   - 支持 MinIO 等对象存储与大文件相关能力

9. **其他通用组件**
   - MyBatis-Plus 封装、钉钉集成、统一 Web 响应处理
   - 分页对象 `TableDataInfo.total` 统一为 `int`，并提供 Map/PageHelper 组装方法

10. **Excel 导入 / 导出**
   - 业务导入导出统一使用 **EasyExcelUtil**（注解兼容原 `@Excel`）；旧 POI 实现改名为 `OldExcelUtil` 并标记过时
   - 表达式 / 字典转换抽至 `ExcelConvertUtils`，供 EasyExcel 与旧实现共用
   - **异步导出**（`winter-cloud-common-export`）：实现 `ExportHandler` 即可复用公共 `CommonExportAsyncController`（`/export/*`）；按预估行数自动同步/异步，进度存 Redis，落盘后下载
   - 前端 `AsyncExportDialog`：估时前卡皮巴拉独跑、估时后鹈鹕骑乘，≥3 分钟切换乌龟动画
   - 已接入：操作日志、登录日志等；作业日志侧取消导出（单元格长度限制等原因）
   - **导入可选解密**：`ExcelImportSupport` + `FileDecryptCli`（common-core）；配置 `winter.excel.import-decrypt-enabled`、`winter.fileDecryptUrl`
   - 导出配置前缀：`winter.export.*`（如 `sync-max-rows`、`file-dir`）

11. **即时通讯**（`winter-cloud-chat`）
   - WebSocket 实时通道（经网关 `/chat/ws?token=`），Redis Pub/Sub 多实例扇出
   - 一对一私聊、群聊（建群/邀请/踢人/退群/转让）、消息历史/未读/撤回/@/输入中
   - 客服：排队、自动/手动分配、坐席工作台、转接/结束、简易监控
   - 脚本：`sql/winter_chat.sql`；Nacos 模板：`sql/winter_chat_nacos.yml`

12. **前端品牌与主题**
   - 系统标题 / 启动 Banner 统一为 Winter
   - `winter-cloud-ui` 冰雪风格：冰蓝侧栏与主色、霜面白底首页等

## 与 RuoYi-Cloud v3.6.7 的主要差异

| 项 | 说明 |
| --- | --- |
| 包名 / 工程名 | `com.winter.cloud` / Winter-Cloud |
| 定时任务 | 去掉 Quartz `winter-cloud-job`，统一使用 XXL-JOB |
| 新增业务 | 数据源管理、API/WebService 同步作业、XXL-JOB 内嵌管理端、即时通讯 |
| Excel | 业务侧 EasyExcel；异步导出公共组件；导入可选 sec-server 解密 |
| 前端 | Winter 品牌 + 冰雪主题样式 |
| 新增组件 | `api-xxljob`、`api-chat`、`common-mybatis`、`common-export`、`file-storage`、`dingtalk`、`web` 等 |
| 配置 | Nacos 中按 `winter-*-dev.yml` 管理各服务配置；共享配置默认不热刷，改 `application-*.yml` 通常需重启或显式 `refresh: true` |

现网清理 Quartz 残留可参考：`sql/remove_winter_job.sql`。

## 快速开始（摘要）

1. 准备 JDK 8+、Maven、MySQL、Redis、Nacos
2. 导入 `sql` 目录脚本（系统库 + 数据源 / XXL-JOB 相关脚本）
3. 在 Nacos 配置各服务 `*-dev.yml`（库连接、Redis、网关路由等）
4. 启动顺序建议：Nacos → Redis/MySQL → gateway → auth → system → 其余业务服务 → 前端 `winter-cloud-ui`
5. 默认账号沿用若依：`admin` / `admin123`（以实际库数据为准）

本地常用端口：网关 `8080`，前端开发 `8088`，认证 `9200`，系统 `9201`，代码生成 `9202`，数据源 `9204`，XXL-JOB `9205`，即时通讯 `9206`，文件 `9300`，监控 `9100`。

## 致谢

本项目基于开源项目 **RuoYi-Cloud v3.6.7** 进行二次开发，感谢若依作者与社区。

* 官方仓库：https://gitee.com/y_project/RuoYi-Cloud  
* 官方文档：http://doc.ruoyi.vip  
* 官方演示：http://ruoyi.vip  
