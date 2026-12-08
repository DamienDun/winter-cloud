<template>
  <div class="gk" v-loading="loading">
    <div class="gk-top">
      <a class="gk-cancel" href="javascript:;" @click.prevent="$emit('back')">取消</a>
      <span class="gk-title">移出成员</span>
      <a
        class="gk-done"
        :class="{ disabled: !selectedIds.length || submitting }"
        href="javascript:;"
        @click.prevent="confirmKick"
      >{{ selectedIds.length ? ('完成(' + selectedIds.length + ')') : '完成' }}</a>
    </div>

    <div class="gk-search">
      <el-input
        v-model="keyword"
        size="small"
        clearable
        prefix-icon="el-icon-search"
        placeholder="搜索"
      />
    </div>

    <div class="gk-list">
      <div
        v-for="m in filteredMembers"
        :key="m.userId"
        class="gk-row"
        @click="toggle(m)"
      >
        <i
          class="gk-check"
          :class="selected[m.userId] ? 'el-icon-success on' : 'el-icon-circle-check'"
        />
        <img class="gk-ava" :src="resolveAvatar(m.avatar)" alt="" @error="onAvatarError">
        <div class="gk-main">
          <div class="gk-name">{{ primaryName(m) }}</div>
          <div v-if="subName(m)" class="gk-sub">昵称：{{ subName(m) }}</div>
        </div>
        <i
          class="gk-info el-icon-info"
          title="查看资料"
          @click.stop="$emit('profile', m.userId)"
        />
      </div>
      <div v-if="!filteredMembers.length" class="gk-empty">没有可移出的成员</div>
    </div>
  </div>
</template>

<script>
import { kickMember } from '@/api/chat/im'
import defAva from '@/assets/images/profile.jpg'

export default {
  name: 'GroupKickPanel',
  props: {
    conversationId: { type: [Number, String], default: null },
    members: { type: Array, default: () => [] },
    // 是否可踢该成员（由上层按权限过滤）
    canKick: { type: Function, default: () => true }
  },
  data() {
    return {
      keyword: '',
      selected: {},
      loading: false,
      submitting: false
    }
  },
  computed: {
    kickableMembers() {
      return (this.members || []).filter(m => this.canKick(m))
    },
    filteredMembers() {
      const kw = (this.keyword || '').trim().toLowerCase()
      if (!kw) return this.kickableMembers
      return this.kickableMembers.filter(m => {
        const a = String(this.primaryName(m) || '').toLowerCase()
        const b = String(this.subName(m) || '').toLowerCase()
        const c = String((m && m.userName) || '').toLowerCase()
        const d = String((m && m.userId) || '')
        return a.indexOf(kw) >= 0 || b.indexOf(kw) >= 0 || c.indexOf(kw) >= 0 || d.indexOf(kw) >= 0
      })
    },
    selectedIds() {
      return Object.keys(this.selected).filter(k => this.selected[k])
    }
  },
  watch: {
    members() {
      // 成员刷新后清掉已不存在的勾选
      const alive = new Set(this.kickableMembers.map(m => String(m.userId)))
      Object.keys(this.selected).forEach(id => {
        if (!alive.has(String(id))) this.$delete(this.selected, id)
      })
    }
  },
  methods: {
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
    // 主名称：系统昵称/账号；群昵称放副行（贴近微信）
    primaryName(m) {
      if (!m) return ''
      return m.nickName || m.userName || ('用户' + m.userId)
    },
    subName(m) {
      if (!m) return ''
      const gn = m.nickname && String(m.nickname).trim()
      if (!gn) return ''
      const primary = this.primaryName(m)
      if (gn === primary) return ''
      return gn
    },
    toggle(m) {
      if (!m || !this.canKick(m)) return
      this.$set(this.selected, m.userId, !this.selected[m.userId])
    },
    confirmKick() {
      if (!this.selectedIds.length || this.submitting) return
      const names = this.selectedIds.map(id => {
        const m = this.kickableMembers.find(x => String(x.userId) === String(id))
        return m ? this.primaryName(m) : id
      })
      const tip = names.length === 1
        ? ('将「' + names[0] + '」移出群聊？')
        : ('将选中的 ' + names.length + ' 人移出群聊？')
      this.$confirm(tip, '移出成员', { type: 'warning' }).then(() => {
        this.submitting = true
        this.loading = true
        // 逐个移出，避免并发写冲突
        let chain = Promise.resolve()
        this.selectedIds.forEach(id => {
          chain = chain.then(() => kickMember(this.conversationId, id))
        })
        return chain
      }).then(() => {
        this.$message.success('已移出')
        this.selected = {}
        this.$emit('changed')
        this.$emit('back')
      }).catch(() => {}).finally(() => {
        this.submitting = false
        this.loading = false
      })
    }
  }
}
</script>

<style scoped lang="scss">
.gk {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
}
.gk-top {
  height: 50px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fff;
  border-bottom: 1px solid #e6ebf5;
  position: relative;
  flex-shrink: 0;
}
.gk-title {
  font-size: 16px;
  font-weight: 600;
  color: #191919;
}
.gk-cancel,
.gk-done {
  position: absolute;
  top: 0;
  height: 50px;
  line-height: 50px;
  padding: 0 14px;
  font-size: 15px;
  text-decoration: none;
  color: #191919;
}
.gk-cancel { left: 0; }
.gk-done {
  right: 0;
  color: #07c160;
  font-weight: 500;
}
.gk-done.disabled {
  color: #b2b2b2;
  pointer-events: none;
}
.gk-search {
  padding: 10px 12px;
  background: #fff;
  border-bottom: 1px solid #f0f0f0;
  ::v-deep .el-input__inner {
    background: #f5f7fa;
    border: none;
    border-radius: 4px;
  }
}
.gk-list {
  flex: 1;
  overflow: auto;
  background: #fff;
  margin-top: 10px;
}
.gk-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 14px;
  border-bottom: 1px solid #f0f0f0;
  cursor: pointer;
}
.gk-row:active {
  background: #f5f7fa;
}
.gk-check {
  font-size: 22px;
  color: #c8c8c8;
  flex-shrink: 0;
}
.gk-check.on {
  color: #07c160;
}
.gk-ava {
  width: 40px;
  height: 40px;
  border-radius: 4px;
  object-fit: cover;
  background: #ddd;
  flex-shrink: 0;
}
.gk-main {
  flex: 1;
  min-width: 0;
}
.gk-name {
  font-size: 15px;
  color: #191919;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.gk-sub {
  margin-top: 2px;
  font-size: 12px;
  color: #999;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.gk-info {
  font-size: 18px;
  color: #07c160;
  flex-shrink: 0;
  padding: 4px;
}
.gk-empty {
  text-align: center;
  color: #999;
  padding: 40px 0;
  font-size: 13px;
}
</style>