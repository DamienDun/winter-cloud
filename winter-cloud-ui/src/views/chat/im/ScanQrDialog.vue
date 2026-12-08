<template>
  <el-dialog
    title="扫一扫"
    :visible.sync="visibleProxy"
    width="480px"
    append-to-body
    @opened="onOpened"
    @closed="onClosed"
  >
    <div class="scan">
      <div class="scan-tabs">
        <el-radio-group v-model="mode" size="mini" @change="onModeChange">
          <el-radio-button label="camera">摄像头</el-radio-button>
          <el-radio-button label="image">选图识别</el-radio-button>
          <el-radio-button label="text">手动输入</el-radio-button>
        </el-radio-group>
      </div>

      <div v-if="mode === 'camera'" class="scan-stage">
        <video ref="video" class="scan-video" playsinline muted autoplay />
        <div class="scan-frame" />
        <p class="scan-tip">{{ cameraTip }}</p>
      </div>

      <div v-else-if="mode === 'image'" class="scan-stage">
        <el-upload
          drag
          action=""
          :auto-upload="false"
          :show-file-list="false"
          accept="image/*"
          :on-change="onPickImage"
        >
          <i class="el-icon-upload" />
          <div class="el-upload__text">将二维码图片拖到此处，或<em>点击上传</em></div>
        </el-upload>
        <canvas ref="canvas" class="scan-canvas" />
      </div>

      <div v-else class="scan-stage">
        <el-input
          v-model="manualPayload"
          type="textarea"
          :rows="3"
          placeholder="粘贴二维码内容，如 winter-im:group:xxx 或 winter-im:user:xxx"
        />
        <el-button type="primary" size="small" style="margin-top:10px" :loading="resolving" @click="resolveManual">识别</el-button>
      </div>

      <div v-if="result" class="scan-result" v-loading="acting">
        <template v-if="result.type === 'group'">
          <div class="scan-result-title">群聊</div>
          <div class="scan-result-name">{{ result.title || '群聊' }}</div>
          <div class="scan-result-sub">成员 {{ result.memberCount || 0 }} 人 · ID {{ result.conversationId }}</div>
          <div v-if="result.pendingJoin" class="scan-result-sub" style="color:#e6a23c;margin-top:6px">已提交申请，等待管理员确认</div>
          <el-button type="primary" style="width:100%;margin-top:12px" :disabled="!!result.pendingJoin && !result.alreadyMember" @click="confirmGroup">
            {{ groupActionLabel }}
          </el-button>
        </template>
        <template v-else-if="result.type === 'user'">
          <div class="scan-result-title">用户</div>
          <div class="scan-result-user">
            <img :src="resolveAvatar(result.avatar)" alt="" @error="onAvatarError">
            <div>
              <div class="scan-result-name">{{ result.nickName || result.userName || ('用户' + result.userId) }}</div>
              <div class="scan-result-sub">账号 {{ result.userName }} · ID {{ result.userId }}</div>
            </div>
          </div>
          <el-button type="primary" style="width:100%;margin-top:12px" @click="confirmUser">发起私聊</el-button>
        </template>
      </div>
    </div>
  </el-dialog>
</template>

<script>
import jsQR from 'jsqr'
import { resolveQrPayload, joinGroupByScan } from '@/api/chat/im'
import defAva from '@/assets/images/profile.jpg'

export default {
  name: 'ScanQrDialog',
  props: {
    visible: { type: Boolean, default: false }
  },
  data() {
    return {
      mode: 'camera',
      cameraTip: '正在打开摄像头…',
      stream: null,
      rafId: null,
      resolving: false,
      acting: false,
      result: null,
      manualPayload: '',
      lastDecoded: ''
    }
  },
  computed: {
    visibleProxy: {
      get() { return this.visible },
      set(v) { this.$emit('update:visible', v) }
    },
    groupActionLabel() {
      if (!this.result || this.result.type !== 'group') return '加入群聊'
      if (this.result.alreadyMember) return '进入群聊'
      if (this.result.pendingJoin) return '已申请'
      if (this.result.needApproval) return '申请加入'
      return '加入群聊'
    }
  },
  methods: {
    onOpened() {
      this.result = null
      this.lastDecoded = ''
      this.manualPayload = ''
      if (this.mode === 'camera') this.startCamera()
    },
    onClosed() {
      this.stopCamera()
      this.result = null
      this.lastDecoded = ''
    },
    onModeChange() {
      this.stopCamera()
      this.result = null
      this.lastDecoded = ''
      if (this.mode === 'camera') {
        this.$nextTick(() => this.startCamera())
      }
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
    async startCamera() {
      this.stopCamera()
      this.cameraTip = '正在打开摄像头…'
      if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
        this.cameraTip = '当前浏览器不支持摄像头，请改用选图识别'
        this.mode = 'image'
        return
      }
      try {
        this.stream = await navigator.mediaDevices.getUserMedia({
          audio: false,
          video: { facingMode: { ideal: 'environment' }, width: { ideal: 640 }, height: { ideal: 480 } }
        })
        const video = this.$refs.video
        if (!video) return
        video.srcObject = this.stream
        await video.play()
        this.cameraTip = '将二维码放入框内即可自动识别'
        this.tickScan()
      } catch (e) {
        this.cameraTip = '无法打开摄像头（需 HTTPS 或本机授权），请改用选图识别'
        this.mode = 'image'
      }
    },
    stopCamera() {
      if (this.rafId) {
        cancelAnimationFrame(this.rafId)
        this.rafId = null
      }
      if (this.stream) {
        this.stream.getTracks().forEach(t => t.stop())
        this.stream = null
      }
      const video = this.$refs.video
      if (video) video.srcObject = null
    },
    tickScan() {
      const video = this.$refs.video
      if (!video || this.mode !== 'camera' || !this.visible) return
      if (video.readyState >= 2) {
        const w = video.videoWidth
        const h = video.videoHeight
        if (w && h) {
          const canvas = document.createElement('canvas')
          canvas.width = w
          canvas.height = h
          const ctx = canvas.getContext('2d')
          ctx.drawImage(video, 0, 0, w, h)
          const imageData = ctx.getImageData(0, 0, w, h)
          const code = jsQR(imageData.data, w, h, { inversionAttempts: 'dontInvert' })
          if (code && code.data) this.onDecoded(code.data)
        }
      }
      this.rafId = requestAnimationFrame(() => this.tickScan())
    },
    onPickImage(file) {
      const raw = file && (file.raw || file)
      if (!raw) return
      const reader = new FileReader()
      reader.onload = () => {
        const img = new Image()
        img.onload = () => {
          const canvas = this.$refs.canvas || document.createElement('canvas')
          const ctx = canvas.getContext('2d')
          const max = 1000
          let w = img.width
          let h = img.height
          if (Math.max(w, h) > max) {
            const scale = max / Math.max(w, h)
            w = Math.round(w * scale)
            h = Math.round(h * scale)
          }
          canvas.width = w
          canvas.height = h
          ctx.drawImage(img, 0, 0, w, h)
          const imageData = ctx.getImageData(0, 0, w, h)
          const code = jsQR(imageData.data, w, h, { inversionAttempts: 'attemptBoth' })
          if (code && code.data) this.onDecoded(code.data)
          else this.$message.warning('未识别到二维码，请换一张更清晰的图片')
        }
        img.src = reader.result
      }
      reader.readAsDataURL(raw)
    },
    resolveManual() {
      const text = (this.manualPayload || '').trim()
      if (!text) {
        this.$message.warning('请输入二维码内容')
        return
      }
      this.onDecoded(text)
    },
    onDecoded(text) {
      const payload = String(text || '').trim()
      if (!payload || payload === this.lastDecoded) return
      this.lastDecoded = payload
      // 摄像头模式下短暂停扫，避免重复请求
      if (this.mode === 'camera') this.stopCamera()
      this.resolving = true
      resolveQrPayload(payload).then(res => {
        this.result = res.data || null
        if (!this.result) this.$message.warning('无法识别')
      }).catch(() => {
        this.lastDecoded = ''
        if (this.mode === 'camera') this.startCamera()
      }).finally(() => { this.resolving = false })
    },
    confirmGroup() {
      if (!this.result || this.result.type !== 'group') return
      const cid = this.result.conversationId
      this.acting = true
      const go = () => {
        this.visibleProxy = false
        this.$emit('joined-group', cid)
      }
      if (this.result.alreadyMember) {
        go()
        this.acting = false
        return
      }
      if (this.result.pendingJoin) {
        this.acting = false
        return
      }
      joinGroupByScan(cid).then(res => {
        const data = (res && res.data) || {}
        if (data.status === 'pending') {
          this.$message.success('已提交入群申请，等待管理员确认')
          this.$set(this.result, 'pendingJoin', true)
          return
        }
        this.$message.success('已加入群聊')
        go()
      }).finally(() => { this.acting = false })
    },
    confirmUser() {
      if (!this.result || this.result.type !== 'user') return
      this.visibleProxy = false
      this.$emit('open-user', this.result.userId)
    }
  }
}
</script>

<style scoped lang="scss">
.scan-tabs {
  text-align: center;
  margin-bottom: 12px;
}
.scan-stage {
  min-height: 220px;
}
.scan-video {
  width: 100%;
  max-height: 320px;
  background: #111;
  border-radius: 4px;
  object-fit: cover;
}
.scan-frame {
  pointer-events: none;
  margin: -180px auto 0;
  width: 180px;
  height: 180px;
  border: 2px solid rgba(24, 144, 255, 0.85);
  border-radius: 8px;
  position: relative;
  z-index: 1;
}
.scan-tip {
  text-align: center;
  color: #909399;
  font-size: 12px;
  margin: 16px 0 0;
}
.scan-canvas {
  display: none;
}
.scan-result {
  margin-top: 16px;
  padding: 14px;
  background: #f5f7fa;
  border-radius: 4px;
}
.scan-result-title {
  font-size: 12px;
  color: #909399;
  margin-bottom: 6px;
}
.scan-result-name {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}
.scan-result-sub {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
}
.scan-result-user {
  display: flex;
  gap: 10px;
  align-items: center;
  img {
    width: 48px;
    height: 48px;
    border-radius: 6px;
    object-fit: cover;
    background: #ddd;
  }
}
</style>