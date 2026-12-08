<template>
  <span class="wx-emo-text" :class="size">
    <template v-for="(p, i) in parts">
      <img
        v-if="p.type === 'emoji'"
        :key="'e-' + i"
        class="wx-emo-img"
        :src="urlOf(p)"
        :alt="p.code || p.value"
        :title="p.name"
      >
      <span v-else-if="p.type === 'at'" :key="'a-' + i" class="wx-at">{{ p.value }}</span>
      <span v-else :key="'t-' + i">{{ p.value }}</span>
    </template>
  </span>
</template>

<script>
import { splitEmojiParts, emojiUrl } from '@/utils/chatEmoji'

export default {
  name: 'EmojiText',
  props: {
    text: { type: String, default: '' },
    size: { type: String, default: 'md' },
    // 需要高亮的 @名称（不含 @ 前缀），如 ['张三','所有人']
    atNames: { type: Array, default: () => [] }
  },
  computed: {
    parts() {
      const base = splitEmojiParts(this.text)
      const names = (this.atNames || []).map(n => String(n || '').trim()).filter(Boolean)
      if (!names.length) return base
      // 长名优先，避免短名抢匹配
      names.sort((a, b) => b.length - a.length)
      const out = []
      base.forEach(p => {
        if (!p || p.type !== 'text') {
          out.push(p)
          return
        }
        this.splitAtParts(p.value, names).forEach(x => out.push(x))
      })
      return out
    }
  },
  methods: {
    urlOf(p) {
      return emojiUrl(p)
    },
    splitAtParts(text, names) {
      const s = String(text == null ? '' : text)
      if (!s) return []
      const parts = []
      let i = 0
      while (i < s.length) {
        if (s.charAt(i) !== '@') {
          let j = i + 1
          while (j < s.length && s.charAt(j) !== '@') j++
          parts.push({ type: 'text', value: s.slice(i, j) })
          i = j
          continue
        }
        let matched = null
        for (let n = 0; n < names.length; n++) {
          const name = names[n]
          const token = '@' + name
          if (s.slice(i, i + token.length) === token) {
            // 命中已选 @名称（含 @所有人）
            matched = token
            break
          }
        }
        if (matched) {
          parts.push({ type: 'at', value: matched })
          i += matched.length
        } else {
          // 未匹配的 @xxx：吃到空白或结束
          let j = i + 1
          while (j < s.length && !/\s/.test(s.charAt(j))) j++
          parts.push({ type: 'text', value: s.slice(i, j) })
          i = j
        }
      }
      return parts
    }
  }
}
</script>

<style scoped>
.wx-emo-text {
  display: inline;
  word-break: break-word;
}
.wx-emo-img {
  display: inline-block;
  width: 24px;
  height: 24px;
  vertical-align: -5px;
  margin: 0 1px;
  object-fit: contain;
}
.wx-emo-text.sm .wx-emo-img {
  width: 16px;
  height: 16px;
  vertical-align: -3px;
}
.wx-emo-text.lg .wx-emo-img {
  width: 28px;
  height: 28px;
  vertical-align: -6px;
}
.wx-at {
  color: #576b95;
}
</style>