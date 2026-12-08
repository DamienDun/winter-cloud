<template>
  <el-drawer
    :visible.sync="visibleProxy"
    direction="rtl"
    size="360px"
    :with-header="false"
    append-to-body
    custom-class="wx-group-drawer"
  >
    <div v-loading="loading" class="gp">
      <!-- 微信式：群管理 / 移出成员子页 -->
      <group-manage-panel
        v-if="manageVisible"
        :conversation-id="conversationId"
        :detail="detail"
        :perms="perms"
        @back="manageVisible = false"
        @changed="onManageChanged"
        @quit="onManageQuit"
      />
      <group-kick-panel
        v-else-if="kickVisible"
        :conversation-id="conversationId"
        :members="detail.members || []"
        :can-kick="canKickMember"
        @back="kickVisible = false"
        @changed="onKickChanged"
        @profile="uid => $emit('profile', uid)"
      />

      <template v-else>
      <div class="gp-top">
        <span class="gp-title">聊天信息</span>
        <i class="el-icon-close gp-close" @click="close" />
      </div>

      <div class="gp-section">
        <div class="gp-sec-title">群成员 · {{ detail.memberCount || 0 }}</div>
        <div class="gp-members">
          <div
            v-for="m in detail.members || []"
            :key="m.userId"
            class="gp-member"
            @click="onMemberClick(m)"
          >
            <div class="gp-ava">
              <img :src="resolveAvatar(m.avatar)" alt="" @error="onAvatarError">
              <em v-if="m.memberRole === 'owner'" class="gp-badge owner">群主</em>
              <em v-else-if="m.memberRole === 'admin'" class="gp-badge admin">管理</em>
            </div>
            <div class="gp-mname">{{ memberName(m) }}</div>
            <el-dropdown
              v-if="canManage(m)"
              trigger="click"
              @command="cmd => onMemberCmd(cmd, m)"
              @click.native.stop
            >
              <i class="el-icon-more gp-more" />
              <el-dropdown-menu slot="dropdown">
                <el-dropdown-item v-if="perms.canSetAdmin && m.memberRole === 'member'" command="setAdmin">设为管理员</el-dropdown-item>
                <el-dropdown-item v-if="perms.canSetAdmin && m.memberRole === 'admin'" command="unsetAdmin">取消管理员</el-dropdown-item>
                <el-dropdown-item v-if="perms.canTransfer" command="transfer">转让群主</el-dropdown-item>
                <el-dropdown-item v-if="perms.canKick" command="kick" divided>移出群聊</el-dropdown-item>
              </el-dropdown-menu>
            </el-dropdown>
          </div>
          <div v-if="perms.canInvite" class="gp-member add" @click="openInvite">
            <div class="gp-ava add-ico"><i class="el-icon-plus" /></div>
            <div class="gp-mname">添加</div>
          </div>
          <div v-if="perms.canKick" class="gp-member add" @click="openKick">
            <div class="gp-ava add-ico"><i class="el-icon-minus" /></div>
            <div class="gp-mname">移除</div>
          </div>
        </div>
      </div>

      <!-- 顺序对齐微信：资料 → 查找 → 免打扰/置顶 → 昵称 → 清理 -->
      <div class="gp-list">
        <div class="gp-item" @click="editName">
          <span>群聊名称</span>
          <em>{{ (detail.group && detail.group.groupName) || '-' }} <i class="el-icon-arrow-right" /></em>
        </div>
        <div class="gp-item" @click="openQr">
          <span>群二维码</span>
          <em><i class="el-icon-arrow-right" /></em>
        </div>
        <div class="gp-item" @click="editAnnouncement">
          <span>群公告</span>
          <em class="ellipsis">{{ announcementPreview }} <i class="el-icon-arrow-right" /></em>
        </div>
        <div class="gp-item" v-if="perms.canManageGroup" @click="openManage">
          <span>群管理</span>
          <em>
            <el-badge v-if="pendingJoinCount" :value="pendingJoinCount" class="gp-badge-dot" />
            <i class="el-icon-arrow-right" />
          </em>
        </div>
        <div class="gp-item" @click="editRemark">
          <span>备注</span>
          <em>{{ remark || '未设置' }} <i class="el-icon-arrow-right" /></em>
        </div>
      </div>

      <div class="gp-list">
        <div class="gp-item" @click="$emit('search')">
          <span>查找聊天内容</span>
          <em><i class="el-icon-arrow-right" /></em>
        </div>
      </div>

      <div class="gp-list">
        <div class="gp-item">
          <span>消息免打扰</span>
          <el-switch :value="!!mute" @change="onMute" />
        </div>
        <!-- 微信：免打扰开启后出现折叠 / 关注成员 -->
        <div v-if="!!mute" class="gp-item gp-item-sub">
          <span>折叠该聊天</span>
          <el-switch :value="!!foldFlag" @change="onFold" />
        </div>
        <div v-if="!!mute" class="gp-item gp-item-sub link" @click="openFollow">
          <span>关注的群成员</span>
          <em>{{ followPreview }} <i class="el-icon-arrow-right" /></em>
        </div>
        <div class="gp-item">
          <span>置顶聊天</span>
          <el-switch :value="!!topFlag" @change="onTop" />
        </div>
        <div class="gp-item">
          <span>提醒</span>
          <el-switch :value="!!remindFlag" @change="onRemind" />
        </div>
      </div>

      <div class="gp-list">
        <div class="gp-item" @click="editMyNickname">
          <span>我在本群的昵称</span>
          <em>{{ myNickname || '未设置' }} <i class="el-icon-arrow-right" /></em>
        </div>
        <div class="gp-item">
          <span>显示群成员昵称</span>
          <el-switch :value="!!showMemberNickname" @change="onShowMemberNickname" />
        </div>
      </div>

      <div class="gp-list">
        <div class="gp-item" @click="onClear">
          <span>清空聊天记录</span>
          <em><i class="el-icon-arrow-right" /></em>
        </div>
        <!-- 群主/成员均可退出；群主退群由后端自动转让或解散 -->
        <div class="gp-item danger" @click="doQuit">
          <span>退出群聊</span>
        </div>
      </div>
      </template>
    </div>

    <el-dialog title="添加成员" :visible.sync="inviteVisible" width="420px" append-to-body>
      <el-input
        v-model="inviteKeyword"
        placeholder="用户ID/账号精确，或昵称模糊"
        clearable
        @keyup.enter.native="searchInvite"
      >
        <el-button slot="append" icon="el-icon-search" @click="searchInvite">搜索</el-button>
      </el-input>
      <div class="gp-invite-list">
        <div
          v-for="u in inviteUsers"
          :key="u.userId"
          class="gp-invite-item"
          :class="{ on: selectedInvite[u.userId] }"
          @click="toggleInvite(u)"
        >
          <img :src="resolveAvatar(u.avatar)" alt="" @error="onAvatarError">
          <div>
            <div>ID {{ u.userId }} · {{ u.nickName || u.userName }}</div>
            <small>账号 {{ u.userName }}</small>
          </div>
          <i :class="selectedInvite[u.userId] ? 'el-icon-success' : 'el-icon-circle-check'" />
        </div>
        <div v-if="inviteSearched && !inviteUsers.length" class="empty">未找到用户</div>
      </div>
      <div slot="footer">
        <el-button @click="inviteVisible = false">取消</el-button>
        <el-button type="primary" :disabled="!selectedInviteIds.length" @click="doInvite">添加({{ selectedInviteIds.length }})</el-button>
      </div>
    </el-dialog>

    <el-dialog title="群二维码" :visible.sync="qrVisible" width="320px" append-to-body>
      <div class="gp-qr">
        <img v-if="qrImageUrl" :src="qrImageUrl" alt="群二维码">
        <p>{{ (detail.group && detail.group.groupName) || '群聊' }}</p>
        <small>他人使用「扫一扫」可加入本群</small>
      </div>
    </el-dialog>

    <el-dialog title="关注的群成员" :visible.sync="followVisible" width="420px" append-to-body>
      <p class="gp-follow-hint">免打扰时，关注成员发言仍会强提醒（红点未读）</p>
      <div class="gp-follow-list">
        <div
          v-for="m in followCandidates"
          :key="m.userId"
          class="gp-follow-item"
          :class="{ on: !!followDraft[String(m.userId)] }"
          @click="toggleFollow(m)"
        >
          <img :src="resolveAvatar(m.avatar)" alt="" @error="onAvatarError">
          <span>{{ memberName(m) }}</span>
          <i :class="followDraft[String(m.userId)] ? 'el-icon-success' : 'el-icon-circle-check'" />
        </div>
        <div v-if="!followCandidates.length" class="empty">暂无可关注成员</div>
      </div>
      <div slot="footer">
        <el-button @click="followVisible = false">取消</el-button>
        <el-button type="primary" @click="saveFollow">确定</el-button>
      </div>
    </el-dialog>
  </el-drawer>
</template>

<script>
import {
  getGroupDetail, inviteMembers, updateGroup, setMemberRole,
  kickMember, quitGroup, transferOwner, searchChatUsers,
  updateConversationSettings, clearConversationMessages, updateMyGroupNickname
} from '@/api/chat/im'
import defAva from '@/assets/images/profile.jpg'
import GroupManagePanel from './GroupManagePanel.vue'
import GroupKickPanel from './GroupKickPanel.vue'

export default {
  name: 'GroupPanel',
  components: { GroupManagePanel, GroupKickPanel },
  props: {
    visible: { type: Boolean, default: false },
    conversationId: { type: [Number, String], default: null },
    item: { type: Object, default: null }
  },
  data() {
    return {
      loading: false,
      detail: { group: {}, members: [], perms: {}, memberCount: 0, pendingJoins: [] },
      manageVisible: false,
      kickVisible: false,
      inviteVisible: false,
      inviteKeyword: '',
      inviteUsers: [],
      inviteSearched: false,
      selectedInvite: {},
      mute: 0,
      foldFlag: 0,
      followMemberIds: [],
      followVisible: false,
      followDraft: {},
      topFlag: 0,
      remindFlag: 0,
      remark: '',
      myNickname: '',
      showMemberNickname: 0,
      qrVisible: false,
      qrPayload: ''
    }
  },
  computed: {
    qrImageUrl() {
      if (!this.qrPayload) return ''
      return 'https://api.qrserver.com/v1/create-qr-code/?size=200x200&data=' + encodeURIComponent(this.qrPayload)
    },
    visibleProxy: {
      get() { return this.visible },
      set(v) { this.$emit('update:visible', v) }
    },
    perms() {
      return this.detail.perms || {}
    },
    announcementPreview() {
      const a = this.detail.group && this.detail.group.announcement
      if (!a) return '未设置'
      return a.length > 16 ? a.slice(0, 16) + '…' : a
    },
    selectedInviteIds() {
      return Object.keys(this.selectedInvite).filter(k => this.selectedInvite[k])
    },
    pendingJoinCount() {
      return (this.detail.pendingJoins || []).length
    },
    followPreview() {
      const n = (this.followMemberIds || []).length
      return n ? (n + '人') : ''
    },
    followCandidates() {
      const selfId = String(this.$store.getters.id)
      return (this.detail.members || []).filter(m => m && String(m.userId) !== selfId)
    }
  },
  watch: {
    visible(v) {
      if (v && this.conversationId) {
        this.syncSettings()
        this.reload()
      }
    },
    conversationId(v) {
      if (this.visible && v) {
        this.syncSettings()
        this.reload()
      }
    },
    item: {
      deep: true,
      handler() {
        if (this.visible) this.syncSettings()
      }
    }
  },
  methods: {
    syncSettings() {
      const it = this.item || {}
      const m = it.member || {}
      this.mute = Number(it.mute != null ? it.mute : m.mute) || 0
      this.foldFlag = Number(it.foldFlag != null ? it.foldFlag : m.foldFlag) || 0
      const follows = it.followMemberIds != null ? it.followMemberIds : m.followMemberIds
      this.followMemberIds = Array.isArray(follows) ? follows.slice() : this.parseFollowIds(follows)
      this.topFlag = Number(it.topFlag != null ? it.topFlag : m.topFlag) || 0
      this.remindFlag = Number(it.remindFlag != null ? it.remindFlag : m.remindFlag) || 0
      this.remark = (it.remark != null ? it.remark : m.remark) || ''
      this.showMemberNickname = Number(it.showMemberNickname != null ? it.showMemberNickname : m.showMemberNickname) || 0
      this.myNickname = (this.detail && this.detail.myNickname) || ''
    },
    parseFollowIds(raw) {
      if (!raw) return []
      if (Array.isArray(raw)) return raw.map(x => Number(x)).filter(x => !isNaN(x))
      try {
        const arr = JSON.parse(raw)
        return Array.isArray(arr) ? arr.map(x => Number(x)).filter(x => !isNaN(x)) : []
      } catch (e) {
        return []
      }
    },
    close() {
      this.kickVisible = false
      this.manageVisible = false
      this.$emit('update:visible', false)
    },
    openManage() {
      this.manageVisible = true
    },
    openKick() {
      this.kickVisible = true
    },
    onManageChanged() {
      this.reload()
      this.$emit('changed')
    },
    onManageQuit() {
      this.manageVisible = false
      this.close()
      this.$emit('quit')
    },
    onKickChanged() {
      this.reload()
      this.$emit('changed')
    },
    onMemberClick(m) {
      if (!m) return
      this.$emit('profile', m.userId)
    },
    /** 与后端一致：群主可移除非群主；管理员只能移普通成员 */
    canKickMember(m) {
      if (!m || !this.perms.canKick) return false
      if (String(m.userId) === String(this.$store.getters.id)) return false
      if (m.memberRole === 'owner') return false
      if (m.memberRole === 'admin' && this.detail.myRole !== 'owner') return false
      return true
    },
    kickOne(m) {
      if (!this.canKickMember(m)) return
      this.$confirm('将「' + this.memberName(m) + '」移出群聊？', '提示', { type: 'warning' }).then(() => {
        return kickMember(this.conversationId, m.userId)
      }).then(() => {
        this.$message.success('已移除')
        this.reload()
        this.$emit('changed')
      }).catch(() => {})
    },
    patchSettings(payload) {
      if (!this.conversationId) return Promise.resolve()
      return updateConversationSettings(this.conversationId, payload).then(() => {
        this.$emit('changed')
      })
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
    openFollow() {
      const draft = {}
      ;(this.followMemberIds || []).forEach(id => { draft[String(id)] = true })
      this.followDraft = draft
      this.followVisible = true
    },
    toggleFollow(m) {
      if (!m || m.userId == null) return
      const key = String(m.userId)
      this.$set(this.followDraft, key, !this.followDraft[key])
    },
    saveFollow() {
      const ids = Object.keys(this.followDraft).filter(k => this.followDraft[k]).map(k => Number(k)).filter(x => !isNaN(x))
      this.patchSettings({ updateFollowMembers: true, followMemberIds: ids }).then(() => {
        this.followMemberIds = ids
        if (ids.length) this.mute = 1
        this.followVisible = false
        this.$message.success(ids.length ? '已更新关注成员' : '已清空关注成员')
      }).catch(() => {})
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
    editRemark() {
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
      this.$confirm('将清空本群聊在你这边的聊天记录，其他成员不受影响。确定清空？', '清空聊天记录', {
        confirmButtonText: '清空',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        return clearConversationMessages(this.conversationId).then(() => {
          this.$message.success('已清空聊天记录')
          this.$emit('cleared')
          this.close()
        })
      }).catch(() => {})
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
    memberName(m) {
      // 成员列表：有群昵称优先显示群昵称
      const gn = m && m.nickname
      if (gn && String(gn).trim()) return String(gn).trim()
      return (m && (m.nickName || m.userName)) || ('用户' + (m && m.userId))
    },
    roleLabel(role) {
      if (role === 'owner') return '群主'
      if (role === 'admin') return '管理员'
      return '成员'
    },
    canManage(m) {
      if (!m) return false
      if (String(m.userId) === String(this.$store.getters.id)) return false
      return this.perms.canKick || this.perms.canSetAdmin || this.perms.canTransfer
    },
    reload() {
      if (!this.conversationId) return
      this.loading = true
      getGroupDetail(this.conversationId).then(res => {
        this.detail = res.data || { group: {}, members: [], perms: {} }
        this.myNickname = (this.detail && this.detail.myNickname) || ''
        this.showMemberNickname = Number(this.detail && this.detail.showMemberNickname) || 0
        this.qrPayload = (this.detail && this.detail.qrPayload) || ('winter-im:group:' + this.conversationId)
      }).finally(() => { this.loading = false })
    },
    openQr() {
      if (!this.qrPayload) {
        this.qrPayload = 'winter-im:group:' + this.conversationId
      }
      this.qrVisible = true
    },
    editMyNickname() {
      if (!this.conversationId) return
      this.$prompt('设置后，开启「显示群成员昵称」时其他人将优先看到此昵称', '我在本群的昵称', {
        inputValue: this.myNickname || '',
        inputPlaceholder: '请输入群昵称',
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        inputValidator: (v) => {
          if (v != null && String(v).length > 32) return '群昵称最多 32 字'
          return true
        }
      }).then(({ value }) => {
        const next = value == null ? '' : String(value).trim()
        return updateMyGroupNickname(this.conversationId, next).then(() => {
          this.myNickname = next
          this.$message.success(next ? '群昵称已更新' : '已清除群昵称')
          this.reload()
          this.$emit('changed')
        })
      }).catch(() => {})
    },
    onShowMemberNickname(val) {
      const next = val ? 1 : 0
      this.showMemberNickname = next
      this.patchSettings({ showMemberNickname: next }).catch(() => {
        this.showMemberNickname = next ? 0 : 1
      })
    },
    openInvite() {
      this.inviteKeyword = ''
      this.inviteUsers = []
      this.inviteSearched = false
      this.selectedInvite = {}
      this.inviteVisible = true
    },
    searchInvite() {
      const kw = (this.inviteKeyword || '').trim()
      if (!kw) return
      searchChatUsers(kw).then(res => {
        const exist = new Set((this.detail.members || []).map(m => String(m.userId)))
        this.inviteUsers = (res.data || []).filter(u => !exist.has(String(u.userId)))
        this.inviteSearched = true
      })
    },
    toggleInvite(u) {
      this.$set(this.selectedInvite, u.userId, !this.selectedInvite[u.userId])
    },
    doInvite() {
      const members = this.selectedInviteIds.map(id => {
        const u = this.inviteUsers.find(x => String(x.userId) === String(id))
        return (u && u.userName) || String(id)
      })
      inviteMembers(this.conversationId, { members }).then(res => {
        const data = (res && res.data) || {}
        const pending = Number(data.pendingCount) || 0
        const joined = Number(data.joinedCount) || 0
        if (pending > 0 && joined === 0) {
          this.$message.success('已提交入群申请，等待管理员确认')
        } else if (pending > 0) {
          this.$message.success('部分成员已加入，其余待管理员确认')
        } else {
          this.$message.success('已邀请')
        }
        this.inviteVisible = false
        this.reload()
        this.$emit('changed')
      })
    },
    editName() {
      // 受「仅群主/管理员可修改群聊名称」开关控制
      if (this.perms.canRename === false) {
        this.$message.info('仅群主/管理员可修改群聊名称')
        return
      }
      this.$prompt('请输入群聊名称', '群聊名称', {
        inputValue: (this.detail.group && this.detail.group.groupName) || '',
        inputPattern: /\S+/,
        inputErrorMessage: '名称不能为空'
      }).then(({ value }) => {
        return updateGroup(this.conversationId, { groupName: value.trim() })
      }).then(() => {
        this.$message.success('已修改')
        this.reload()
        this.$emit('changed')
      }).catch(() => {})
    },
    editAnnouncement() {
      if (!this.perms.canEditInfo) {
        this.$alert((this.detail.group && this.detail.group.announcement) || '暂无公告', '群公告')
        return
      }
      this.$prompt('请输入群公告', '群公告', {
        inputValue: (this.detail.group && this.detail.group.announcement) || '',
        inputType: 'textarea'
      }).then(({ value }) => {
        return updateGroup(this.conversationId, { announcement: value == null ? '' : value })
      }).then(() => {
        this.$message.success('已更新')
        this.reload()
        this.$emit('changed')
      }).catch(() => {})
    },
    onMemberCmd(cmd, m) {
      if (cmd === 'kick') {
        this.kickOne(m)
      } else if (cmd === 'setAdmin') {
        setMemberRole(this.conversationId, m.userId, 'admin').then(() => {
          this.$message.success('已设为管理员')
          this.reload()
          this.$emit('changed')
        })
      } else if (cmd === 'unsetAdmin') {
        setMemberRole(this.conversationId, m.userId, 'member').then(() => {
          this.$message.success('已取消管理员')
          this.reload()
          this.$emit('changed')
        })
      } else if (cmd === 'transfer') {
        this.$confirm('确认将群主转让给「' + this.memberName(m) + '」？', '转让群主', { type: 'warning' }).then(() => {
          return transferOwner(this.conversationId, m.userId)
        }).then(() => {
          this.$message.success('已转让')
          this.reload()
          this.$emit('changed')
        }).catch(() => {})
      }
    },
    doQuit() {
      const isOwner = this.detail.myRole === 'owner' || this.perms.canDissolve
      const tip = isOwner
        ? '退出后将不再接收此群消息。若你是群主，群主将自动转给其他管理员（无管理员则按进群先后交给最早成员）；若群内仅剩你一人，群聊将解散。'
        : '退出后将不再接收此群消息'
      this.$confirm(tip, '退出群聊', { type: 'warning' }).then(() => {
        return quitGroup(this.conversationId)
      }).then(() => {
        this.$message.success('已退出群聊')
        this.close()
        this.$emit('quit')
      }).catch(() => {})
    }
  }
}
</script>

<style scoped lang="scss">
.gp {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
  border-left: 1px solid #e6ebf5;
  overflow: auto;
}
.gp > .gm,
.gp > .gk {
  flex: 1;
  min-height: 0;
}
.gp-top {
  height: 50px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fff;
  border-bottom: 1px solid #e6ebf5;
  position: relative;
}
.gp-title {
  font-size: 16px;
  font-weight: 600;
}
.gp-close {
  position: absolute;
  right: 14px;
  font-size: 18px;
  cursor: pointer;
  color: #666;
}
.gp-section {
  background: #fff;
  padding: 12px;
  margin-bottom: 10px;
}
.gp-sec-title {
  font-size: 13px;
  color: #888;
  margin-bottom: 10px;
}
.gp-members {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 8px;
}
.gp-member {
  width: 56px;
  text-align: center;
  cursor: pointer;
  position: relative;
}
.gp-ava {
  width: 44px;
  height: 44px;
  margin: 0 auto 4px;
  border-radius: 4px;
  overflow: hidden;
  background: #ddd;
  position: relative;
}
.gp-ava img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.gp-ava.add-ico {
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px dashed #bbb;
  background: #fafafa;
  color: #999;
  font-size: 18px;
}
.gp-badge {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  font-size: 10px;
  color: #fff;
  font-style: normal;
  line-height: 14px;
}
.gp-badge.owner { background: rgba(250, 157, 59, 0.9); }
.gp-badge.admin { background: rgba(7, 193, 96, 0.9); }
.gp-mname {
  font-size: 11px;
  color: #666;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.gp-more {
  position: absolute;
  top: -2px;
  right: 0;
  font-size: 12px;
  color: #999;
  padding: 2px;
}
.gp-list {
  background: #fff;
  margin-bottom: 10px;
}
.gp-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 16px;
  border-bottom: 1px solid #f0f0f0;
  font-size: 14px;
  cursor: pointer;
}
.gp-item-sub {
  padding-left: 28px;
  background: #fafafa;
}
.gp-item-sub span { color: #666; font-size: 13px; }
.gp-follow-hint {
  margin: 0 0 10px;
  color: #909399;
  font-size: 12px;
  line-height: 1.5;
}
.gp-follow-list {
  max-height: 320px;
  overflow: auto;
}
.gp-follow-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 4px;
  cursor: pointer;
  border-bottom: 1px solid #f0f0f0;
}
.gp-follow-item img {
  width: 36px;
  height: 36px;
  border-radius: 4px;
  object-fit: cover;
}
.gp-follow-item span { flex: 1; color: #303133; }
.gp-follow-item i { color: #c0c4cc; font-size: 18px; }
.gp-follow-item.on i { color: #07c160; }
.gp-item span { color: #191919; }
.gp-item em {
  font-style: normal;
  color: #999;
  max-width: 180px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  display: flex;
  align-items: center;
  gap: 4px;
}
.gp-item em.ellipsis { display: inline-block; text-align: right; }
.gp-badge-dot {
  margin-right: 4px;
  ::v-deep .el-badge__content {
    transform: translateY(-1px);
  }
}
.gp-item.danger {
  justify-content: center;
  color: #fa5151;
  cursor: pointer;
}
.gp-item.danger:hover {
  background: #f5f7fa;
}
.gp-item.danger span {
  color: #fa5151;
}
.gp-actions {
  padding: 16px;
}
.gp-qr {
  text-align: center;
  padding: 8px 0 4px;
}
.gp-qr img {
  width: 200px;
  height: 200px;
  background: #fff;
  border: 1px solid #e6ebf5;
}
.gp-qr p {
  margin: 12px 0 4px;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}
.gp-qr small {
  color: #909399;
  font-size: 12px;
}
.gp-invite-list {
  margin-top: 12px;
  max-height: 280px;
  overflow: auto;
}
.gp-invite-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 4px;
  cursor: pointer;
  border-bottom: 1px solid #f5f5f5;
}
.gp-invite-item img {
  width: 36px;
  height: 36px;
  border-radius: 4px;
  object-fit: cover;
}
.gp-invite-item small { color: #999; }
.gp-invite-item i { margin-left: auto; color: #ccc; font-size: 18px; }
.gp-invite-item.on i { color: #1890ff; }
.empty { text-align: center; color: #999; padding: 20px; font-size: 13px; }
</style>