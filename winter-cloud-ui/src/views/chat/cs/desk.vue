<template>
  <div class="app-container">
    <el-row :gutter="16">
      <el-col :span="24">
        <el-card shadow="never">
          <div slot="header" class="clearfix">
            <span>坐席状态</span>
          </div>
          <el-form :inline="true" size="small">
            <el-form-item label="显示名">
              <el-input v-model="agentName" placeholder="坐席名" />
            </el-form-item>
            <el-form-item label="技能组">
              <el-input v-model="skillGroup" placeholder="default" />
            </el-form-item>
            <el-form-item label="最大接待">
              <el-input-number v-model="maxSessions" :min="1" :max="50" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="saveAgent" v-hasPermi="['chat:cs:status']">保存配置</el-button>
              <el-button type="success" @click="setStatus('online')" v-hasPermi="['chat:cs:status']">上线</el-button>
              <el-button type="warning" @click="setStatus('busy')" v-hasPermi="['chat:cs:status']">忙碌</el-button>
              <el-button @click="setStatus('offline')" v-hasPermi="['chat:cs:status']">离线</el-button>
            </el-form-item>
          </el-form>
          <div v-if="stats" class="stats">
            本机连接：{{ stats.localWsConnections }}　
            消息计数：{{ stats.messageCount }}　
            排队：{{ stats.queuingTickets }}　
            接待中：{{ stats.servingTickets }}　
            推送失败：{{ stats.pushFailCount }}
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top: 12px">
      <el-col :span="8">
        <el-card shadow="never">
          <div slot="header">排队池
            <el-button style="float:right;padding:3px 0" type="text" @click="loadQueue">刷新</el-button>
          </div>
          <el-table :data="queue" size="mini" height="360">
            <el-table-column prop="id" label="工单" width="100" />
            <el-table-column prop="visitorId" label="访客" />
            <el-table-column label="操作" width="90">
              <template slot-scope="scope">
                <el-button type="text" size="mini" @click="accept(scope.row.id)" v-hasPermi="['chat:cs:assign']">接取</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never">
          <div slot="header">接待中
            <el-button style="float:right;padding:3px 0" type="text" @click="loadServing">刷新</el-button>
          </div>
          <el-table :data="serving" size="mini" height="360">
            <el-table-column prop="id" label="工单" width="100" />
            <el-table-column prop="visitorId" label="访客" />
            <el-table-column label="操作" width="160">
              <template slot-scope="scope">
                <el-button type="text" size="mini" @click="openTransfer(scope.row)" v-hasPermi="['chat:cs:transfer']">转接</el-button>
                <el-button type="text" size="mini" @click="close(scope.row.id)" v-hasPermi="['chat:cs:transfer']">结束</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never">
          <div slot="header">历史工单
            <el-button style="float:right;padding:3px 0" type="text" @click="loadHistory">刷新</el-button>
          </div>
          <el-table :data="history" size="mini" height="360">
            <el-table-column prop="id" label="工单" width="100" />
            <el-table-column prop="visitorId" label="访客" width="90" />
            <el-table-column prop="score" label="评分" width="60" />
            <el-table-column prop="closeTime" label="结束时间" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog title="转接坐席" :visible.sync="transferVisible" width="400px">
      <el-form label-width="100px">
        <el-form-item label="目标坐席UID">
          <el-input v-model="targetAgentUserId" placeholder="目标坐席用户ID" />
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="transferVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmTransfer">确定</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import {
  upsertAgent, updateAgentStatus, listQueue, listServing, listCsHistory,
  acceptTicket, transferTicket, closeTicket, monitorStats
} from '@/api/chat/cs'
import chatWs from '@/utils/chatWebSocket'

export default {
  name: 'CsDesk',
  data() {
    return {
      agentName: '',
      skillGroup: 'default',
      maxSessions: 5,
      queue: [],
      serving: [],
      history: [],
      stats: null,
      transferVisible: false,
      transferTicketId: null,
      targetAgentUserId: '',
      unsub: null,
      timer: null
    }
  },
  created() {
    chatWs.connect()
    this.unsub = chatWs.onMessage(() => {
      this.refreshAll()
    })
    this.refreshAll()
    this.timer = setInterval(this.refreshAll, 15000)
  },
  beforeDestroy() {
    if (this.unsub) this.unsub()
    if (this.timer) clearInterval(this.timer)
  },
  methods: {
    refreshAll() {
      this.loadQueue()
      this.loadServing()
      this.loadHistory()
      this.loadStats()
    },
    saveAgent() {
      upsertAgent({
        agentName: this.agentName,
        skillGroup: this.skillGroup,
        maxSessions: this.maxSessions
      }).then(() => this.$message.success('已保存'))
    },
    setStatus(status) {
      updateAgentStatus(status).then(() => {
        this.$message.success('状态：' + status)
        this.refreshAll()
      })
    },
    loadQueue() {
      listQueue(this.skillGroup).then(res => { this.queue = res.data || [] })
    },
    loadServing() {
      listServing().then(res => { this.serving = res.data || [] })
    },
    loadHistory() {
      listCsHistory().then(res => { this.history = res.data || [] })
    },
    loadStats() {
      monitorStats().then(res => { this.stats = res.data || null }).catch(() => {})
    },
    accept(id) {
      acceptTicket(id).then(() => {
        this.$message.success('已接取')
        this.refreshAll()
      })
    },
    openTransfer(row) {
      this.transferTicketId = row.id
      this.targetAgentUserId = ''
      this.transferVisible = true
    },
    confirmTransfer() {
      transferTicket(this.transferTicketId, this.targetAgentUserId).then(() => {
        this.transferVisible = false
        this.$message.success('已转接')
        this.refreshAll()
      })
    },
    close(id) {
      this.$confirm('确认结束该会话？').then(() => {
        closeTicket(id).then(() => {
          this.$message.success('已结束')
          this.refreshAll()
        })
      }).catch(() => {})
    }
  }
}
</script>

<style scoped>
.stats {
  color: #606266;
  font-size: 13px;
}
</style>
