<template>
  <div class="app-container home">
    <el-row :gutter="20">
      <el-col :sm="24" :lg="14" style="padding-left: 20px">
        <h2>Winter-Cloud 微服务平台</h2>
        <p>
          Winter-Cloud 基于 RuoYi-Cloud v3.6.7 改造与扩展，保留权限、系统管理与代码生成等基线能力，
          并增强数据源同步、XXL-JOB 调度、对象存储等业务能力，适合作为企业微服务脚手架快速落地。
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
        </p>
        <p>
          <el-button
            type="primary"
            size="mini"
            icon="el-icon-document"
            plain
            @click="goTarget('http://doc.ruoyi.vip')"
          >上游文档</el-button>
          <el-button
            size="mini"
            icon="el-icon-link"
            plain
            @click="goTarget('https://gitee.com/y_project/RuoYi-Cloud')"
          >RuoYi-Cloud</el-button>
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
        <el-card class="update-log">
          <div slot="header" class="clearfix">
            <span>核心模块</span>
          </div>
          <div class="body">
            <p><i class="el-icon-monitor"></i> winter-cloud-ui / gateway / auth</p>
            <p><i class="el-icon-s-platform"></i> winter-cloud-system / gen / file</p>
            <p><i class="el-icon-coin"></i> winter-cloud-datasource（数据源 / 同步作业）</p>
            <p><i class="el-icon-time"></i> winter-cloud-xxljob（调度中心）</p>
            <p><i class="el-icon-data-board"></i> winter-cloud-monitor（监控中心）</p>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :sm="24" :md="12" :lg="8">
        <el-card class="update-log">
          <div slot="header" class="clearfix">
            <span>能力亮点</span>
          </div>
          <el-collapse accordion>
            <el-collapse-item title="v1.0.0 - Winter-Cloud 首发">
              <ol>
                <li>基于 RuoYi-Cloud v3.6.7 二次开发</li>
                <li>统一 XXL-JOB 调度，移除 Quartz winter-cloud-job</li>
                <li>数据源管理：JDBC / API / WebService，多依赖别名</li>
                <li>作业信息：字段映射、分页同步、批量启停、日志终止</li>
                <li>文件服务：MinIO 对象存储与大文件能力</li>
                <li>通用组件：MyBatis-Plus、钉钉、int 分页封装等</li>
              </ol>
            </el-collapse-item>
            <el-collapse-item title="若依基线能力">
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
        <el-card class="update-log">
          <div slot="header" class="clearfix">
            <span>本地常用端口</span>
          </div>
          <div class="body">
            <p>网关：8080</p>
            <p>认证：9200　系统：9201</p>
            <p>代码生成：9202　数据源：9204</p>
            <p>XXL-JOB：9205　文件：9300</p>
            <p>监控：9100　前端：80</p>
            <p style="margin-top: 12px; color: #909399">
              默认账号沿用若依：admin / admin123（以实际库数据为准）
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
      // 产品版本与上游基线，与 README 保持一致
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
  blockquote {
    padding: 10px 20px;
    margin: 0 0 20px;
    font-size: 17.5px;
    border-left: 5px solid #eee;
  }
  hr {
    margin-top: 20px;
    margin-bottom: 20px;
    border: 0;
    border-top: 1px solid #eee;
  }
  .col-item {
    margin-bottom: 20px;
  }

  ul {
    padding: 0;
    margin: 0;
  }

  font-family: "open sans", "Helvetica Neue", Helvetica, Arial, sans-serif;
  font-size: 13px;
  color: #676a6c;
  overflow-x: hidden;

  ul {
    list-style-type: none;
  }

  h4 {
    margin-top: 0px;
  }

  h2 {
    margin-top: 10px;
    font-size: 26px;
    font-weight: 100;
  }

  p {
    margin-top: 10px;

    b {
      font-weight: 700;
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
