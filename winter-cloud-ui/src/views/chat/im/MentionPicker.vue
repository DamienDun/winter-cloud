<template>
  <div v-show="visible" class="at-panel" @mousedown.prevent>
    <div class="at-hd">选择要@的人</div>
    <div
      v-if="allowAll"
      class="at-row all"
      :class="{ on: activeIndex === 0 }"
      @click="$emit('pick-all')"
      @mouseenter="activeIndex = 0"
    >
      <div class="at-ava all-ava">@</div>
      <div class="at-main">
        <div class="at-name">所有人</div>
        <small>提醒群内全部成员</small>
      </div>
    </div>
    <div class="at-list">
      <div
        v-for="(m, i) in filtered"
        :key="m.userId"
        class="at-row"
        :class="{ on: activeIndex === (allowAll ? i + 1 : i) }"
        @click="$emit('pick', m)"
        @mouseenter="activeIndex = allowAll ? i + 1 : i"
      >
        <img class="at-ava" :src="resolveAvatar(m.avatar)" alt="" @error="onAvatarError">
        <div class="at-main">
          <div class="at-name">{{ displayName(m) }}</div>
          <small v-if="roleLabel(m)">{{ roleLabel(m) }}</small>
        </div>
      </div>
      <div v-if="!filtered.length" class="at-empty">无匹配成员</div>
    </div>
  </div>
</template>

<script>
import defAva from '@/assets/images/profile.jpg'

export default {
  name: 'MentionPicker',
  props: {
    visible: { type: Boolean, default: false },
    members: { type: Array, default: () => [] },
    keyword: { type: String, default: '' },
    allowAll: { type: Boolean, default: false },
    selfId: { type: [Number, String], default: null }
  },
  data() {
    return { activeIndex: 0 }
  },
  computed: {
    filtered() {
      const kw = (this.keyword || '').trim().toLowerCase()
      const list = (this.members || []).filter(m => {
        if (!m || m.userId == null) return false
        if (String(m.userId) === String(this.selfId)) return false
        if (!kw) return true
        const a = String(this.displayName(m) || '').toLowerCase()
        const b = String(m.userName || '').toLowerCase()
        const c = String(m.nickName || '').toLowerCase()
        const d = String(m.nickname || '').toLowerCase()
        const e = String(m.userId)
        return a.indexOf(kw) >= 0 || b.indexOf(kw) >= 0 || c.indexOf(kw) >= 0 || d.indexOf(kw) >= 0 || e.indexOf(kw) >= 0
      })
      return list.slice(0, 30)
    },
    optionCount() {
      return this.filtered.length + (this.allowAll ? 1 : 0)
    }
  },
  watch: {
    visible(v) {
      if (v) this.activeIndex = 0
    },
    keyword() {
      this.activeIndex = 0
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
    displayName(m) {
      if (!m) return ''
      const gn = m.nickname && String(m.nickname).trim()
      if (gn) return gn
      return m.nickName || m.userName || ('用户' + m.userId)
    },
    roleLabel(m) {
      if (!m) return ''
      if (m.memberRole === 'owner') return '群主'
      if (m.memberRole === 'admin') return '管理员'
      return ''
    },
    // 供父组件键盘上下/回车调用
    move(delta) {
      const n = this.optionCount
      if (!n) return
      this.activeIndex = (this.activeIndex + delta + n) % n
    },
    confirmActive() {
      if (!this.optionCount) return false
      if (this.allowAll && this.activeIndex === 0) {
        this.$emit('pick-all')
        return true
      }
      const idx = this.allowAll ? this.activeIndex - 1 : this.activeIndex
      const m = this.filtered[idx]
      if (m) {
        this.$emit('pick', m)
        return true
      }
      return false
    }
  }
}
</script>

<style scoped lang="scss">
.at-panel {
  position: absolute;
  left: 12px;
  right: 12px;
  bottom: 100%;
  margin-bottom: 6px;
  background: #fff;
  border: 1px solid #e6ebf5;
  border-radius: 6px;
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.08);
  z-index: 20;
  overflow: hidden;
}
.at-hd {
  padding: 8px 12px;
  font-size: 12px;
  color: #909399;
  background: #fafafa;
  border-bottom: 1px solid #f0f0f0;
}
.at-list {
  max-height: 220px;
  overflow: auto;
}
.at-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  cursor: pointer;
}
.at-row:hover,
.at-row.on {
  background: #f5f7fa;
}
.at-ava {
  width: 32px;
  height: 32px;
  border-radius: 4px;
  object-fit: cover;
  background: #ddd;
  flex-shrink: 0;
}
.at-ava.all-ava {
  display: flex;
  align-items: center;
  justify-content: center;
  background: #07c160;
  color: #fff;
  font-weight: 700;
  font-size: 14px;
}
.at-main {
  min-width: 0;
  flex: 1;
}
.at-name {
  font-size: 14px;
  color: #191919;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.at-row small {
  display: block;
  margin-top: 2px;
  font-size: 12px;
  color: #999;
}
.at-empty {
  text-align: center;
  color: #999;
  padding: 16px;
  font-size: 13px;
}
</style>