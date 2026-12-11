<template>
  <el-dialog
    :title="title"
    :visible.sync="dialogVisible"
    width="560px"
    append-to-body
    :close-on-click-modal="false"
    :close-on-press-escape="false"
    :show-close="false"
    custom-class="export-progress-dialog"
  >
    <div class="export-progress-body">
      <div class="export-mascot-track" aria-hidden="true">
        <!-- 未算出预计时间：卡皮巴拉自己跑 -->
        <div v-show="waitingEta" class="export-mascot export-mascot--solo">
          <img class="export-mascot__img export-mascot__img--solo" :src="exportCapybaraSoloImg" alt="卡皮巴拉" />
        </div>
        <!-- 已预估：长嘴鹈鹕骑乘；≥3 分钟乌龟，否则卡皮巴拉 -->
        <div v-show="!waitingEta" class="export-mascot export-mascot--ride">
          <img
            v-show="!useTurtle"
            class="export-mascot__img"
            :src="exportPelicanCapybaraImg"
            alt="长嘴鹈鹕骑卡皮巴拉"
          />
          <img
            v-show="useTurtle"
            class="export-mascot__img"
            :src="exportPelicanTurtleImg"
            alt="长嘴鹈鹕骑乌龟"
          />
        </div>
      </div>
      <p class="export-progress-tip">{{ tipText }}</p>
      <el-progress
        :percentage="progress"
        :status="progress >= 100 ? 'success' : undefined"
        :stroke-width="14"
        text-inside
      />
      <p class="export-progress-eta">{{ etaText }}</p>
      <p class="export-progress-status">{{ statusText }}</p>
    </div>
  </el-dialog>
</template>

<script>
export default {
  name: 'AsyncExportDialog',
  props: {
    visible: { type: Boolean, default: false },
    title: { type: String, default: '正在导出' },
    progress: { type: Number, default: 0 },
    statusText: { type: String, default: '' },
    tipText: { type: String, default: '' },
    etaText: { type: String, default: '预计剩余时间计算中…' },
    /** 是否尚未算出预计时间 */
    waitingEta: { type: Boolean, default: true },
    /** 预计剩余 ≥3 分钟时用乌龟 */
    useTurtle: { type: Boolean, default: false }
  },
  data() {
    const unwrap = m => (m && m.default) ? m.default : m
    return {
      exportCapybaraSoloImg: unwrap(require('@/assets/images/export-capybara-solo.png')),
      exportPelicanCapybaraImg: unwrap(require('@/assets/images/export-pelican-capybara.png')),
      exportPelicanTurtleImg: unwrap(require('@/assets/images/export-pelican-turtle.png'))
    }
  },
  computed: {
    dialogVisible: {
      get() {
        return this.visible
      },
      set(val) {
        this.$emit('update:visible', val)
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.export-progress-body {
  text-align: center;
  padding: 4px 8px 8px;
}

.export-mascot-track {
  position: relative;
  width: 100%;
  height: 96px;
  margin: 0 auto 10px;
  overflow: hidden;
}

.export-mascot {
  position: absolute;
  top: 4px;
  left: 50%;
  margin-left: -48px;
  width: 96px;
  height: 96px;
  will-change: transform;
}

.export-mascot--ride {
  animation: export-mascot-run 4.2s linear infinite;
}

.export-mascot--solo {
  animation: export-mascot-solo-run 2.8s ease-in-out infinite;
}

.export-mascot__img {
  width: 96px;
  height: 96px;
  object-fit: contain;
  display: block;
  user-select: none;
  pointer-events: none;
}

.export-mascot__img--solo {
  width: 96px;
  height: 96px;
}

.export-progress-tip {
  margin: 0 0 16px;
  min-height: 44px;
  color: #606266;
  font-size: 14px;
  line-height: 1.7;
}

.export-progress-eta {
  margin: 10px 0 0;
  color: #409eff;
  font-size: 13px;
}

.export-progress-status {
  margin: 6px 0 0;
  color: #909399;
  font-size: 13px;
}

@keyframes export-mascot-run {
  0% {
    transform: translateX(-150px) translateY(0) scaleX(1);
    animation-timing-function: cubic-bezier(0.45, 0.05, 0.55, 0.95);
  }
  12% {
    transform: translateX(-110px) translateY(-1px) scaleX(1);
    animation-timing-function: cubic-bezier(0.2, 0.8, 0.3, 1);
  }
  28% {
    transform: translateX(40px) translateY(-4px) scaleX(1);
    animation-timing-function: cubic-bezier(0.55, 0, 0.75, 0.45);
  }
  48% {
    transform: translateX(150px) translateY(0) scaleX(1);
    animation-timing-function: step-end;
  }
  50% {
    transform: translateX(150px) translateY(0) scaleX(-1);
    animation-timing-function: cubic-bezier(0.45, 0.05, 0.55, 0.95);
  }
  62% {
    transform: translateX(110px) translateY(-1px) scaleX(-1);
    animation-timing-function: cubic-bezier(0.2, 0.8, 0.3, 1);
  }
  78% {
    transform: translateX(-40px) translateY(-4px) scaleX(-1);
    animation-timing-function: cubic-bezier(0.55, 0, 0.75, 0.45);
  }
  100% {
    transform: translateX(-150px) translateY(0) scaleX(-1);
  }
}

@keyframes export-mascot-solo-run {
  0% {
    transform: translateX(-180px) translateY(0) scaleX(1);
  }
  45% {
    transform: translateX(180px) translateY(-6px) scaleX(1);
  }
  50% {
    transform: translateX(180px) translateY(0) scaleX(-1);
  }
  95% {
    transform: translateX(-180px) translateY(-6px) scaleX(-1);
  }
  100% {
    transform: translateX(-180px) translateY(0) scaleX(1);
  }
}
</style>
