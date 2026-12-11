/**
 * 异步 Excel 导出：提交任务 → 轮询进度 → 下载
 * 页面需提供 buildExportTips()；对话框用 AsyncExportDialog
 */
export default {
  data() {
    return {
      exporting: false,
      exportPollTimer: null,
      exportDialogVisible: false,
      exportDialogTitle: '正在导出',
      exportProgress: 0,
      exportStatusText: '任务排队中…',
      exportTipIndex: 0,
      exportTipTimer: null,
      // ETA：5% 打点 → 首次增长算速率后只倒计时
      exportEtaText: '预计剩余时间计算中…',
      exportEtaRemainSec: null,
      exportEtaTimer: null,
      exportEtaBaseAt: 0,
      exportEtaBaseProgress: -1,
      exportEtaLastAt: 0,
      exportEtaLastProgress: -1,
      exportEtaEstimated: false
    }
  },
  computed: {
    exportTipMessages() {
      return typeof this.buildExportTips === 'function' ? this.buildExportTips() : ['请勿关闭本页面，请勿重复点击导出']
    },
    exportTipText() {
      const list = this.exportTipMessages
      if (!list || !list.length) return ''
      return list[this.exportTipIndex % list.length]
    },
    /** 尚未算出预计时间：卡皮巴拉自己跑 */
    exportPelicanWaitingEta() {
      return !this.exportEtaEstimated
    },
    /** 预计剩余 ≥3 分钟：鹈鹕骑乌龟；否则鹈鹕骑卡皮巴拉 */
    exportPelicanUseTurtle() {
      const sec = Number(this.exportEtaRemainSec)
      return Number.isFinite(sec) && sec >= 3 * 60
    }
  },
  beforeDestroy() {
    this.clearExportPoll()
    this.clearExportTipRotate()
    this.clearExportEtaTimer()
  },
  methods: {
    /**
     * @param {{ submit: Function, getTask: Function, download: Function, query: Object, title?: string }} opts
     */
    runAsyncExcelExport(opts) {
      if (this.exporting) {
        this.$modal.msgWarning('导出进行中，请勿重复点击')
        return
      }
      const { submit, getTask, download, query, title } = opts || {}
      if (typeof submit !== 'function' || typeof getTask !== 'function' || typeof download !== 'function') {
        this.$modal.msgError('导出配置不完整')
        return
      }
      this.exportDialogTitle = title || '正在导出'
      this.exporting = true
      this.exportProgress = 0
      this.exportStatusText = '任务排队中…'
      this.resetExportEta()
      this.exportDialogVisible = true
      this.startExportTipRotate()
      this.startExportEtaTimer()
      submit(query).then(res => {
        const task = (res && res.data) || {}
        const taskId = task.taskId
        if (!taskId) {
          this.finishExportUi(false)
          this.$modal.msgError('导出任务创建失败')
          return
        }
        this.applyExportTaskView(task)
        this.pollExportTask(taskId, task.fileName, getTask, download)
      }).catch(() => {
        this.finishExportUi(false)
      })
    },
    startExportTipRotate() {
      this.clearExportTipRotate()
      this.exportTipIndex = 0
      this.exportTipTimer = setInterval(() => {
        const len = this.exportTipMessages.length || 1
        this.exportTipIndex = (this.exportTipIndex + 1) % len
      }, 2800)
    },
    clearExportTipRotate() {
      if (this.exportTipTimer) {
        clearInterval(this.exportTipTimer)
        this.exportTipTimer = null
      }
    },
    applyExportTaskView(task) {
      const progress = Number(task.progress)
      this.exportProgress = Number.isFinite(progress) ? Math.min(100, Math.max(0, progress)) : this.exportProgress
      this.recordExportProgressForEta(this.exportProgress)
      const statusMap = {
        PENDING: '任务排队中…',
        RUNNING: '正在生成 Excel，请耐心等待…',
        SUCCESS: '导出完成，正在下载…',
        FAILED: '导出失败',
        CANCELLED: '导出已取消'
      }
      this.exportStatusText = statusMap[task.status] || '导出处理中…'
    },
    resetExportEta() {
      this.clearExportEtaTimer()
      this.exportEtaRemainSec = null
      this.exportEtaBaseAt = 0
      this.exportEtaBaseProgress = -1
      this.exportEtaLastAt = 0
      this.exportEtaLastProgress = -1
      this.exportEtaEstimated = false
      this.exportEtaText = '预计剩余时间计算中…'
    },
    startExportEtaTimer() {
      this.clearExportEtaTimer()
      this.exportEtaTimer = setInterval(() => {
        if (this.exportProgress >= 100) {
          this.exportEtaRemainSec = 0
          this.exportEtaText = '即将完成'
          return
        }
        if (this.exportEtaRemainSec == null) {
          this.exportEtaText = '预计剩余时间计算中…'
          return
        }
        if (this.exportEtaRemainSec <= 0) {
          this.exportEtaText = '即将完成，请稍候…'
          return
        }
        this.exportEtaRemainSec = Math.max(0, this.exportEtaRemainSec - 1)
        this.exportEtaText = this.formatExportEta(this.exportEtaRemainSec)
      }, 1000)
    },
    clearExportEtaTimer() {
      if (this.exportEtaTimer) {
        clearInterval(this.exportEtaTimer)
        this.exportEtaTimer = null
      }
    },
    /**
     * 1) 进度首次 ≥5%：记下时间与进度
     * 2) 5% 之后第一次进度增长：用两段差算速率并预估，之后只倒计时
     */
    recordExportProgressForEta(progress) {
      const p = Number(progress)
      if (!Number.isFinite(p)) return
      if (p >= 100) {
        this.exportEtaRemainSec = 0
        this.exportEtaLastProgress = 100
        this.exportEtaText = '即将完成'
        return
      }
      if (this.exportEtaEstimated) return

      const now = Date.now()
      if (this.exportEtaBaseAt <= 0) {
        if (p < 5) return
        this.exportEtaBaseAt = now
        this.exportEtaBaseProgress = p
        this.exportEtaLastAt = now
        this.exportEtaLastProgress = p
        this.exportEtaText = '预计剩余时间计算中…'
        return
      }

      if (p <= this.exportEtaLastProgress) return

      const dp = p - this.exportEtaLastProgress
      const dtSec = (now - this.exportEtaLastAt) / 1000
      this.exportEtaLastAt = now
      this.exportEtaLastProgress = p
      if (dtSec < 0.5 || dp <= 0) return

      const rate = dp / dtSec
      if (!(rate > 0)) return

      const remainSec = Math.max(1, Math.round((100 - p) / rate))
      this.exportEtaRemainSec = remainSec
      this.exportEtaEstimated = true
      this.exportEtaText = this.formatExportEta(remainSec)
    },
    formatExportEta(seconds) {
      if (!Number.isFinite(seconds) || seconds < 0) {
        return '预计剩余时间计算中…'
      }
      const sec = Math.ceil(seconds)
      if (sec <= 0) {
        return '即将完成，请稍候…'
      }
      if (sec < 60) {
        return `预计约 ${sec} 秒`
      }
      if (sec >= 30 * 60) {
        return '预计仍需较长时间，请耐心等待'
      }
      const mins = Math.floor(sec / 60)
      const remain = sec % 60
      if (remain === 0) {
        return `预计约 ${mins} 分钟`
      }
      return `预计约 ${mins} 分 ${remain} 秒`
    },
    pollExportTask(taskId, fileName, getTask, download) {
      this.clearExportPoll()
      const tick = () => {
        getTask(taskId).then(res => {
          const task = (res && res.data) || {}
          this.applyExportTaskView(task)
          const status = task.status
          if (status === 'SUCCESS') {
            this.clearExportPoll()
            this.exportProgress = 100
            this.exportEtaRemainSec = 0
            this.exportEtaText = '即将完成'
            this.exportStatusText = '导出完成，正在下载…'
            download(taskId, task.fileName || fileName).then(() => {
              this.$modal.msgSuccess('导出完成')
            }).finally(() => {
              this.finishExportUi(true)
            })
            return
          }
          if (status === 'FAILED' || status === 'CANCELLED') {
            this.clearExportPoll()
            this.finishExportUi(false)
            this.$modal.msgError(task.errorMsg || '导出失败')
          }
        }).catch(() => {
          this.clearExportPoll()
          this.finishExportUi(false)
        })
      }
      tick()
      this.exportPollTimer = setInterval(tick, 1500)
    },
    finishExportUi(delayClose) {
      this.exporting = false
      this.clearExportTipRotate()
      this.resetExportEta()
      if (delayClose) {
        setTimeout(() => {
          this.exportDialogVisible = false
        }, 600)
      } else {
        this.exportDialogVisible = false
      }
    },
    clearExportPoll() {
      if (this.exportPollTimer) {
        clearInterval(this.exportPollTimer)
        this.exportPollTimer = null
      }
    }
  }
}
