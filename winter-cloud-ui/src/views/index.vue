<template>
  <div class="app-container home">
    <el-row :gutter="20">
      <el-col :sm="24" :lg="14" style="padding-left: 20px">
        <h2>Winter-Cloud 微服务平台</h2>
        <p>
          Winter-Cloud 在微服务基线之上改造与扩展，保留权限、系统管理与代码生成等核心能力，
          并增强数据源同步、XXL-JOB 调度、对象存储、即时通讯与 EasyExcel 导入导出等能力，
          前端采用 Winter 品牌与冰雪主题，适合作为企业微服务脚手架快速落地。
        </p>
        <p>
          <b>当前版本:</b> <span>v{{ version }}</span>
          &nbsp;&nbsp;
          <b>基线版本:</b> <span>RuoYi-Cloud v{{ baseVersion }}</span>
        </p>
        <p>
          <el-tag type="success">Spring Boot 2.x</el-tag>
          <el-tag type="info" style="margin-left: 8px">JDK 8+</el-tag>
          <el-tag type="warning" style="margin-left: 8px">XXL-JOB</el-tag>
          <el-tag type="primary" style="margin-left: 8px">EasyExcel</el-tag>
          <el-tag style="margin-left: 8px">即时通讯</el-tag>
        </p>
        <p>
          <el-button
            type="primary"
            size="mini"
            icon="el-icon-document"
            plain
            @click="goTarget('https://gitee.com/y_project/RuoYi-Cloud')"
          >上游参考</el-button>
          <el-button
            size="mini"
            icon="el-icon-link"
            plain
            @click="goTarget('https://gitee.com/y_project/RuoYi-Cloud')"
          >Winter-Cloud</el-button>
        </p>
      </el-col>

      <el-col :sm="24" :lg="10" style="padding-left: 20px">
        <el-row>
          <el-col :span="24">
            <h2>技术选型</h2>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <h4>后端技术</h4>
            <ul>
              <li>Spring Boot / Spring Cloud</li>
              <li>Nacos / Sentinel / Seata</li>
              <li>MyBatis-Plus / Redis</li>
              <li>XXL-JOB / MinIO</li>
              <li>SpringDoc / Knife4j</li>
            </ul>
          </el-col>
          <el-col :span="12">
            <h4>前端技术</h4>
            <ul>
              <li>Vue 2</li>
              <li>Vuex</li>
              <li>Element UI</li>
              <li>Axios</li>
              <li>Echarts</li>
            </ul>
          </el-col>
        </el-row>
      </el-col>
    </el-row>

    <el-divider />

    <el-row :gutter="20">
      <el-col :xs="24" :sm="24" :md="12" :lg="8">
        <el-card class="update-log ice-card">
          <div slot="header" class="clearfix">
            <span>核心模块</span>
          </div>
          <div class="body">
            <p><i class="el-icon-monitor"></i> winter-cloud-ui / gateway / auth</p>
            <p><i class="el-icon-s-platform"></i> winter-cloud-system / gen / file</p>
            <p><i class="el-icon-coin"></i> winter-cloud-datasource（数据源 / 同步作业）</p>
            <p><i class="el-icon-time"></i> winter-cloud-xxljob（调度中心）</p>
            <p><i class="el-icon-chat-dot-round"></i> winter-cloud-chat（即时通讯）</p>
            <p><i class="el-icon-data-board"></i> winter-cloud-monitor（监控中心）</p>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :sm="24" :md="12" :lg="8">
        <el-card class="update-log ice-card">
          <div slot="header" class="clearfix">
            <span>能力亮点</span>
          </div>
          <el-collapse accordion>
            <el-collapse-item title="近期更新">
              <ol>
                <li>业务 Excel 切换 EasyExcelUtil；OldExcelUtil 标记过时</li>
                <li>异步导出公共化，操作/登录日志接入；AsyncExportDialog 吉祥物动画</li>
                <li>Excel 导入可选解密（ExcelImportSupport / FileDecryptCli）</li>
                <li>即时通讯：私聊 / 群聊 / 客服</li>
                <li>Winter 品牌与冰雪主题样式</li>
              </ol>
            </el-collapse-item>
            <el-collapse-item title="v1.0.0 - Winter-Cloud 首发">
              <ol>
                <li>Winter-Cloud 微服务脚手架首发</li>
                <li>统一 XXL-JOB 调度，移除 Quartz winter-cloud-job</li>
                <li>数据源管理：JDBC / API / WebService，多依赖别名</li>
                <li>作业信息：字段映射、分页同步、批量启停、日志终止</li>
                <li>文件服务：MinIO 对象存储与大文件能力</li>
                <li>通用组件：MyBatis-Plus、钉钉、int 分页封装等</li>
              </ol>
            </el-collapse-item>
            <el-collapse-item title="Winter 基线能力">
              <ol>
                <li>用户 / 部门 / 岗位 / 菜单 / 角色 / 字典 / 参数 / 公告</li>
                <li>操作日志、登录日志、在线用户</li>
                <li>代码生成、接口文档、服务监控</li>
              </ol>
            </el-collapse-item>
          </el-collapse>
        </el-card>
      </el-col>

      <el-col :xs="24" :sm="24" :md="12" :lg="8">
        <el-card class="update-log ice-card">
          <div slot="header" class="clearfix">
            <span>本地常用端口</span>
          </div>
          <div class="body">
            <p>网关：8080　前端开发：8088</p>
            <p>认证：9200　系统：9201</p>
            <p>代码生成：9202　数据源：9204</p>
            <p>XXL-JOB：9205　即时通讯：9206</p>
            <p>文件：9300　监控：9100</p>
            <p class="hint">
              默认账号密码：admin / admin123（以实际库数据为准）
            </p>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script>
export default {
  name: "Index",
  data() {
    return {
      // 产品版本与基线，与 README 保持一致
      version: "1.0.0",
      baseVersion: "3.6.7"
    }
  },
  methods: {
    goTarget(href) {
      window.open(href, "_blank")
    }
  }
}
</script>

<style scoped lang="scss">
.home {
  // 冰雪首页：淡蓝霜面底 + 细雪点
  margin: -20px;
  padding: 28px 24px 32px;
  min-height: calc(100vh - 84px);
  background:
    radial-gradient(circle at 12% 18%, rgba(255, 255, 255, 0.9) 0, transparent 42%),
    radial-gradient(circle at 88% 12%, rgba(190, 230, 250, 0.55) 0, transparent 36%),
    radial-gradient(circle at 70% 78%, rgba(255, 255, 255, 0.7) 0, transparent 40%),
    linear-gradient(165deg, #eef7fc 0%, #d9eef8 48%, #e8f4fa 100%);
  color: #3a5566;
  font-family: "Segoe UI", "PingFang SC", "Microsoft YaHei", sans-serif;
  font-size: 13px;
  overflow-x: hidden;

  blockquote {
    padding: 10px 20px;
    margin: 0 0 20px;
    font-size: 17.5px;
    border-left: 5px solid #b8dceb;
  }

  hr {
    margin-top: 20px;
    margin-bottom: 20px;
    border: 0;
    border-top: 1px solid #cfe3ef;
  }

  .col-item {
    margin-bottom: 20px;
  }

  ul {
    padding: 0;
    margin: 0;
    list-style-type: none;
  }

  h4 {
    margin-top: 0;
    color: #1a5a7a;
  }

  h2 {
    margin-top: 10px;
    font-size: 26px;
    font-weight: 600;
    color: #163a52;
    letter-spacing: 0.5px;
  }

  p {
    margin-top: 10px;
    line-height: 1.7;

    b {
      font-weight: 700;
      color: #1a5a7a;
    }
  }

  .hint {
    margin-top: 12px;
    color: #6a8a9c;
  }

  .ice-card {
    border: 1px solid rgba(180, 220, 240, 0.85);
    background: linear-gradient(180deg, rgba(255, 255, 255, 0.92) 0%, rgba(240, 249, 253, 0.95) 100%);
    box-shadow: 0 8px 24px rgba(22, 58, 82, 0.08);

    ::v-deep .el-card__header {
      border-bottom-color: #d5eaf4;
      color: #163a52;
      font-weight: 600;
    }
  }

  .update-log {
    ol {
      display: block;
      list-style-type: decimal;
      margin-block-start: 1em;
      margin-block-end: 1em;
      margin-inline-start: 0;
      margin-inline-end: 0;
      padding-inline-start: 40px;
    }
  }
}
</style>
