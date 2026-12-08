<template>
  <div class="wx-emo-panel">
    <div class="wx-emo-grid">
      <button
        v-for="em in list"
        :key="em.file || em.id"
        type="button"
        class="wx-emo-item"
        :title="em.name"
        @click="$emit('pick', em)"
      >
        <img :src="urlOf(em)" :alt="em.code" draggable="false">
      </button>
    </div>
  </div>
</template>

<script>
import { WECHAT_EMOJIS, emojiUrl } from '@/utils/chatEmoji'

export default {
  name: 'EmojiPanel',
  data() {
    return { list: WECHAT_EMOJIS }
  },
  methods: {
    urlOf(em) {
      return emojiUrl(em)
    }
  }
}
</script>

<style scoped lang="scss">
.wx-emo-panel {
  background: #fff;
  border-bottom: 1px solid #e6ebf5;
  padding: 8px 12px 6px;
}
.wx-emo-grid {
  display: grid;
  grid-template-columns: repeat(15, 1fr);
  gap: 0;
  max-height: 204px;
  overflow: auto;
  background: #fff;
  border: 1px solid #e6ebf5;
  border-radius: 4px;
}
.wx-emo-item {
  border: none;
  background: transparent;
  height: 34px;
  padding: 0;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
}
.wx-emo-item:hover {
  background: #e8f4ff;
}
.wx-emo-item img {
  width: 24px;
  height: 24px;
  object-fit: contain;
  pointer-events: none;
}
</style>
