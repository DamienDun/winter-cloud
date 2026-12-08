<template>
  <el-drawer
    :visible.sync="visibleProxy"
    direction="rtl"
    size="360px"
    :with-header="false"
    append-to-body
    custom-class="wx-chat-info-drawer"
  >
    <div class="ci" v-loading="saving">
      <div class="ci-top">
        <span class="ci-title">聊天信息</span>
        <i class="el-icon-close ci-close" @click="close" />
      </div>

      <div class="ci-peer" @click="openProfile">
        <img class="ci-ava" :src="avatarUrl" alt="" @error="onAvatarError">
        <div class="ci-peer-name">{{ displayName }}</div>
        <div v-if="remark && peerRawName" class="ci-peer-sub">{{ peerRawName }}</div>
      </div>

      <div class="ci-list">
        <div class="ci-item link" @click="onEditRemark">
          <span>备注</span>
          <em>{{ remark || '未设置' }} <i class="el-icon-arrow-right" /></em>
        </div>
        <div class="ci-item link" @click="onSearch">
          <span>查找聊天内容</span>
          <em><i class="el-icon-arrow-right" /></em>
        </div>
      </div>

      <div class="ci-list">
        <div class="ci-item">
          <span>消息免打扰</span>
          <el-switch :value="!!mute" @change="onMute" />
        </div>
        <div v-if="!!mute" class="ci-item ci-item-sub">
          <span>折叠该聊天</span>
          <el-switch :value="!!foldFlag" @change="onFold" />
        </div>
        <div class="ci-item">
          <span>置顶聊天</span>
          <el-switch :value="!!topFlag" @change="onTop" />
        </div>
        <div class="ci-item">
          <span>提醒</span>
          <el-switch :value="!!remindFlag" @change="onRemind" />
        </div>
      </div>

      <div class="ci-list">
        <div class="ci-item danger" @click="onClear">
          <span>清空聊天记录</span>
        </div>
      </div>
    </div>
  </el-drawer>
</template>

<script>
import {
  updateConversationSettings,
  clearConversationMessages
} from '@/api/chat/im'
import defAva from '@/assets/images/profile.jpg'

export default {
  name: 'ChatInfoPanel',
  props: {
    visible: { type: Boolean, default: false },
    item: { type: Object, default: null }
  },
  data() {
    return {
      saving: false,
      mute: 0,
      foldFlag: 0,
      topFlag: 0,
      remindFlag: 0,
      remark: ''
    }
  },
  computed: {
    visibleProxy: {
      get() { return this.visible },
      set(v) { this.$emit('update:visible', v) }
    },
    conversationId() {
      return this.item && this.item.conversation && this.item.conversation.id
    },
    peerRawName() {
      if (!this.item) return ''
      return this.item.peerNickName || this.item.peerUserName || ''
    },
    displayName() {
      return this.remark || this.peerRawName || (this.item && this.item.conversation && this.item.conversation.title) || '聊天'
    },
    avatarUrl() {
      return this.resolveAvatar(this.item && this.item.peerAvatar)
    }
  },
  watch: {
    visible(v) {
      if (v) this.syncFromItem()
    },
    item: {
      deep: true,
      handler() {
        if (this.visible) this.syncFromItem()
      }
    }
  },
  methods: {
    syncFromItem() {
      const it = this.item || {}
      const m = it.member || {}
      this.mute = Number(it.mute != null ? it.mute : m.mute) || 0
      this.foldFlag = Number(it.foldFlag != null ? it.foldFlag : m.foldFlag) || 0
      this.topFlag = Number(it.topFlag != null ? it.topFlag : m.topFlag) || 0
      this.remindFlag = Number(it.remindFlag != null ? it.remindFlag : m.remindFlag) || 0
      this.remark = (it.remark != null ? it.remark : m.remark) || ''
    },
    close() {
      this.$emit('update:visible', false)
    },
    resolveAvatar(url) {
      if (!url) return defAva
      const s = String(url).trim()
      if (!s) return defAva
      if (/^(https?:|data:|blob:)/i.test(s)) return s
      const base = process.env.VUE_APP_BASE_API || ''
      if (s.charAt(0) === '/') return base + s
      return base + '/' + s
    },
    onAvatarError(e) {
      if (e && e.target) e.target.src = defAva
    },
    openProfile() {
      if (this.item && this.item.peerUserId) {
        this.$emit('profile', this.item.peerUserId)
      }
    },
    onSearch() {
      this.$emit('search')
      this.close()
    },
    patchSettings(payload) {
      if (!this.conversationId) return Promise.resolve()
      this.saving = true
      return updateConversationSettings(this.conversationId, payload).then(() => {
        this.$emit('changed')
      }).finally(() => { this.saving = false })
    },
    onMute(val) {
      const next = val ? 1 : 0
      const prevMute = this.mute
      const prevFold = this.foldFlag
      this.mute = next
      if (!next) this.foldFlag = 0
      this.patchSettings({ mute: next }).catch(() => {
        this.mute = prevMute
        this.foldFlag = prevFold
      })
    },
    onFold(val) {
      const next = val ? 1 : 0
      const prevFold = this.foldFlag
      const prevMute = this.mute
      this.foldFlag = next
      if (next) this.mute = 1
      this.patchSettings({ foldFlag: next }).catch(() => {
        this.foldFlag = prevFold
        this.mute = prevMute
      })
    },
    onTop(val) {
      const next = val ? 1 : 0
      this.topFlag = next
      this.patchSettings({ topFlag: next }).catch(() => { this.topFlag = next ? 0 : 1 })
    },
    onRemind(val) {
      const next = val ? 1 : 0
      this.remindFlag = next
      this.patchSettings({ remindFlag: next }).catch(() => { this.remindFlag = next ? 0 : 1 })
    },
    onEditRemark() {
      if (!this.conversationId) return
      this.$prompt('备注仅自己可见，会话列表将优先显示备注', '设置备注', {
        inputValue: this.remark || '',
        inputPlaceholder: '请输入备注',
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        inputValidator: (v) => {
          if (v != null && String(v).length > 64) return '备注最多 64 字'
          return true
        }
      }).then(({ value }) => {
        const next = value == null ? '' : String(value).trim()
        return this.patchSettings({ updateRemark: true, remark: next }).then(() => {
          this.remark = next
          this.$message.success(next ? '备注已更新' : '已清除备注')
        })
      }).catch(() => {})
    },
    onClear() {
      if (!this.conversationId) return
      this.$confirm('将清空本会话在你这边的聊天记录，对方不受影响。确定清空？', '清空聊天记录', {
        confirmButtonText: '清空',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        this.saving = true
        return clearConversationMessages(this.conversationId).then(() => {
          this.$message.success('已清空聊天记录')
          this.$emit('cleared')
          this.close()
        })
      }).catch(() => {}).finally(() => { this.saving = false })
    }
  }
}
</script>

<style scoped lang="scss">
.ci {
  height: 100%;
  background: #f5f7fa;
  display: flex;
  flex-direction: column;
  border-left: 1px solid #e6ebf5;
}
.ci-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  background: #fff;
  border-bottom: 1px solid #e6ebf5;
}
.ci-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}
.ci-close {
  font-size: 18px;
  color: #909399;
  cursor: pointer;
}
.ci-close:hover {
  color: #1890ff;
}
.ci-peer {
  margin: 12px 0;
  padding: 20px 16px;
  background: #fff;
  text-align: center;
  cursor: pointer;
}
.ci-ava {
  width: 64px;
  height: 64px;
  border-radius: 6px;
  object-fit: cover;
  background: #ddd;
}
.ci-peer-name {
  margin-top: 10px;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}
.ci-peer-sub {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
}
.ci-list {
  margin-bottom: 12px;
  background: #fff;
}
.ci-item-sub {
  padding-left: 28px;
  background: #fafafa;
}
.ci-item-sub span {
  color: #666;
  font-size: 13px;
}
.ci-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  border-bottom: 1px solid #f0f2f5;
  font-size: 15px;
  color: #303133;
  em {
    font-style: normal;
    color: #c0c4cc;
  }
}
.ci-item:last-child {
  border-bottom: none;
}
.ci-item.link,
.ci-item.danger {
  cursor: pointer;
}
.ci-item.link:hover,
.ci-item.danger:hover {
  background: #f5f7fa;
}
.ci-item.danger {
  justify-content: center;
  color: #fa5151;
}
</style>
