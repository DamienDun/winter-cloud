<template>
  <div class="gm" v-loading="loading">
    <div class="gm-top">
      <i class="el-icon-arrow-left gm-back" @click="$emit('back')" />
      <span class="gm-title">{{ title }}</span>
    </div>

    <!-- 群管理首页 -->
    <template v-if="view === 'home'">
      <div v-if="pendingJoins.length" class="gm-block">
        <div class="gm-block-title">入群申请 · {{ pendingJoins.length }}</div>
        <div v-for="row in pendingJoins" :key="row.id" class="gm-join">
          <img :src="resolveAvatar(row.avatar)" alt="" @error="onAvatarError">
          <div class="gm-join-main">
            <div class="gm-join-name">{{ row.nickName || row.userName || ('用户' + row.userId) }}</div>
            <div class="gm-join-sub">
              <template v-if="row.source === 'scan'">扫码申请入群</template>
              <template v-else>{{ row.inviterName || '成员' }} 邀请入群</template>
            </div>
          </div>
          <el-button size="mini" @click="reject(row)">拒绝</el-button>
          <el-button size="mini" type="primary" @click="approve(row)">同意</el-button>
        </div>
      </div>

      <div class="gm-list">
        <div class="gm-item">
          <div class="gm-item-text">
            <span>群聊邀请确认</span>
            <small>开启后，群成员需群主或管理员确认才能邀请朋友进群；扫码入群同样需确认</small>
          </div>
          <el-switch :value="!!inviteConfirm" @change="onInviteConfirm" />
        </div>
        <div class="gm-item">
          <div class="gm-item-text">
            <span>仅群主和群管理员可修改群聊名称</span>
          </div>
          <el-switch :value="!!onlyAdminRename" @change="onOnlyAdminRename" />
        </div>
        <div class="gm-item">
          <div class="gm-item-text">
            <span>全员禁言</span>
            <small>开启后仅群主和群管理员可发言</small>
          </div>
          <el-switch :value="!!muteAll" @change="onMuteAll" />
        </div>
      </div>

      <div class="gm-list" v-if="perms.canTransfer || perms.canSetAdmin">
        <div v-if="perms.canTransfer" class="gm-item link" @click="view = 'transfer'">
          <span>群主管理权转让</span>
          <em><i class="el-icon-arrow-right" /></em>
        </div>
        <div v-if="perms.canSetAdmin" class="gm-item link" @click="view = 'admins'">
          <span>群管理员</span>
          <em>{{ adminCount }} 人 <i class="el-icon-arrow-right" /></em>
        </div>
      </div>

      <div class="gm-list" v-if="perms.canDissolve">
        <div class="gm-item danger" @click="doDissolve">
          <span>解散该群聊</span>
        </div>
      </div>
    </template>

    <!-- 转让群主 -->
    <template v-else-if="view === 'transfer'">
      <div class="gm-hint">选择新的群主，转让后你将变为普通成员</div>
      <div class="gm-list">
        <div
          v-for="m in transferCandidates"
          :key="m.userId"
          class="gm-member-row"
          @click="doTransfer(m)"
        >
          <img :src="resolveAvatar(m.avatar)" alt="" @error="onAvatarError">
          <div>
            <div>{{ memberName(m) }}</div>
            <small>{{ roleLabel(m.memberRole) }}</small>
          </div>
          <i class="el-icon-arrow-right" />
        </div>
        <div v-if="!transferCandidates.length" class="gm-empty">暂无可转让成员</div>
      </div>
    </template>

    <!-- 群管理员 -->
    <template v-else-if="view === 'admins'">
      <div class="gm-hint">群主可设置或取消管理员</div>
      <div class="gm-list">
        <div v-for="m in adminMembers" :key="'a-' + m.userId" class="gm-member-row">
          <img :src="resolveAvatar(m.avatar)" alt="" @error="onAvatarError">
          <div>
            <div>{{ memberName(m) }}</div>
            <small>管理员</small>
          </div>
          <el-button type="text" style="color:#fa5151" @click="unsetAdmin(m)">取消</el-button>
        </div>
        <div v-if="!adminMembers.length" class="gm-empty">暂无管理员</div>
      </div>
      <div class="gm-block-title" style="padding:12px 16px 6px">添加管理员</div>
      <div class="gm-list">
        <div v-for="m in memberCandidates" :key="'m-' + m.userId" class="gm-member-row" @click="setAdmin(m)">
          <img :src="resolveAvatar(m.avatar)" alt="" @error="onAvatarError">
          <div>
            <div>{{ memberName(m) }}</div>
            <small>成员</small>
          </div>
          <el-button type="text">设为管理员</el-button>
        </div>
        <div v-if="!memberCandidates.length" class="gm-empty">没有可设置的成员</div>
      </div>
    </template>
  </div>
</template>

<script>
import {
  updateGroup, setMemberRole, transferOwner, dissolveGroup,
  approveJoinRequest, rejectJoinRequest
} from '@/api/chat/im'
import defAva from '@/assets/images/profile.jpg'

export default {
  name: 'GroupManagePanel',
  props: {
    conversationId: { type: [Number, String], default: null },
    detail: { type: Object, default: () => ({}) },
    perms: { type: Object, default: () => ({}) }
  },
  data() {
    return {
      view: 'home',
      loading: false
    }
  },
  computed: {
    title() {
      if (this.view === 'transfer') return '选择新群主'
      if (this.view === 'admins') return '群管理员'
      return '群管理'
    },
    inviteConfirm() {
      return !!(this.detail.group && Number(this.detail.group.inviteConfirm) === 1)
    },
    onlyAdminRename() {
      const v = this.detail.group && this.detail.group.onlyAdminRename
      return v == null ? true : Number(v) === 1
    },
    muteAll() {
      return !!(this.detail.group && Number(this.detail.group.muteAll) === 1)
    },
    pendingJoins() {
      return this.detail.pendingJoins || []
    },
    members() {
      return this.detail.members || []
    },
    adminMembers() {
      return this.members.filter(m => m.memberRole === 'admin')
    },
    adminCount() {
      return this.adminMembers.length
    },
    memberCandidates() {
      return this.members.filter(m => m.memberRole === 'member')
    },
    transferCandidates() {
      return this.members.filter(m => m.memberRole !== 'owner')
    }
  },
  watch: {
    conversationId() {
      this.view = 'home'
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
    memberName(m) {
      const gn = m && m.nickname
      if (gn && String(gn).trim()) return String(gn).trim()
      return (m && (m.nickName || m.userName)) || ('用户' + (m && m.userId))
    },
    roleLabel(role) {
      if (role === 'owner') return '群主'
      if (role === 'admin') return '管理员'
      return '成员'
    },
    onInviteConfirm(val) {
      const next = val ? 1 : 0
      this.loading = true
      updateGroup(this.conversationId, { inviteConfirm: next }).then(() => {
        this.$message.success(next ? '已开启群聊邀请确认' : '已关闭群聊邀请确认')
        this.$emit('changed')
      }).finally(() => { this.loading = false })
    },
    onOnlyAdminRename(val) {
      const next = val ? 1 : 0
      this.loading = true
      updateGroup(this.conversationId, { onlyAdminRename: next }).then(() => {
        this.$message.success(next ? '已开启' : '已关闭')
        this.$emit('changed')
      }).finally(() => { this.loading = false })
    },
    onMuteAll(val) {
      const next = val ? 1 : 0
      this.loading = true
      updateGroup(this.conversationId, { muteAll: next }).then(() => {
        this.$message.success(next ? '已开启全员禁言' : '已关闭全员禁言')
        this.$emit('changed')
      }).finally(() => { this.loading = false })
    },
    approve(row) {
      this.loading = true
      approveJoinRequest(this.conversationId, row.id).then(() => {
        this.$message.success('已同意')
        this.$emit('changed')
      }).finally(() => { this.loading = false })
    },
    reject(row) {
      this.loading = true
      rejectJoinRequest(this.conversationId, row.id).then(() => {
        this.$message.success('已拒绝')
        this.$emit('changed')
      }).finally(() => { this.loading = false })
    },
    setAdmin(m) {
      setMemberRole(this.conversationId, m.userId, 'admin').then(() => {
        this.$message.success('已设为管理员')
        this.$emit('changed')
      })
    },
    unsetAdmin(m) {
      setMemberRole(this.conversationId, m.userId, 'member').then(() => {
        this.$message.success('已取消管理员')
        this.$emit('changed')
      })
    },
    doTransfer(m) {
      this.$confirm('确认将群主转让给「' + this.memberName(m) + '」？转让后你将变为普通成员。', '转让群主', {
        type: 'warning'
      }).then(() => transferOwner(this.conversationId, m.userId)).then(() => {
        this.$message.success('已转让')
        this.view = 'home'
        this.$emit('changed')
        this.$emit('back')
      }).catch(() => {})
    },
    doDissolve() {
      this.$confirm('解散后所有成员将退出群聊，且不可恢复', '解散该群聊', { type: 'warning' }).then(() => {
        return dissolveGroup(this.conversationId)
      }).then(() => {
        this.$message.success('群已解散')
        this.$emit('quit')
      }).catch(() => {})
    }
  }
}
</script>

<style scoped lang="scss">
.gm {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
}
.gm-top {
  height: 50px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fff;
  border-bottom: 1px solid #e6ebf5;
  position: relative;
  flex-shrink: 0;
}
.gm-title {
  font-size: 16px;
  font-weight: 600;
}
.gm-back {
  position: absolute;
  left: 12px;
  font-size: 20px;
  cursor: pointer;
  color: #666;
  padding: 4px;
}
.gm-block {
  background: #fff;
  margin-bottom: 10px;
}
.gm-block-title {
  font-size: 13px;
  color: #888;
  padding: 10px 16px 0;
}
.gm-join {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  border-bottom: 1px solid #f0f0f0;
  img {
    width: 40px;
    height: 40px;
    border-radius: 4px;
    object-fit: cover;
    background: #ddd;
  }
}
.gm-join-main {
  flex: 1;
  min-width: 0;
}
.gm-join-name {
  font-size: 14px;
  color: #191919;
}
.gm-join-sub {
  font-size: 12px;
  color: #999;
  margin-top: 2px;
}
.gm-list {
  background: #fff;
  margin-bottom: 10px;
}
.gm-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 16px;
  border-bottom: 1px solid #f0f0f0;
  gap: 12px;
}
.gm-item-text {
  flex: 1;
  min-width: 0;
  span {
    display: block;
    font-size: 14px;
    color: #191919;
  }
  small {
    display: block;
    margin-top: 4px;
    font-size: 12px;
    color: #999;
    line-height: 1.4;
  }
}
.gm-item.link {
  cursor: pointer;
  span { color: #191919; font-size: 14px; }
  em {
    font-style: normal;
    color: #999;
    display: flex;
    align-items: center;
    gap: 4px;
  }
}
.gm-item.danger {
  justify-content: center;
  cursor: pointer;
  span { color: #fa5151; font-size: 15px; }
}
.gm-item.danger:hover { background: #fafafa; }
.gm-hint {
  padding: 10px 16px;
  font-size: 12px;
  color: #999;
}
.gm-member-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  border-bottom: 1px solid #f0f0f0;
  cursor: pointer;
  img {
    width: 40px;
    height: 40px;
    border-radius: 4px;
    object-fit: cover;
    background: #ddd;
  }
  div { flex: 1; min-width: 0; }
  small { color: #999; font-size: 12px; }
  > i { color: #ccc; }
}
.gm-empty {
  text-align: center;
  color: #999;
  padding: 24px 0;
  font-size: 13px;
}
</style>