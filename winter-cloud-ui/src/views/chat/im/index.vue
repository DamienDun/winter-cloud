<template>
  <div class="app-container chat-page" :class="{ 'in-chat': !!current }">
    <div class="wx-shell">
      <!-- 左侧：会话列表 -->
      <aside class="wx-side">
        <div class="wx-side-top">
          <el-input
            ref="sideSearchInput"
            v-model="sideSearch.keyword"
            size="small"
            clearable
            prefix-icon="el-icon-search"
            placeholder="搜索"
            @focus="onSideSearchFocus"
            @input="onSideSearchInput"
            @clear="onSideSearchClear"
          />
          <a v-if="sideSearch.active" class="wx-side-cancel" href="javascript:;" @click.prevent="closeSideSearch">取消</a>
          <el-dropdown v-else trigger="click" @command="onAddCommand">
            <el-button size="small" type="primary" plain icon="el-icon-plus" circle />
            <el-dropdown-menu slot="dropdown">
              <el-dropdown-item command="private" icon="el-icon-user">发起私聊</el-dropdown-item>
              <el-dropdown-item command="group" icon="el-icon-s-custom">创建群聊</el-dropdown-item>
              <el-dropdown-item command="scan" icon="el-icon-full-screen" divided>扫一扫</el-dropdown-item>
              <el-dropdown-item command="myqr" icon="el-icon-picture-outline">我的二维码</el-dropdown-item>
              <el-dropdown-item command="cs" icon="el-icon-service" divided>找客服</el-dropdown-item>
            </el-dropdown-menu>
          </el-dropdown>
        </div>

        <!-- 微信式：搜索结果替换会话列表 -->
        <div v-if="sideSearch.active" class="wx-side-search" v-loading="sideSearch.loading">
          <template v-if="!(sideSearch.keyword || '').trim()">
            <div class="wx-side-empty">搜索会话 / 聊天记录</div>
          </template>
          <template v-else-if="sideSearch.drill">
            <div class="wx-search-sec-hd drill">
              <a href="javascript:;" @click.prevent="sideSearch.drill = null"><i class="el-icon-arrow-left" /> 返回</a>
              <span>{{ sideSearch.drill.title }}</span>
            </div>
            <div
              v-for="row in sideSearch.drill.items"
              :key="row.id"
              class="wx-search-hit"
              @click="jumpToSearchHit(row)"
            >
              <div class="wx-search-hit-main">
                <div class="wx-search-hit-line" v-html="highlightKeyword(row.content, sideSearch.keyword)" />
                <div class="wx-search-hit-meta">
                  <span>{{ row.senderNickName || row.senderUserName || row.senderId }}</span>
                  <span>{{ formatMsgTime(row.gmtCreate) }}</span>
                </div>
              </div>
            </div>
            <div v-if="!sideSearch.drill.items.length" class="wx-side-empty">无相关聊天记录</div>
          </template>
          <template v-else>
            <div v-if="sideConvHits.length" class="wx-search-sec">
              <div class="wx-search-sec-hd">会话</div>
              <div
                v-for="item in sideConvHits"
                :key="'c-' + item.conversation.id"
                class="wx-conv-item"
                @click="pickSideConv(item)"
              >
                <div class="wx-avatar-wrap">
                  <div class="wx-avatar" :class="'t-' + (item.conversation.convType || 'private')">
                    <img v-if="convAvatar(item)" :src="convAvatar(item)" alt="" @error="onAvatarError">
                    <span v-else class="wx-ava-text">{{ convAvatarText(item) }}</span>
                  </div>
                </div>
                <div class="wx-conv-body">
                  <div class="wx-conv-row">
                    <span class="wx-conv-name" v-html="highlightKeyword(displayTitle(item), sideSearch.keyword)" />
                  </div>
                  <div class="wx-conv-preview">{{ item.conversation.lastMsgContent || '' }}</div>
                </div>
              </div>
            </div>
            <div v-if="sideMsgGroups.length" class="wx-search-sec">
              <div class="wx-search-sec-hd">聊天记录</div>
              <div
                v-for="g in sideMsgGroups"
                :key="'g-' + g.conversationId"
                class="wx-conv-item"
                @click="openSideMsgGroup(g)"
              >
                <div class="wx-avatar-wrap">
                  <div class="wx-avatar" :class="'t-' + (g.convType || 'private')">
                    <img v-if="g.avatar" :src="g.avatar" alt="" @error="onAvatarError">
                    <span v-else class="wx-ava-text">{{ (g.title || '群').slice(0, 1) }}</span>
                  </div>
                </div>
                <div class="wx-conv-body">
                  <div class="wx-conv-row">
                    <span class="wx-conv-name">{{ g.title }}</span>
                    <span class="wx-conv-time">{{ formatConvTime(g.latestTime) }}</span>
                  </div>
                  <div class="wx-conv-preview" v-html="highlightKeyword(g.preview, sideSearch.keyword)" />
                  <div v-if="g.count > 1" class="wx-search-count">{{ g.count }}条相关聊天记录</div>
                </div>
              </div>
            </div>
            <div
              v-if="!sideConvHits.length && !sideMsgGroups.length && !sideSearch.loading"
              class="wx-side-empty"
            >无搜索结果</div>
          </template>
        </div>

        <div v-else class="wx-conv-list">
          <div v-if="!conversations.length" class="wx-side-empty">暂无会话</div>
          <template v-for="row in displayConvRows">
            <!-- 折叠会话汇总入口 -->
            <div
              v-if="row._foldBucket"
              :key="'fold-bucket'"
              class="wx-conv-item wx-fold-bucket"
              @click="foldExpanded = !foldExpanded"
            >
              <div class="wx-avatar-wrap">
                <div class="wx-avatar t-fold">
                  <i class="el-icon-folder-opened" />
                </div>
                <i v-if="row.unread > 0" class="wx-dot mute" />
              </div>
              <div class="wx-conv-body">
                <div class="wx-conv-row">
                  <span class="wx-conv-name">折叠的聊天</span>
                  <span class="wx-conv-time">
                    <i :class="foldExpanded ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" />
                  </span>
                </div>
                <div class="wx-conv-row sub">
                  <div class="wx-conv-preview">{{ row.count }}个会话{{ row.unread > 0 ? ' · 有新消息' : '' }}</div>
                </div>
              </div>
            </div>
            <div
              v-else
              :key="row.conversation.id"
              class="wx-conv-item"
              :class="{ active: currentId === row.conversation.id, top: isTop(row), folded: isFold(row) }"
              @click="selectConv(row)"
              @contextmenu.prevent="openConvMenu($event, row)"
            >
              <div class="wx-avatar-wrap" @click.stop="onConvAvatarClick(row)">
                <div class="wx-avatar clickable" :class="'t-' + (row.conversation.convType || 'private')">
                  <img v-if="convAvatar(row)" :src="convAvatar(row)" alt="" @error="onAvatarError">
                  <span v-else class="wx-ava-text">{{ convAvatarText(row) }}</span>
                </div>
                <!-- 免打扰灰点；关注成员强提醒则仍显示红数字 -->
                <i v-if="row.unread > 0 && isMuteEffective(row)" class="wx-dot mute" />
                <i v-else-if="row.unread > 0" class="wx-dot">{{ row.unread > 99 ? '99+' : row.unread }}</i>
              </div>
              <div class="wx-conv-body">
                <div class="wx-conv-row">
                  <span class="wx-conv-name" :title="displayTitle(row)">
                    <i v-if="isRemind(row)" class="el-icon-bell wx-remind-ico" title="提醒" />
                    {{ displayTitle(row) }}
                  </span>
                  <span class="wx-conv-time">{{ formatConvTime(row.conversation.lastMsgTime || row.conversation.gmtCreate) }}</span>
                </div>
                <div class="wx-conv-row sub">
                  <div class="wx-conv-preview">
                    <span v-if="row.conversation.convType === 'group'" class="wx-tag">群</span>
                    <span v-else-if="row.conversation.convType === 'cs'" class="wx-tag cs">客服</span>
                    <span v-if="isAtMe(row)" class="wx-at-me">[有人@我]</span>
                    <emoji-text :text="row.conversation.lastMsgContent || '暂无消息'" size="sm" />
                  </div>
                  <i
                    v-if="isMute(row)"
                    class="el-icon-close-notification wx-mute-ico"
                    title="消息免打扰"
                  />
                </div>
              </div>
            </div>
          </template>
        </div>
      </aside>

      <!-- 右侧：聊天窗 -->
      <section class="wx-main">
        <div v-if="!current" class="wx-empty">
          <i class="el-icon-chat-dot-round" />
          <p>选择一个会话开始聊天</p>
        </div>
        <template v-else>
          <header class="wx-header">
            <div class="wx-header-left">
              <el-button
                type="text"
                class="wx-back"
                icon="el-icon-arrow-left"
                @click="leaveChat"
              >返回</el-button>
              <div class="wx-header-title">
                <div class="wx-header-names">
                  <div class="wx-header-main">{{ headerMainTitle }}</div>
                  <div v-if="headerSubTitle" class="wx-header-sub">{{ headerSubTitle }}</div>
                </div>
                <em v-if="typingText" class="wx-typing">{{ typingText }}</em>
              </div>
            </div>
            <div class="wx-header-actions">
              <!-- 微信：右上角 … 进入聊天信息（查找/免打扰/置顶等） -->
              <el-tooltip content="聊天信息" placement="bottom">
                <el-button type="text" icon="el-icon-more" class="wx-ico-btn" @click="openChatInfo" />
              </el-tooltip>
            </div>
          </header>

          <!-- 微信式：会话内查找覆盖层 -->
          <div v-if="msgSearch.visible" class="wx-find-mask">
            <div class="wx-find-bar">
              <el-input
                ref="msgSearchInput"
                v-model="msgSearch.keyword"
                size="small"
                clearable
                prefix-icon="el-icon-search"
                placeholder="搜索"
                @input="onMsgSearchInput"
                @keyup.enter.native="doMsgSearch"
              />
              <a href="javascript:;" class="wx-find-cancel" @click.prevent="closeMsgSearch">取消</a>
            </div>
            <div class="wx-find-body" v-loading="msgSearch.loading">
              <div v-if="!(msgSearch.keyword || '').trim()" class="wx-find-empty">
                <p>查找聊天内容</p>
                <span>搜索文字消息</span>
              </div>
              <div v-else-if="msgSearch.searched && !msgSearch.list.length" class="wx-find-empty">
                <p>无结果</p>
                <span>未找到相关聊天记录</span>
              </div>
              <template v-else>
                <div
                  v-for="row in msgSearch.list"
                  :key="row.id"
                  class="wx-find-item"
                  @click="jumpToSearchHit(row)"
                >
                  <div class="wx-find-item-top">
                    <span>{{ row.senderNickName || row.senderUserName || row.senderId }}</span>
                    <em>{{ formatMsgTime(row.gmtCreate) }}</em>
                  </div>
                  <div class="wx-find-item-content" v-html="highlightKeyword(row.content, msgSearch.keyword)" />
                </div>
              </template>
            </div>
          </div>

          <div v-show="!msgSearch.visible" class="wx-msg-wrap">
          <!-- 微信：进入会话不自动跳转，由用户点击「有人@我」再定位 -->
          <div
            v-if="pendingAtMeMsgId"
            class="wx-at-jump"
            title="点击定位到@你的消息"
            @click="jumpToPendingAtMe"
          >有人@我</div>
          <div
            class="wx-msg-panel"
            :class="{ 'is-preparing': !msgReady }"
            ref="msgPanel"
            @scroll="onScroll"
          >
            <div v-if="hasMore" class="wx-load-more" @click="loadMore">查看更多消息</div>
            <template v-for="(m, idx) in messages">
              <div
                v-if="shouldShowTime(m, idx)"
                :key="'t-' + m.id"
                class="wx-time-chip"
              >{{ formatMsgTime(m.gmtCreate) }}</div>
              <div
                v-if="m.contentType === 'system' || m.msgStatus === 2"
                :key="'s-' + m.id"
                class="wx-sys"
              >
                <template v-if="m.msgStatus === 2">
                  <span>{{ isMine(m) ? '你撤回了一条消息' : '对方撤回了一条消息' }}</span>
                  <a
                    v-if="canReEdit(m)"
                    href="javascript:;"
                    class="wx-reedit"
                    @click.prevent="reEdit(m)"
                  >重新编辑</a>
                </template>
                <template v-else>
                  <span>{{ m.content }}</span>
                  <a
                    v-if="canRevokeInvite(m)"
                    href="javascript:;"
                    class="wx-reedit"
                    @click.prevent="doRevokeInvite(m)"
                  >撤销</a>
                </template>
              </div>
              <div
                v-else
                :key="m.id"
                :id="'msg-' + m.id"
                class="wx-msg"
                :class="{
                  mine: isMine(m),
                  highlight: String(m.id) === String(highlightMsgId),
                  selecting: multiSelect.active,
                  selected: isMsgSelected(m)
                }"
                @click="onMsgRowClick(m, $event)"
              >
                <label
                  v-if="multiSelect.active"
                  class="wx-msg-check"
                  @click.stop
                >
                  <input
                    type="checkbox"
                    :checked="isMsgSelected(m)"
                    @change="toggleMsgSelect(m)"
                  >
                </label>
                <div
                  class="wx-avatar sm clickable"
                  :class="isMine(m) ? 't-me' : ('t-' + (current.conversation.convType || 'private'))"
                  @click.stop="onMsgAvatarClick(m)"
                >
                  <img :src="msgAvatar(m)" alt="" @error="onAvatarError">
                </div>
                <div class="wx-msg-main">
                  <div v-if="!isMine(m) && current.conversation.convType === 'group'" class="wx-sender">{{ senderLabel(m) }}</div>
                  <div class="wx-bubble-wrap">
                    <div
                      class="wx-bubble"
                      :class="{
                        pic: m.contentType === 'image' && !quoteOf(m),
                        card: m.contentType === 'card',
                        merge: m.contentType === 'merge'
                      }"
                      @contextmenu.prevent="openMsgMenu($event, m)"
                    >
                      <div v-if="quoteOf(m)" class="wx-quote-ref" @click.stop="focusMessage(quoteOf(m).msgId)">
                        <em>{{ quoteOf(m).senderName }}</em>
                        <span>{{ quotePreview(quoteOf(m)) }}</span>
                      </div>
                      <template v-if="m.contentType === 'image'">
                        <el-image :src="mediaUrl(m.content)" class="wx-img" :preview-src-list="[mediaUrl(m.content)]" />
                      </template>
                      <template v-else-if="m.contentType === 'file'">
                        <a :href="mediaUrl(m.content)" target="_blank" class="wx-file" :download="fileLabel(m)">
                          <i class="el-icon-document" />
                          <span>{{ fileLabel(m) }}</span>
                        </a>
                      </template>
                      <template v-else-if="m.contentType === 'card'">
                        <div class="wx-card-msg" @click.stop="openCardFromMsg(m)">
                          <img class="wx-card-msg-ava" :src="cardAvatar(m)" alt="" @error="onAvatarError">
                          <div class="wx-card-msg-meta">
                            <div class="wx-card-msg-name">{{ cardDisplayName(m) }}</div>
                            <div class="wx-card-msg-sub">{{ cardSubText(m) }}</div>
                          </div>
                          <div class="wx-card-msg-foot">个人名片</div>
                        </div>
                      </template>
                      <template v-else-if="m.contentType === 'merge'">
                        <div class="wx-merge-msg" @click.stop="openMergeDetail(m)">
                          <div class="wx-merge-title">{{ mergeTitleOf(m) }}</div>
                          <div
                            v-for="(it, i) in mergePreviewItems(m)"
                            :key="'mp-' + m.id + '-' + i"
                            class="wx-merge-line"
                          >
                            <em>{{ it.senderName || '成员' }}：</em>
                            <span>{{ mergeItemPreview(it) }}</span>
                          </div>
                          <div class="wx-merge-foot">聊天记录</div>
                        </div>
                      </template>
                      <template v-else>
                        <emoji-text
                          :text="m.content"
                          :size="isEmojiOnly(m.content) ? 'lg' : 'md'"
                          :at-names="atNamesOf(m)"
                        />
                      </template>
                    </div>
                    <div v-if="isMine(m)" class="wx-msg-status" :class="{ read: m.peerRead }">{{ readLabel(m) }}</div>
                  </div>
                </div>
              </div>
            </template>
          </div>
          </div>

          <!-- 多选模式操作条 -->
          <footer v-if="multiSelect.active && !msgSearch.visible" class="wx-multi-bar">
            <span class="wx-multi-count">已选 {{ multiSelectedCount }} 条</span>
            <div class="wx-multi-actions">
              <el-button size="mini" :disabled="!multiSelectedCount" :loading="sending" @click="openMultiForward('onebyone')">逐条转发</el-button>
              <el-button type="primary" size="mini" :disabled="!multiSelectedCount" :loading="sending" @click="openMultiForward('merge')">合并转发</el-button>
              <el-button type="text" size="mini" @click="exitMultiSelect">取消</el-button>
            </div>
          </footer>

          <footer v-show="!msgSearch.visible && !multiSelect.active" class="wx-composer">
            <emoji-panel
              v-show="emojiVisible"
              @pick="onEmojiPick"
            />
            <mention-picker
              ref="mentionPicker"
              :visible="mention.visible"
              :members="groupMembers"
              :keyword="mention.keyword"
              :allow-all="canMentionAll"
              :self-id="id"
              @pick="onMentionPick"
              @pick-all="onMentionPickAll"
            />
            <div class="wx-tools">
              <button
                type="button"
                class="wx-tool-btn"
                :class="{ on: emojiVisible }"
                title="表情"
                @click="toggleEmojiPanel"
              >
                <span class="wx-tool-emoji">☺</span>
              </button>
              <button
                v-if="isGroupChat"
                type="button"
                class="wx-tool-btn"
                :class="{ on: mention.visible }"
                title="@成员"
                @click="openMentionByButton"
              >@</button>
              <button type="button" class="wx-tool-btn" title="图片" :disabled="uploading" @click="pickImage">
                <i class="el-icon-picture-outline" />
              </button>
              <button type="button" class="wx-tool-btn" title="文件" :disabled="uploading" @click="pickFile">
                <i class="el-icon-folder-opened" />
              </button>
              <button type="button" class="wx-tool-btn" title="个人名片" :disabled="sending" @click="openCardPicker">
                <i class="el-icon-user" />
              </button>
              <input ref="imageInput" type="file" accept="image/*" class="wx-file-input" @change="onPickImage">
              <input ref="fileInput" type="file" class="wx-file-input" @change="onPickFile">
              <span v-if="uploading" class="wx-uploading">上传中…</span>
              <el-tooltip content="Enter 发送，Shift+Enter 换行；群聊输入@可提醒成员" placement="top">
                <i class="el-icon-info wx-tool-info" />
              </el-tooltip>
            </div>
            <div v-if="quote" class="wx-quote-bar">
              <div class="wx-quote-bar-main">
                <em>{{ quote.senderName }}</em>
                <span>{{ quotePreview(quote) }}</span>
              </div>
              <i class="el-icon-close" title="取消引用" @click="quote = null" />
            </div>
            <el-input
              ref="draftInput"
              type="textarea"
              :rows="3"
              resize="none"
              v-model="draft"
              :placeholder="isGroupChat ? '输入消息，@ 可提醒成员' : '输入消息'"
              @keydown.native="onDraftKeydown"
              @input="onDraftInput"
            />
            <div class="wx-composer-bar">
              <span class="wx-hint">{{ draft.length ? draft.length + ' 字' : '' }}</span>
              <el-button
                type="success"
                size="mini"
                :disabled="!draft.trim()"
                :loading="sending"
                @click="doSend"
              >发送</el-button>
            </div>
          </footer>
        </template>
      </section>
    </div>

    <!-- 会话列表右键：无需进聊天框即可处理 -->
    <ul
      v-show="convMenu.visible"
      class="wx-ctx"
      :style="{ left: convMenu.x + 'px', top: convMenu.y + 'px' }"
      @click.stop
    >
      <li @click="convMarkUnread">标为未读</li>
      <li @click="convHide">不显示该聊天</li>
      <li class="danger" @click="convDelete">删除该聊天</li>
    </ul>

    <!-- 消息右键菜单 -->
    <ul
      v-show="msgMenu.visible"
      class="wx-ctx"
      :style="{ left: msgMenu.x + 'px', top: msgMenu.y + 'px' }"
      @click.stop
    >
      <li @click="copyMsg(msgMenu.msg); closeMsgMenu()">复制</li>
      <li @click="openForward(msgMenu.msg); closeMsgMenu()">转发</li>
      <li @click="enterMultiSelect(msgMenu.msg); closeMsgMenu()">多选</li>
      <li @click="quoteMsg(msgMenu.msg); closeMsgMenu()">引用</li>
      <li v-if="msgMenu.msg && isMine(msgMenu.msg)" @click="doRecall(msgMenu.msg); closeMsgMenu()">撤回</li>
    </ul>

    <el-dialog :title="forwardDialogTitle" :visible.sync="forwardVisible" width="360px" append-to-body>
      <div class="wx-forward-list">
        <div
          v-for="item in conversations"
          :key="'fw-' + item.conversation.id"
          class="wx-forward-item"
          @click="confirmForward(item)"
        >
          <div class="wx-avatar sm" :class="'t-' + (item.conversation.convType || 'private')">
            <img v-if="convAvatar(item)" :src="convAvatar(item)" alt="" @error="onAvatarError">
            <span v-else class="wx-ava-text">{{ convAvatarText(item) }}</span>
          </div>
          <span>{{ displayTitle(item) }}</span>
        </div>
        <div v-if="!conversations.length" class="wx-side-empty">暂无会话</div>
      </div>
    </el-dialog>

    <!-- 合并转发详情 -->
    <el-dialog
      :title="mergeView.title || '聊天记录'"
      :visible.sync="mergeView.visible"
      width="420px"
      append-to-body
      custom-class="wx-merge-dialog"
    >
      <div class="wx-merge-detail">
        <div v-for="(it, i) in mergeView.items" :key="'md-' + i" class="wx-merge-detail-item">
          <div class="wx-merge-detail-hd">
            <span>{{ it.senderName || '成员' }}</span>
            <em v-if="it.time">{{ formatMsgTime(it.time) }}</em>
          </div>
          <div class="wx-merge-detail-bd">
            <template v-if="it.contentType === 'image'">
              <el-image :src="mediaUrl(it.content)" class="wx-img sm" :preview-src-list="[mediaUrl(it.content)]" />
            </template>
            <template v-else-if="it.contentType === 'file'">
              <a :href="mediaUrl(it.content)" target="_blank" class="wx-file">{{ it.fileName || '文件' }}</a>
            </template>
            <template v-else-if="it.contentType === 'card'">
              [个人名片] {{ it.nickName || it.userName || it.content || '' }}
            </template>
            <template v-else-if="it.contentType === 'merge'">
              [聊天记录] {{ it.content || '' }}
            </template>
            <template v-else>
              <emoji-text :text="it.content || ''" size="sm" />
            </template>
          </div>
        </div>
        <div v-if="!mergeView.items.length" class="wx-side-empty">无记录</div>
      </div>
    </el-dialog>

    <el-dialog title="发起私聊" :visible.sync="privateVisible" width="520px" append-to-body>
      <el-form label-width="90px">
        <el-form-item label="找人">
          <el-input
            v-model="peerKeyword"
            placeholder="用户ID/账号精确，或昵称模糊，回车搜索"
            clearable
            @input="onPeerKeywordInput"
            @keyup.enter.native="doSearchUser"
          >
            <el-button slot="append" icon="el-icon-search" @click="doSearchUser">搜索</el-button>
          </el-input>
        </el-form-item>
      </el-form>
      <div v-if="searchUsers.length" class="wx-user-list">
        <div
          v-for="u in searchUsers"
          :key="u.userId"
          class="wx-user-item"
          :class="{ active: String(selectedPeerId) === String(u.userId) }"
          @click="onPickUser(u)"
          @dblclick="confirmPrivate"
        >
          <div class="wx-avatar sm t-private"><img :src="resolveAvatar(u.avatar)" alt="" @error="onAvatarError"></div>
          <div>
            <div class="wx-user-name">ID {{ u.userId }} · {{ u.nickName || u.userName }}</div>
            <div class="wx-user-sub">账号 {{ u.userName }}</div>
          </div>
        </div>
      </div>
      <div v-else-if="searched" class="search-empty">未找到用户，请确认用户ID、账号或昵称</div>
      <div slot="footer">
        <el-button @click="privateVisible = false">取消</el-button>
        <el-button type="primary" :disabled="!canConfirmPrivate" @click="confirmPrivate">发起聊天</el-button>
      </div>
    </el-dialog>

    <el-dialog title="创建群聊" :visible.sync="groupVisible" width="520px" append-to-body>
      <el-form label-width="90px">
        <el-form-item label="群名称">
          <el-input v-model="groupForm.groupName" placeholder="给群起个名字" />
        </el-form-item>
        <el-form-item label="成员">
          <el-input
            v-model="groupMemberKeyword"
            placeholder="用户ID/账号精确，或昵称模糊"
            clearable
            @keyup.enter.native="searchGroupMembers"
          >
            <el-button slot="append" icon="el-icon-search" @click="searchGroupMembers">搜索</el-button>
          </el-input>
          <div v-if="groupSelectedList.length" class="wx-picked">
            <el-tag
              v-for="u in groupSelectedList"
              :key="u.userId"
              size="small"
              closable
              @close="unpickGroupMember(u)"
            >ID {{ u.userId }} · {{ u.nickName || u.userName }}</el-tag>
          </div>
          <div v-if="groupSearchUsers.length" class="wx-user-list">
            <div
              v-for="u in groupSearchUsers"
              :key="u.userId"
              class="wx-user-item"
              :class="{ active: isGroupPicked(u) }"
              @click="toggleGroupMember(u)"
            >
              <el-checkbox class="wx-pick-box" :value="isGroupPicked(u)" />
              <div class="wx-avatar sm t-group"><img :src="resolveAvatar(u.avatar)" alt="" @error="onAvatarError"></div>
              <div>
                <div class="wx-user-name">ID {{ u.userId }} · {{ u.nickName || u.userName }}</div>
                <div class="wx-user-sub">账号 {{ u.userName }}</div>
              </div>
            </div>
          </div>
          <div v-else-if="groupMemberSearched" class="search-empty">未找到用户</div>
        </el-form-item>
        <el-form-item label="公告">
          <el-input v-model="groupForm.announcement" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="groupVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmGroup">创建</el-button>
      </div>
    </el-dialog>

    <group-panel
      :visible.sync="groupPanelVisible"
      :conversation-id="currentId"
      :item="current"
      @changed="onGroupChanged"
      @quit="onGroupQuit"
      @profile="openUserCard"
      @search="onGroupSearch"
      @cleared="onHistoryCleared"
      @unread="onMarkedUnread"
      @hidden="onConversationRemoved"
      @deleted="onConversationRemoved"
    />

    <!-- 多人邀请：勾选要撤销的成员 -->
    <el-dialog
      title="撤销邀请"
      :visible.sync="inviteRevoke.visible"
      width="400px"
      append-to-body
    >
      <p class="invite-revoke-tip">请选择要移出本群的成员：</p>
      <el-checkbox
        :indeterminate="inviteRevokeIndeterminate"
        v-model="inviteRevokeCheckAll"
        @change="onInviteRevokeCheckAll"
      >全选</el-checkbox>
      <el-checkbox-group v-model="inviteRevoke.selected" class="invite-revoke-list" @change="onInviteRevokeSelectedChange">
        <el-checkbox
          v-for="u in inviteRevoke.candidates"
          :key="u.userId"
          :label="u.userId"
        >{{ u.name }}</el-checkbox>
      </el-checkbox-group>
      <div slot="footer">
        <el-button @click="inviteRevoke.visible = false">取消</el-button>
        <el-button type="primary" :disabled="!inviteRevoke.selected.length" @click="confirmRevokeInvite">确定撤销</el-button>
      </div>
    </el-dialog>

    <chat-info-panel
      :visible.sync="chatInfoVisible"
      :item="current"
      @changed="onChatSettingsChanged"
      @profile="openUserCard"
      @search="onPrivateSearch"
      @cleared="onHistoryCleared"
      @unread="onMarkedUnread"
      @hidden="onConversationRemoved"
      @deleted="onConversationRemoved"
    />

    <!-- 用户名片 -->
    <el-dialog
      :visible.sync="userCard.visible"
      width="380px"
      append-to-body
      custom-class="wx-card-dialog"
      :show-close="true"
      @closed="onUserCardClosed"
    >
      <div v-loading="userCard.loading" class="wx-card">
        <div class="wx-card-cover">
          <img class="wx-card-avatar" :src="resolveAvatar(userCard.data && userCard.data.avatar)" alt="" @error="onAvatarError">
        </div>
        <div class="wx-card-body" v-if="userCard.data">
          <div class="wx-card-name">
            {{ userCard.data.nickName || userCard.data.userName || ('用户' + userCard.data.userId) }}
            <i v-if="userCard.data.sex === '0'" class="el-icon-male sex-m" title="男" />
            <i v-else-if="userCard.data.sex === '1'" class="el-icon-female sex-f" title="女" />
          </div>
          <div class="wx-card-rows">
            <div class="wx-card-row"><span>账号</span><em>{{ userCard.data.userName || '-' }}</em></div>
            <div class="wx-card-row"><span>用户ID</span><em>{{ userCard.data.userId || '-' }}</em></div>
            <div class="wx-card-row"><span>性别</span><em>{{ sexLabel(userCard.data.sex) }}</em></div>
            <div class="wx-card-row" v-if="userCard.data.deptName"><span>部门</span><em>{{ userCard.data.deptName }}</em></div>
          </div>
          <div class="wx-card-actions" v-if="!userCard.data.self">
            <el-button v-if="currentId" type="primary" plain style="width: 100%; margin-bottom: 8px" @click="sendCardFromUserCard">发送名片到当前会话</el-button>
            <el-button type="success" style="width: 100%" @click="chatFromCard">发消息</el-button>
          </div>
          <div class="wx-card-actions" v-else>
            <el-button v-if="currentId" type="primary" plain style="width: 100%; margin-bottom: 8px" @click="sendCardFromUserCard">发送我的名片</el-button>
            <el-button type="primary" plain style="width: 100%" @click="openMyQr">我的二维码</el-button>
          </div>
        </div>
        <div v-else-if="!userCard.loading" class="wx-card-empty">未找到用户信息</div>
      </div>
    </el-dialog>

    <!-- 扫一扫 -->
    <scan-qr-dialog
      :visible.sync="scanVisible"
      @joined-group="onScanJoinedGroup"
      @open-user="onScanOpenUser"
    />

    <!-- 选择要发送的个人名片 -->
    <el-dialog title="发送个人名片" :visible.sync="cardPicker.visible" width="420px" append-to-body>
      <el-input
        v-model="cardPicker.keyword"
        placeholder="用户ID/账号精确，或昵称模糊"
        clearable
        @keyup.enter.native="searchCardUsers"
      >
        <el-button slot="append" icon="el-icon-search" @click="searchCardUsers">搜索</el-button>
      </el-input>
      <div v-if="isGroupChat && groupMembers.length" class="wx-card-pick-sec">
        <div class="wx-card-pick-title">本群成员</div>
        <div class="wx-card-pick-list">
          <div
            v-for="m in groupMembers"
            :key="'gm-' + m.userId"
            class="wx-card-pick-item"
            @click="sendPickedCard(m)"
          >
            <img :src="resolveAvatar(m.avatar)" alt="" @error="onAvatarError">
            <div>
              <div>{{ memberPickName(m) }}</div>
              <small>ID {{ m.userId }}</small>
            </div>
          </div>
        </div>
      </div>
      <div class="wx-card-pick-sec">
        <div class="wx-card-pick-title">搜索结果</div>
        <div class="wx-card-pick-list">
          <div
            v-for="u in cardPicker.users"
            :key="'su-' + u.userId"
            class="wx-card-pick-item"
            @click="sendPickedCard(u)"
          >
            <img :src="resolveAvatar(u.avatar)" alt="" @error="onAvatarError">
            <div>
              <div>{{ u.nickName || u.userName || ('用户' + u.userId) }}</div>
              <small>账号 {{ u.userName }} · ID {{ u.userId }}</small>
            </div>
          </div>
          <div v-if="cardPicker.searched && !cardPicker.users.length" class="wx-side-empty">未找到用户</div>
        </div>
      </div>
    </el-dialog>

    <!-- 我的二维码：他人扫码可发起私聊 -->
    <el-dialog title="我的二维码" :visible.sync="myQrVisible" width="320px" append-to-body>
      <div class="wx-my-qr">
        <img v-if="myQrImageUrl" :src="myQrImageUrl" alt="我的二维码">
        <p>{{ nickName || name || ('用户' + id) }}</p>
        <small>扫一扫可与我私聊</small>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import {
  listConversations, openPrivate, searchChatUsers, getChatUserProfile, createGroup, historyMessages, searchMessages,
  sendMessage, markRead, recallMessage, revokeInvite, listMembers, getGroupDetail,
  updateConversationSettings, markConversationUnread, deleteConversationChat
} from '@/api/chat/im'
import { uploadFile } from '@/api/file/upload'
import { startCs } from '@/api/chat/cs'
import chatWs from '@/utils/chatWebSocket'
import { mapGetters } from 'vuex'
import defAva from '@/assets/images/profile.jpg'
import GroupPanel from './GroupPanel.vue'
import ChatInfoPanel from './ChatInfoPanel.vue'
import EmojiPanel from './EmojiPanel.vue'
import EmojiText from './EmojiText.vue'
import ScanQrDialog from './ScanQrDialog.vue'
import MentionPicker from './MentionPicker.vue'
import { isEmojiOnly } from '@/utils/chatEmoji'

export default {
  name: 'ChatIndex',
  components: { GroupPanel, ChatInfoPanel, EmojiPanel, EmojiText, ScanQrDialog, MentionPicker },
  data() {
    return {
      conversations: [],
      current: null,
      currentId: null,
      messages: [],
      draft: '',
      emojiVisible: false,
      // 群聊 @：成员缓存 + 选人浮层 + 已选映射
      groupMembers: [],
      groupMyRole: '',
      mention: { visible: false, keyword: '', atStart: -1 },
      draftMentions: [],
      mentionAllPending: false,
      uploading: false,
      quote: null,
      forwardVisible: false,
      forwardMsg: null,
      // single | onebyone | merge
      forwardMode: 'single',
      forwardMsgs: [],
      // 聊天记录多选
      multiSelect: { active: false, ids: {} },
      mergeView: { visible: false, title: '', items: [] },
      sending: false,
      hasMore: true,
      privateVisible: false,
      peerKeyword: '',
      selectedPeerId: null,
      searchUsers: [],
      searched: false,
      groupVisible: false,
      groupForm: { groupName: '', announcement: '' },
      groupMemberKeyword: '',
      groupSearchUsers: [],
      groupMemberSearched: false,
      groupSelected: {},
      groupPanelVisible: false,
      chatInfoVisible: false,
      scanVisible: false,
      myQrVisible: false,
      typingText: '',
      typingTimer: null,
      unsub: null,
      lastTypingAt: 0,
      readCursors: {},
      msgMenu: { visible: false, x: 0, y: 0, msg: null },
      convMenu: { visible: false, x: 0, y: 0, item: null },
      // 撤销多人邀请时的勾选面板
      inviteRevoke: { visible: false, msg: null, candidates: [], selected: [] },
      inviteRevokeCheckAll: false,
      // 会话列表「折叠的聊天」展开状态
      foldExpanded: false,
      // 发送个人名片选人
      cardPicker: { visible: false, keyword: '', users: [], searched: false },
      loadingOlder: false,
      // 进入会话期间禁止顶部触底加载，避免抢滚动位置
      openingConv: false,
      // 先贴底再淡入，避免先看到顶部再跳到底
      msgReady: true,
      // 贴底：新消息/图片撑高后继续滚到最新
      pinToBottom: true,
      // 群聊：是否优先显示成员群昵称
      showMemberNickname: false,
      userCard: { visible: false, loading: false, data: null },
      // 左侧全局搜索（会话 + 聊天记录）
      sideSearch: {
        active: false,
        keyword: '',
        loading: false,
        msgList: [],
        drill: null,
        timer: null,
        seq: 0
      },
      // 会话内查找覆盖层；backTo=group/private 表示取消时回到上一层资料面板
      msgSearch: {
        visible: false,
        loading: false,
        searched: false,
        keyword: '',
        conversationId: null,
        list: [],
        timer: null,
        seq: 0,
        backTo: null
      },
      highlightMsgId: null,
      highlightTimer: null,
      // 进入会话后的「有人@我」跳转条（不自动定位，用户点击才跳）
      pendingAtMeMsgId: null
    }
  },
  computed: {
    ...mapGetters(['id', 'name', 'avatar', 'nickName']),
    isGroupChat() {
      return !!(this.current && this.current.conversation && this.current.conversation.convType === 'group')
    },
    multiSelectedCount() {
      return Object.keys(this.multiSelect.ids || {}).filter(k => this.multiSelect.ids[k]).length
    },
    inviteRevokeIndeterminate() {
      const n = (this.inviteRevoke.selected || []).length
      const t = (this.inviteRevoke.candidates || []).length
      return n > 0 && n < t
    },
    forwardDialogTitle() {
      if (this.forwardMode === 'onebyone') return '逐条转发到'
      if (this.forwardMode === 'merge') return '合并转发到'
      return '转发到'
    },
    canMentionAll() {
      return this.isGroupChat && (this.groupMyRole === 'owner' || this.groupMyRole === 'admin')
    },
    myQrPayload() {
      return this.id != null ? ('winter-im:user:' + this.id) : ''
    },
    myQrImageUrl() {
      if (!this.myQrPayload) return ''
      return 'https://api.qrserver.com/v1/create-qr-code/?size=200x200&data=' + encodeURIComponent(this.myQrPayload)
    },
    groupSelectedList() {
      return Object.keys(this.groupSelected || {}).map(id => this.groupSelected[id]).filter(Boolean)
    },
    canConfirmPrivate() {
      if (this.selectedPeerId != null) return true
      if (this.searchUsers && this.searchUsers.length === 1) return true
      // 未搜索但填了关键字：允许尝试精确发起（ID/账号）
      return !!(this.peerKeyword || '').trim() && !this.searched
    },
    // 顶栏主标题：有备注显示备注，群聊追加 (人数)
    headerMainTitle() {
      if (!this.current) return ''
      const remark = this.convRemark(this.current)
      const main = remark || this.originalTitle(this.current)
      return this.withMemberCount(this.current, main)
    },
    // 有备注时，副标题显示原名
    headerSubTitle() {
      if (!this.current || !this.convRemark(this.current)) return ''
      return this.originalTitle(this.current)
    },
    /** 会话列表：折叠会话归入「折叠的聊天」桶，可展开 */
    displayConvRows() {
      const list = this.conversations || []
      const folded = []
      const normal = []
      list.forEach(item => {
        if (this.isFold(item)) folded.push(item)
        else normal.push(item)
      })
      if (!folded.length) return normal
      let unread = 0
      let latest = 0
      folded.forEach(item => {
        unread += Number(item.unread) || 0
        const t = new Date((item.conversation && (item.conversation.lastMsgTime || item.conversation.gmtCreate)) || 0).getTime()
        if (t > latest) latest = t
      })
      const bucket = { _foldBucket: true, count: folded.length, unread, _latest: latest }
      const rows = []
      let inserted = false
      normal.forEach(item => {
        const t = new Date((item.conversation && (item.conversation.lastMsgTime || item.conversation.gmtCreate)) || 0).getTime()
        if (!inserted && t < latest) {
          rows.push(bucket)
          if (this.foldExpanded) folded.forEach(f => rows.push(f))
          inserted = true
        }
        rows.push(item)
      })
      if (!inserted) {
        rows.push(bucket)
        if (this.foldExpanded) folded.forEach(f => rows.push(f))
      }
      return rows
    },
    sideConvHits() {
      const kw = (this.sideSearch.keyword || '').trim().toLowerCase()
      if (!kw) return []
      return this.conversations.filter(item => {
        const title = String(this.displayTitle(item) || '').toLowerCase()
        const preview = String((item.conversation && item.conversation.lastMsgContent) || '').toLowerCase()
        return title.indexOf(kw) >= 0 || preview.indexOf(kw) >= 0
      }).slice(0, 20)
    },
    // 按会话聚合聊天记录，贴近微信「N条相关聊天记录」
    sideMsgGroups() {
      const list = this.sideSearch.msgList || []
      const map = {}
      const order = []
      list.forEach(row => {
        const cid = String(row.conversationId)
        if (!map[cid]) {
          map[cid] = {
            conversationId: row.conversationId,
            title: row.convTitle || '会话',
            preview: row.content || '',
            latestTime: row.gmtCreate,
            count: 0,
            items: [],
            convType: 'private',
            avatar: ''
          }
          const conv = this.conversations.find(x => String(x.conversation.id) === cid)
          if (conv) {
            map[cid].title = this.displayTitle(conv)
            map[cid].convType = (conv.conversation && conv.conversation.convType) || 'private'
            map[cid].avatar = this.convAvatar(conv) || ''
          }
          order.push(cid)
        }
        map[cid].count += 1
        map[cid].items.push(row)
      })
      return order.map(id => map[id])
    }
  },
  created() {
    this.refreshConversations()
    chatWs.connect()
    this.unsub = chatWs.onMessage(this.onWs)
    document.addEventListener('click', this.closeAllCtxMenus)
  },
  beforeDestroy() {
    if (this.unsub) this.unsub()
    if (this.typingTimer) clearTimeout(this.typingTimer)
    if (this.highlightTimer) clearTimeout(this.highlightTimer)
    if (this.sideSearch.timer) clearTimeout(this.sideSearch.timer)
    if (this.msgSearch.timer) clearTimeout(this.msgSearch.timer)
    document.removeEventListener('click', this.closeAllCtxMenus)
  },
  methods: {
    onSideSearchFocus() {
      this.sideSearch.active = true
    },
    onSideSearchInput() {
      this.sideSearch.drill = null
      if (this.sideSearch.timer) clearTimeout(this.sideSearch.timer)
      const kw = (this.sideSearch.keyword || '').trim()
      if (!kw) {
        this.sideSearch.msgList = []
        this.sideSearch.loading = false
        return
      }
      // 输入防抖，贴近微信边输边搜
      this.sideSearch.timer = setTimeout(() => this.fetchSideMessages(kw), 280)
    },
    onSideSearchClear() {
      this.sideSearch.msgList = []
      this.sideSearch.drill = null
      this.sideSearch.loading = false
    },
    closeSideSearch() {
      if (this.sideSearch.timer) clearTimeout(this.sideSearch.timer)
      this.sideSearch.active = false
      this.sideSearch.keyword = ''
      this.sideSearch.msgList = []
      this.sideSearch.drill = null
      this.sideSearch.loading = false
    },
    fetchSideMessages(kw) {
      const seq = ++this.sideSearch.seq
      this.sideSearch.loading = true
      searchMessages({ keyword: kw, limit: 50 }).then(res => {
        if (seq !== this.sideSearch.seq) return
        this.sideSearch.msgList = res.data || []
      }).catch(() => {
        if (seq !== this.sideSearch.seq) return
        this.sideSearch.msgList = []
      }).finally(() => {
        if (seq === this.sideSearch.seq) this.sideSearch.loading = false
      })
    },
    pickSideConv(item) {
      this.closeSideSearch()
      this.selectConv(item)
    },
    openSideMsgGroup(g) {
      if (!g) return
      // 仅 1 条：直接跳转；多条：下钻列表（微信二级页）
      if (g.count <= 1 && g.items[0]) {
        this.jumpToSearchHit(g.items[0])
        return
      }
      this.sideSearch.drill = {
        conversationId: g.conversationId,
        title: g.title,
        items: g.items.slice()
      }
    },
    openMsgSearch(conversationId, backTo) {
      this.groupPanelVisible = false
      this.chatInfoVisible = false
      this.closeMsgMenu()
      this.msgSearch.visible = true
      this.msgSearch.loading = false
      this.msgSearch.searched = false
      this.msgSearch.keyword = ''
      this.msgSearch.conversationId = conversationId || this.currentId || null
      this.msgSearch.list = []
      this.msgSearch.backTo = backTo || null
      this.$nextTick(() => {
        const input = this.$refs.msgSearchInput
        if (input && input.focus) input.focus()
      })
    },
    /**
     * 关闭查找。
     * restore=true（默认）：从群/私聊资料进入时取消，回到上一层资料面板（微信同款）；
     * restore=false：点中结果定位消息时，直接回聊天框，不再打开资料面板。
     */
    closeMsgSearch(restore) {
      if (this.msgSearch.timer) clearTimeout(this.msgSearch.timer)
      const backTo = this.msgSearch.backTo
      this.msgSearch.visible = false
      this.msgSearch.loading = false
      this.msgSearch.searched = false
      this.msgSearch.list = []
      this.msgSearch.keyword = ''
      this.msgSearch.conversationId = null
      this.msgSearch.backTo = null
      if (restore === false) return
      if (backTo === 'group') this.groupPanelVisible = true
      else if (backTo === 'private') this.chatInfoVisible = true
    },
    onMsgSearchInput() {
      if (this.msgSearch.timer) clearTimeout(this.msgSearch.timer)
      const kw = (this.msgSearch.keyword || '').trim()
      if (!kw) {
        this.msgSearch.list = []
        this.msgSearch.searched = false
        this.msgSearch.loading = false
        return
      }
      this.msgSearch.timer = setTimeout(() => this.doMsgSearch(), 280)
    },
    onGroupSearch() {
      this.openMsgSearch(this.currentId, 'group')
    },
    onPrivateSearch() {
      this.openMsgSearch(this.currentId, 'private')
    },
    openChatInfo() {
      if (!this.current || !this.current.conversation) return
      if (this.current.conversation.convType === 'group') {
        this.chatInfoVisible = false
        this.groupPanelVisible = true
        return
      }
      this.groupPanelVisible = false
      this.chatInfoVisible = true
    },
    onChatSettingsChanged() {
      this.refreshConversations().then(() => {
        if (!this.currentId) return
        const found = this.conversations.find(x => String(x.conversation.id) === String(this.currentId))
        if (found) {
          this.current = found
          this.showMemberNickname = !!(found.showMemberNickname === 1
            || (found.member && found.member.showMemberNickname === 1))
        }
      })
    },
    onHistoryCleared() {
      this.messages = []
      this.hasMore = false
      this.refreshConversations()
    },
    /** 标为未读后退出当前会话，避免立刻 markRead 清掉红点 */
    onMarkedUnread() {
      this.leaveChat()
      this.refreshConversations()
    },
    /** 不显示 / 删除聊天后离开并刷新列表 */
    onConversationRemoved() {
      this.leaveChat()
      this.refreshConversations()
    },
    closeAllCtxMenus() {
      this.closeMsgMenu()
      this.closeConvMenu()
    },
    openConvMenu(e, item) {
      if (!item || !item.conversation) return
      this.closeMsgMenu()
      this.convMenu = { visible: true, x: e.clientX, y: e.clientY, item }
    },
    closeConvMenu() {
      if (this.convMenu.visible) this.convMenu.visible = false
    },
    convIdOfMenu() {
      const item = this.convMenu.item
      return item && item.conversation && item.conversation.id
    },
    // 列表右键：标为未读（当前会话则先退出，避免立刻已读清掉）
    convMarkUnread() {
      const cid = this.convIdOfMenu()
      const item = this.convMenu.item
      this.closeConvMenu()
      if (!cid) return
      markConversationUnread(cid).then(() => {
        this.$message.success('已标为未读')
        if (String(cid) === String(this.currentId)) this.leaveChat()
        else if (item) this.$set(item, 'unread', Math.max(Number(item.unread) || 0, 1))
        this.refreshConversations()
      })
    },
    convHide() {
      const cid = this.convIdOfMenu()
      this.closeConvMenu()
      if (!cid) return
      this.$confirm('不显示后可从会话列表消失；有新消息时会重新出现。', '不显示该聊天', {
        confirmButtonText: '不显示',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        return updateConversationSettings(cid, { hideFlag: 1 }).then(() => {
          this.$message.success('已不显示')
          if (String(cid) === String(this.currentId)) this.leaveChat()
          this.refreshConversations()
        })
      }).catch(() => {})
    },
    convDelete() {
      const cid = this.convIdOfMenu()
      this.closeConvMenu()
      if (!cid) return
      this.$confirm('将删除该聊天（清空你这边的记录并不再显示）。有新消息时会重新出现。', '删除该聊天', {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        return deleteConversationChat(cid).then(() => {
          this.$message.success('已删除')
          if (String(cid) === String(this.currentId)) this.leaveChat()
          this.refreshConversations()
        })
      }).catch(() => {})
    },
    isMute(item) {
      return !!(item && (item.mute === 1 || (item.member && item.member.mute === 1)))
    },
    isFold(item) {
      return !!(item && (item.foldFlag === 1 || (item.member && item.member.foldFlag === 1)))
    },
    /** 免打扰生效：关注成员发言或本地 followNotify 时改为强提醒（红点） */
    isMuteEffective(item) {
      if (!this.isMute(item)) return false
      if (item && item.followNotify) return false
      return true
    },
    followMemberIdSet(item) {
      const raw = (item && item.followMemberIds != null)
        ? item.followMemberIds
        : (item && item.member && item.member.followMemberIds)
      let arr = []
      if (Array.isArray(raw)) arr = raw
      else if (typeof raw === 'string' && raw) {
        try { arr = JSON.parse(raw) || [] } catch (e) { arr = [] }
      }
      return new Set(arr.map(x => String(x)))
    },
    isTop(item) {
      return !!(item && (item.topFlag === 1 || (item.member && item.member.topFlag === 1)))
    },
    isRemind(item) {
      return !!(item && (item.remindFlag === 1 || (item.member && item.member.remindFlag === 1)))
    },
    /** 关注成员发言：免打扰会话仍标红未读 */
    applyFollowNotifyFromMsg(msg) {
      if (!msg || msg.senderId == null) return
      if (String(msg.senderId) === String(this.id)) return
      if (String(msg.conversationId) === String(this.currentId)) return
      const found = this.conversations.find(x => String(x.conversation.id) === String(msg.conversationId))
      if (!found || !this.isMute(found)) return
      if (this.followMemberIdSet(found).has(String(msg.senderId))) {
        this.$set(found, 'followNotify', true)
      }
    },
    doMsgSearch() {
      const kw = (this.msgSearch.keyword || '').trim()
      if (!kw) {
        this.msgSearch.list = []
        this.msgSearch.searched = false
        return
      }
      const seq = ++this.msgSearch.seq
      this.msgSearch.loading = true
      const params = { keyword: kw, limit: 50 }
      if (this.msgSearch.conversationId) {
        params.conversationId = this.msgSearch.conversationId
      }
      searchMessages(params).then(res => {
        if (seq !== this.msgSearch.seq) return
        this.msgSearch.list = res.data || []
        this.msgSearch.searched = true
      }).catch(() => {
        if (seq !== this.msgSearch.seq) return
        this.msgSearch.list = []
        this.msgSearch.searched = true
      }).finally(() => {
        if (seq === this.msgSearch.seq) this.msgSearch.loading = false
      })
    },
    // 结果高亮：转义 HTML，关键词绿色（微信检索强调色）
    highlightKeyword(text, keyword) {
      const raw = text == null ? '' : String(text)
      const esc = raw
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
      const kw = (keyword || '').trim()
      if (!kw) return esc
      const kwEsc = kw.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
      try {
        return esc.replace(new RegExp(kwEsc, 'gi'), m => '<em class="hit">' + m + '</em>')
      } catch (e) {
        return esc
      }
    },
    jumpToSearchHit(row) {
      if (!row || !row.conversationId) return
      // 点结果进入消息：不回资料层
      this.closeMsgSearch(false)
      this.closeSideSearch()
      const go = () => this.focusMessage(row.id)
      if (String(this.currentId) === String(row.conversationId) && this.messages.length) {
        go()
        return
      }
      const openAndFocus = (item) => {
        if (!item) {
          this.$message.warning('会话不存在或已退出')
          return
        }
        this.selectConv(item).then(go)
      }
      const found = this.conversations.find(x => String(x.conversation.id) === String(row.conversationId))
      if (found) {
        openAndFocus(found)
        return
      }
      this.refreshConversations().then(() => {
        openAndFocus(this.conversations.find(x => String(x.conversation.id) === String(row.conversationId)))
      })
    },
    // 定位到目标消息：若不在当前窗口则向上翻页加载
    focusMessage(msgId, attempt) {
      if (msgId == null) return
      const tries = attempt || 0
      const hit = this.messages.find(m => String(m.id) === String(msgId))
      if (hit) {
        this.flashHighlight(msgId)
        return
      }
      if (!this.hasMore || tries >= 20) {
        this.$message.info('该消息过早，未能加载到本地窗口')
        return
      }
      const firstId = this.messages.length ? this.messages[0].id : null
      this.loadHistory(firstId).then(() => {
        this.focusMessage(msgId, tries + 1)
      })
    },
    flashHighlight(msgId) {
      this.highlightMsgId = msgId
      this.$nextTick(() => {
        const el = document.getElementById('msg-' + msgId)
        if (el && el.scrollIntoView) {
          el.scrollIntoView({ block: 'center', behavior: 'smooth' })
        }
      })
      if (this.highlightTimer) clearTimeout(this.highlightTimer)
      // 微信：定位后短暂高亮再淡出
      this.highlightTimer = setTimeout(() => {
        this.highlightMsgId = null
      }, 2200)
    },
    onAddCommand(cmd) {
      if (cmd === 'private') this.openPrivateDialog()
      else if (cmd === 'group') this.openGroupDialog()
      else if (cmd === 'scan') this.scanVisible = true
      else if (cmd === 'myqr') this.openMyQr()
      else if (cmd === 'cs') this.startCustomer()
    },
    openMyQr() {
      if (this.userCard && this.userCard.visible) this.userCard.visible = false
      this.myQrVisible = true
    },
    // 扫码入群成功后刷新并进入该群
    onScanJoinedGroup(conversationId) {
      if (conversationId == null) return
      this.refreshConversations().then(() => {
        const found = this.conversations.find(x => String(x.conversation.id) === String(conversationId))
        if (found) this.selectConv(found)
      })
    },
    // 扫用户码 → 发起私聊
    onScanOpenUser(userId) {
      if (userId == null) return
      openPrivate(String(userId)).then(res => {
        this.refreshConversations().then(() => {
          const found = this.conversations.find(x => String(x.conversation.id) === String(res.data.id))
          if (found) this.selectConv(found)
        })
      })
    },
    sexLabel(sex) {
      if (sex === '0') return '男'
      if (sex === '1') return '女'
      return '未知'
    },
    onConvAvatarClick(item) {
      if (!item || !item.conversation) return
      // 群聊：进入会话并打开群资料
      if (item.conversation.convType === 'group') {
        this.selectConv(item)
        this.$nextTick(() => { this.groupPanelVisible = true })
        return
      }
      if (item.peerUserId) this.openUserCard(item.peerUserId)
    },
    onMsgAvatarClick(m) {
      if (!m) return
      if (this.isMine(m)) {
        this.openUserCard(this.id)
        return
      }
      // 私聊/客服用对端 ID；群聊用发送者 ID
      const uid = (this.current && this.current.conversation && this.current.conversation.convType !== 'group'
        && this.current.peerUserId)
        ? this.current.peerUserId
        : m.senderId
      this.openUserCard(uid)
    },
    openUserCard(userId) {
      if (userId == null || userId === '') return
      this.userCard = { visible: true, loading: true, data: null }
      // 自己：直接用登录态资料，避免多余请求
      if (String(userId) === String(this.id)) {
        this.userCard.data = {
          userId: this.id,
          userName: this.name,
          nickName: this.nickName,
          avatar: this.avatar,
          sex: '',
          self: true
        }
        this.userCard.loading = false
        return
      }
      getChatUserProfile(userId).then(res => {
        this.userCard.data = res.data || null
        if (this.userCard.data) this.userCard.data.self = false
      }).catch(() => {
        this.userCard.data = null
      }).finally(() => {
        this.userCard.loading = false
      })
    },
    onUserCardClosed() {
      this.userCard = { visible: false, loading: false, data: null }
    },
    chatFromCard() {
      const u = this.userCard.data
      if (!u || !u.userId) return
      const peer = u.userName || String(u.userId)
      this.userCard.visible = false
      openPrivate(peer).then(res => {
        this.refreshConversations().then(() => {
          const found = this.conversations.find(x => String(x.conversation.id) === String(res.data.id))
          if (found) this.selectConv(found)
        })
      })
    },
    // 头像地址：兼容相对路径、完整 URL、本地默认图
    resolveAvatar(url) {
      if (!url) return defAva
      const s = String(url).trim()
      if (!s) return defAva
      if (/^(https?:|data:|blob:)/i.test(s)) return s
      // webpack 打包后的本地资源
      if (s.indexOf('/static/') === 0 || s.indexOf('data:image') === 0) return s
      const base = process.env.VUE_APP_BASE_API || ''
      if (s.charAt(0) === '/') return base + s
      return base + '/' + s
    },
    onAvatarError(e) {
      if (e && e.target) e.target.src = defAva
    },
    convAvatar(item) {
      if (!item) return defAva
      // 群聊无头像时返回空，走文字占位，避免和私聊默认图撞脸
      if (item.conversation && item.conversation.convType === 'group') {
        const a = item.conversation.avatar
        if (!a || !String(a).trim()) return ''
        return this.resolveAvatar(a)
      }
      return this.resolveAvatar(item.peerAvatar)
    },
    convAvatarText(item) {
      const t = this.displayTitle(item) || '群'
      return String(t).slice(0, 1)
    },
    msgAvatar(m) {
      if (this.isMine(m)) return this.resolveAvatar(this.avatar)
      if (this.current && this.current.conversation && this.current.conversation.convType !== 'group') {
        return this.resolveAvatar(this.current.peerAvatar)
      }
      // 群聊必须用发送者自己的头像，缺省才回落默认图
      return this.resolveAvatar(m && m.senderAvatar)
    },
    parseExtra(m) {
      if (!m || !m.extraJson) return {}
      try {
        const obj = typeof m.extraJson === 'string' ? JSON.parse(m.extraJson) : m.extraJson
        return obj || {}
      } catch (e) {
        return {}
      }
    },
    /** 邀请人可在时限内撤销仍未撤销的被邀请人 */
    canRevokeInvite(m) {
      if (!m || m.contentType !== 'system' || m.msgStatus === 2) return false
      if (!this.isMine(m)) return false
      const extra = this.parseExtra(m)
      if (extra.sysType !== 'invite') return false
      if (extra.revoked === true || extra.revoked === 'true') return false
      if (!this.listRevokableInvitees(m).length) return false
      const created = m.gmtCreate ? new Date(m.gmtCreate).getTime() : 0
      if (!created) return true
      const windowSec = Number(extra.revokeWindowSeconds) || 120
      return Date.now() - created <= windowSec * 1000
    },
    /** 仍可撤销的被邀请人（原始名单减去已撤销） */
    listRevokableInvitees(m) {
      const extra = this.parseExtra(m)
      const invited = (extra.activeInvitedUserIds && extra.activeInvitedUserIds.length)
        ? extra.activeInvitedUserIds
        : (extra.invitedUserIds || [])
      const names = (extra.activeInvitedNames && extra.activeInvitedNames.length)
        ? extra.activeInvitedNames
        : (extra.invitedNames || [])
      const revoked = (extra.revokedUserIds || []).map(id => String(id))
      const list = []
      invited.forEach((id, idx) => {
        if (id == null) return
        if (revoked.includes(String(id))) return
        list.push({
          userId: id,
          name: names[idx] || ('用户' + id)
        })
      })
      return list
    },
    doRevokeInvite(m) {
      if (!m || !m.id) return
      const candidates = this.listRevokableInvitees(m)
      if (!candidates.length) {
        this.$message.info('没有可撤销的成员')
        return
      }
      // 仅一人：直接确认；多人：勾选后撤销
      if (candidates.length === 1) {
        const only = candidates[0]
        this.$confirm('撤销后「' + only.name + '」将移出本群。确定撤销？', '撤销邀请', { type: 'warning' }).then(() => {
          this.submitRevokeInvite(m, [only.userId])
        }).catch(() => {})
        return
      }
      this.inviteRevoke = {
        visible: true,
        msg: m,
        candidates: candidates,
        selected: candidates.map(c => c.userId)
      }
      this.inviteRevokeCheckAll = true
    },
    onInviteRevokeCheckAll(val) {
      this.inviteRevoke.selected = val
        ? this.inviteRevoke.candidates.map(c => c.userId)
        : []
    },
    onInviteRevokeSelectedChange(val) {
      const total = this.inviteRevoke.candidates.length
      this.inviteRevokeCheckAll = total > 0 && (val || []).length === total
    },
    confirmRevokeInvite() {
      const m = this.inviteRevoke.msg
      const ids = this.inviteRevoke.selected || []
      if (!m || !ids.length) return
      this.submitRevokeInvite(m, ids).then(() => {
        this.inviteRevoke.visible = false
      })
    },
    submitRevokeInvite(m, userIds) {
      return revokeInvite(m.id, userIds).then(res => {
        const updated = res.data || m
        const idx = this.messages.findIndex(x => String(x.id) === String(m.id))
        if (idx >= 0) this.$set(this.messages, idx, updated)
        this.$message.success('已撤销邀请')
        this.refreshConversations()
      })
    },
    // 微信：自己撤回的文本消息，短时间内可重新编辑
    canReEdit(m) {
      if (!m || !this.isMine(m) || m.msgStatus !== 2) return false
      const extra = this.parseExtra(m)
      const content = extra.recalledContent
      const type = extra.recalledContentType || 'text'
      if (!content || type !== 'text') return false
      const recalledAt = Number(extra.recalledAt || 0) || (m.gmtModified ? new Date(m.gmtModified).getTime() : 0)
      if (!recalledAt) return true
      // 撤回后 2 分钟内可重新编辑
      return Date.now() - recalledAt <= 2 * 60 * 1000
    },
    reEdit(m) {
      const extra = this.parseExtra(m)
      if (!extra.recalledContent) return
      this.draft = extra.recalledContent
      this.$nextTick(() => {
        const input = this.$refs.draftInput
        if (input && input.focus) input.focus()
        else if (input && input.$refs && input.$refs.textarea) input.$refs.textarea.focus()
      })
    },
    convRemark(item) {
      if (!item) return ''
      return String(item.remark || (item.member && item.member.remark) || '').trim()
    },
    /** 会话原始名称（不含备注） */
    originalTitle(item) {
      if (!item) return ''
      const c = item.conversation
      if (!c) return ''
      if (c.convType === 'group') return c.title || '群聊'
      const peerName = item.peerNickName || item.peerUserName
      if (peerName) return peerName
      if (item.peerUserId) return '用户' + item.peerUserId
      if (c.convType === 'cs') return c.title || '客服'
      if (c.title && c.title !== '私聊') return c.title
      return '私聊'
    },
    /** 群聊名称后追加 (人数) */
    withMemberCount(item, name) {
      if (!item || !item.conversation || item.conversation.convType !== 'group') return name || ''
      if (item.memberCount == null || item.memberCount === '') return name || ''
      return (name || '群聊') + '(' + Number(item.memberCount) + ')'
    },
    displayTitle(item) {
      if (!item) return ''
      const remark = this.convRemark(item)
      const main = remark || this.originalTitle(item)
      return this.withMemberCount(item, main)
    },
    senderLabel(m) {
      if (this.isMine(m)) return '我'
      if (this.current && this.current.conversation && this.current.conversation.convType !== 'group') {
        return this.current.peerNickName || this.current.peerUserName || (m && m.senderNickName) || (m && m.senderId)
      }
      // 群聊：开启「显示群成员昵称」时优先群昵称，否则用户昵称
      if (this.showMemberNickname) {
        const gn = m && m.senderGroupNickname
        if (gn && String(gn).trim()) return String(gn).trim()
      }
      return (m && (m.senderNickName || m.senderUserName)) || (m && m.senderId) || ''
    },
    isMine(m) {
      return String(m.senderId) === String(this.id)
    },
    // 微信风格相对时间
    formatConvTime(val) {
      if (!val) return ''
      const d = new Date(val)
      if (isNaN(d.getTime())) return ''
      const now = new Date()
      const pad = n => (n < 10 ? '0' + n : '' + n)
      const hm = pad(d.getHours()) + ':' + pad(d.getMinutes())
      const startToday = new Date(now.getFullYear(), now.getMonth(), now.getDate())
      const startThat = new Date(d.getFullYear(), d.getMonth(), d.getDate())
      const dayDiff = Math.round((startToday - startThat) / 86400000)
      if (dayDiff === 0) return hm
      if (dayDiff === 1) return '昨天'
      if (dayDiff < 7) {
        return ['日', '一', '二', '三', '四', '五', '六'][d.getDay()]
      }
      return (d.getMonth() + 1) + '/' + d.getDate()
    },
    formatMsgTime(val) {
      if (!val) return ''
      const d = new Date(val)
      if (isNaN(d.getTime())) return this.parseTime(val)
      const now = new Date()
      const pad = n => (n < 10 ? '0' + n : '' + n)
      const hm = pad(d.getHours()) + ':' + pad(d.getMinutes())
      const startToday = new Date(now.getFullYear(), now.getMonth(), now.getDate())
      const startThat = new Date(d.getFullYear(), d.getMonth(), d.getDate())
      const dayDiff = Math.round((startToday - startThat) / 86400000)
      if (dayDiff === 0) return hm
      if (dayDiff === 1) return '昨天 ' + hm
      if (d.getFullYear() === now.getFullYear()) {
        return (d.getMonth() + 1) + '月' + d.getDate() + '日 ' + hm
      }
      return d.getFullYear() + '年' + (d.getMonth() + 1) + '月' + d.getDate() + '日 ' + hm
    },
    // 超过 5 分钟才再显示时间条
    shouldShowTime(m, idx) {
      if (!m || !m.gmtCreate) return false
      if (idx === 0) return true
      const prev = this.messages[idx - 1]
      if (!prev || !prev.gmtCreate) return true
      return Math.abs(new Date(m.gmtCreate) - new Date(prev.gmtCreate)) > 5 * 60 * 1000
    },
    idLe(a, b) {
      if (a == null || b == null || b === '') return false
      try {
        return BigInt(a) <= BigInt(b)
      } catch (e) {
        return false
      }
    },
    readLabel(m) {
      const peerCount = Number(m.peerCount || 0)
      const readCount = Number(m.readCount || 0)
      if (peerCount > 1) {
        return readCount + '/' + peerCount + '已读'
      }
      return m.peerRead ? '已读' : '未读'
    },
    applyReadState() {
      const cursors = Object.keys(this.readCursors).map(k => this.readCursors[k])
      const peerCount = cursors.length
      this.messages.forEach(m => {
        if (!this.isMine(m) || m.contentType === 'system' || m.msgStatus === 2) return
        let read = 0
        cursors.forEach(c => {
          if (this.idLe(m.id, c)) read++
        })
        this.$set(m, 'readCount', read)
        this.$set(m, 'peerCount', peerCount)
        this.$set(m, 'peerRead', peerCount > 0 && read === peerCount)
      })
    },
    refreshConversations() {
      // 刷新列表时保留本地强提醒标记，避免推送后立刻被冲掉
      const followMap = {}
      const atMeMap = {}
      ;(this.conversations || []).forEach(item => {
        if (!item || !item.conversation) return
        const id = String(item.conversation.id)
        if (item.followNotify) followMap[id] = true
        if (this.isAtMe(item)) {
          atMeMap[id] = { atMe: true, atMeMsgId: item.atMeMsgId || null }
        }
      })
      return listConversations().then(res => {
        const list = res.data || []
        list.forEach(item => {
          const id = String(item.conversation.id)
          if (followMap[id] && Number(item.unread) > 0) this.$set(item, 'followNotify', true)
          if (atMeMap[id] && !this.isAtMe(item)) {
            this.$set(item, 'atMe', true)
            if (atMeMap[id].atMeMsgId) this.$set(item, 'atMeMsgId', atMeMap[id].atMeMsgId)
          }
        })
        this.conversations = list
        if (this.currentId) {
          const found = this.conversations.find(x => String(x.conversation.id) === String(this.currentId))
          if (found) this.current = found
        }
      })
    },
    selectConv(item) {
      this.current = item
      this.currentId = item.conversation.id
      this.messages = []
      this.readCursors = {}
      this.hasMore = true
      this.openingConv = true
      this.msgReady = false
      this.pinToBottom = true
      this.exitMultiSelect()
      this.showMemberNickname = !!(item && (item.showMemberNickname === 1
        || (item.member && item.member.showMemberNickname === 1)))
      // 微信：进入会话不自动跳转，仅展示可点击的「有人@我」
      this.pendingAtMeMsgId = this.isAtMe(item) ? (item.atMeMsgId || null) : null
      if (item) this.$set(item, 'followNotify', false)
      this.resetMentionState()
      this.closeMsgMenu()
      if (item.conversation && item.conversation.convType === 'group') {
        this.loadGroupMembers(item.conversation.id)
      } else {
        this.groupMembers = []
        this.groupMyRole = ''
      }
      return this.loadHistory().then(() => {
        const last = this.messages[this.messages.length - 1]
        markRead(this.currentId, last ? last.id : null)
        item.unread = 0
        this.$set(item, 'atMe', false)
        this.$set(item, 'atMeMsgId', null)
        return this.revealAtBottom()
      }).catch(() => {
        this.msgReady = true
        this.openingConv = false
      })
    },
    isAtMe(item) {
      if (!item) return false
      return item.atMe === true || item.atMe === 1 || item.atMe === '1' || item.atMe === 'true'
    },
    jumpToPendingAtMe() {
      const msgId = this.pendingAtMeMsgId
      if (msgId == null) return
      this.pendingAtMeMsgId = null
      this.pinToBottom = false
      this.focusMessage(msgId)
    },
    loadGroupMembers(conversationId) {
      if (!conversationId) return
      getGroupDetail(conversationId).then(res => {
        const data = res.data || {}
        this.groupMembers = data.members || []
        this.groupMyRole = data.myRole || ''
      }).catch(() => {
        listMembers(conversationId).then(res => {
          this.groupMembers = res.data || []
        }).catch(() => { this.groupMembers = [] })
      })
    },
    resetMentionState() {
      this.mention = { visible: false, keyword: '', atStart: -1 }
      this.draftMentions = []
      this.mentionAllPending = false
      this.draft = ''
    },
    /** 不可见状态下贴到底部，再淡入，避免切换时视觉跳动 */
    revealAtBottom() {
      return new Promise(resolve => {
        this.$nextTick(() => {
          this.applyScrollBottom()
          requestAnimationFrame(() => {
            this.applyScrollBottom()
            this.bindMsgMediaScroll()
            requestAnimationFrame(() => {
              this.applyScrollBottom()
              this.msgReady = true
              // 淡入后再放开顶部加载
              setTimeout(() => { this.openingConv = false }, 180)
              resolve()
            })
          })
        })
      })
    },
    applyScrollBottom() {
      const el = this.$refs.msgPanel
      if (el) el.scrollTop = el.scrollHeight
    },
    /** 退出当前会话，回到会话列表（不卡在聊天内） */
    leaveChat() {
      this.groupPanelVisible = false
      this.chatInfoVisible = false
      this.emojiVisible = false
      this.openingConv = false
      this.msgReady = true
      this.pinToBottom = true
      this.exitMultiSelect()
      this.closeMsgMenu()
      this.closeMsgSearch(false)
      this.typingText = ''
      this.current = null
      this.currentId = null
      this.messages = []
      this.readCursors = {}
      this.hasMore = true
      this.groupMembers = []
      this.groupMyRole = ''
      this.pendingAtMeMsgId = null
      this.resetMentionState()
      this.quote = null
      this.forwardVisible = false
      this.highlightMsgId = null
    },
    toggleEmojiPanel() {
      this.emojiVisible = !this.emojiVisible
    },
    // 微信表情：插入 [微笑] 到输入框
    onEmojiPick(em) {
      if (!em || !em.code) return
      this.insertEmoji(em.code)
    },
    insertEmoji(em) {
      const input = this.$refs.draftInput
      const ta = input && input.$refs && input.$refs.textarea
      if (ta && typeof ta.selectionStart === 'number') {
        const start = ta.selectionStart
        const end = ta.selectionEnd
        const val = this.draft || ''
        this.draft = val.slice(0, start) + em + val.slice(end)
        this.$nextTick(() => {
          ta.focus()
          const pos = start + em.length
          ta.setSelectionRange(pos, pos)
        })
      } else {
        this.draft = (this.draft || '') + em
      }
    },
    isEmojiOnly(text) {
      return isEmojiOnly(text)
    },
    pickImage() {
      if (this.uploading || !this.current) return
      this.$refs.imageInput && this.$refs.imageInput.click()
    },
    pickFile() {
      if (this.uploading || !this.current) return
      this.$refs.fileInput && this.$refs.fileInput.click()
    },
    onPickImage(e) {
      const file = e.target.files && e.target.files[0]
      e.target.value = ''
      if (!file) return
      if (!/^image\//.test(file.type || '')) {
        this.$message.warning('请选择图片')
        return
      }
      if (file.size > 10 * 1024 * 1024) {
        this.$message.warning('图片不能超过 10MB')
        return
      }
      this.uploadAndSend(file, 'image')
    },
    onPickFile(e) {
      const file = e.target.files && e.target.files[0]
      e.target.value = ''
      if (!file) return
      if (file.size > 50 * 1024 * 1024) {
        this.$message.warning('文件不能超过 50MB')
        return
      }
      this.uploadAndSend(file, 'file')
    },
    // 聊天附件走统一上传，module 固定为 chat；普通文件不走解密、图片不加水印
    uploadAndSend(file, contentType) {
      if (!this.current || this.uploading) return
      const fd = new FormData()
      fd.append('file', file)
      fd.append('module', 'chat')
      fd.append('encrypt', 'false')
      fd.append('watermark', 'false')
      this.uploading = true
      this.emojiVisible = false
      uploadFile(fd).then(res => {
        const info = (res && res.data) || {}
        if (!info.url) {
          this.$message.error('上传失败')
          return
        }
        this.sendMedia(contentType, info.url, {
          fileName: file.name,
          size: file.size
        })
      }).catch(() => {
        this.$message.error('上传失败')
      }).finally(() => {
        this.uploading = false
      })
    },
    mediaUrl(url) {
      return this.resolveAvatar(url)
    },
    fileLabel(m) {
      const extra = this.parseExtra(m)
      return extra.fileName || '文件'
    },
    quoteOf(m) {
      const extra = this.parseExtra(m)
      return extra && extra.quote ? extra.quote : null
    },
    quotePreview(q) {
      if (!q) return ''
      if (q.contentType === 'image') return '[图片]'
      if (q.contentType === 'file') return '[文件] ' + (q.fileName && q.fileName !== '文件' ? q.fileName : '')
      if (q.contentType === 'card') return '[个人名片] ' + (q.content || '')
      if (q.contentType === 'merge') return '[聊天记录] ' + (q.content || '')
      const t = String(q.content || '')
      return t.length > 48 ? t.slice(0, 48) + '…' : t
    },
    quoteMsg(m) {
      if (!m) return
      this.quote = {
        msgId: m.id,
        senderName: this.isMine(m) ? (this.nickName || '我') : this.senderLabel(m),
        contentType: m.contentType || 'text',
        content: (m.contentType === 'text' || m.contentType === 'card') ? (m.content || '') : '',
        fileName: m.contentType === 'file' ? this.fileLabel(m) : ''
      }
      this.$nextTick(() => {
        const input = this.$refs.draftInput
        if (input && input.focus) input.focus()
      })
    },
    takeQuoteExtra() {
      if (!this.quote) return null
      const q = this.quote
      this.quote = null
      return {
        quote: {
          msgId: q.msgId,
          senderName: q.senderName,
          contentType: q.contentType,
          content: q.content,
          fileName: q.fileName
        }
      }
    },
    openForward(m) {
      if (!m || !this.canSelectMsg(m)) return
      this.forwardMode = 'single'
      this.forwardMsg = m
      this.forwardMsgs = [m]
      this.forwardVisible = true
    },
    enterMultiSelect(m) {
      const ids = {}
      if (m && this.canSelectMsg(m)) ids[String(m.id)] = true
      this.multiSelect = { active: true, ids }
      this.emojiVisible = false
      this.quote = null
    },
    exitMultiSelect() {
      this.multiSelect = { active: false, ids: {} }
    },
    canSelectMsg(m) {
      return !!(m && m.id != null && m.contentType !== 'system' && m.msgStatus !== 2)
    },
    isMsgSelected(m) {
      return !!(m && this.multiSelect.ids && this.multiSelect.ids[String(m.id)])
    },
    toggleMsgSelect(m) {
      if (!this.canSelectMsg(m)) return
      const key = String(m.id)
      const next = !this.multiSelect.ids[key]
      this.$set(this.multiSelect.ids, key, next)
    },
    onMsgRowClick(m, e) {
      if (!this.multiSelect.active) return
      // 避免点链接/图片预览时误选，仅空白与气泡区域切换
      if (e && e.target && (e.target.closest && (e.target.closest('a') || e.target.closest('.el-image')))) return
      this.toggleMsgSelect(m)
    },
    selectedMessagesSorted() {
      const ids = this.multiSelect.ids || {}
      return (this.messages || [])
        .filter(m => m && ids[String(m.id)])
        .slice()
        .sort((a, b) => {
          try {
            const d = BigInt(a.id) - BigInt(b.id)
            return d < BigInt(0) ? -1 : (d > BigInt(0) ? 1 : 0)
          } catch (e) {
            return String(a.id).localeCompare(String(b.id))
          }
        })
    },
    openMultiForward(mode) {
      const list = this.selectedMessagesSorted()
      if (!list.length) {
        this.$message.warning('请先选择消息')
        return
      }
      if (list.length > 50) {
        this.$message.warning('最多选择 50 条')
        return
      }
      this.forwardMode = mode
      this.forwardMsgs = list
      this.forwardMsg = list[0]
      this.forwardVisible = true
    },
    buildForwardExtra(m) {
      const extra = {}
      const parsed = this.parseExtra(m)
      if (m.contentType === 'file' || m.contentType === 'image') {
        if (parsed.fileName) extra.fileName = parsed.fileName
        if (parsed.size) extra.size = parsed.size
      }
      if (m.contentType === 'card') {
        if (parsed.cardUserId != null) extra.cardUserId = String(parsed.cardUserId)
        else if (parsed.userId != null) extra.cardUserId = String(parsed.userId)
      }
      if (m.contentType === 'merge') {
        if (parsed.mergeTitle) extra.mergeTitle = parsed.mergeTitle
        if (Array.isArray(parsed.items)) extra.items = parsed.items
      }
      return extra
    },
    buildMergeForwardPayload(list) {
      const items = (list || []).map(m => {
        const parsed = this.parseExtra(m)
        const row = {
          msgId: m.id != null ? String(m.id) : undefined,
          senderId: m.senderId != null ? String(m.senderId) : undefined,
          senderName: this.isMine(m) ? (this.nickName || this.name || '我') : this.senderLabel(m),
          contentType: m.contentType || 'text',
          content: m.content || '',
          time: m.gmtCreate || ''
        }
        if (m.contentType === 'file' && parsed.fileName) row.fileName = parsed.fileName
        if (m.contentType === 'card') {
          row.cardUserId = parsed.cardUserId != null ? String(parsed.cardUserId) : (parsed.userId != null ? String(parsed.userId) : undefined)
          row.nickName = parsed.nickName || ''
          row.userName = parsed.userName || ''
          row.avatar = parsed.avatar || ''
        }
        if (m.contentType === 'merge') {
          row.content = this.mergeTitleOf(m)
        }
        return row
      })
      let mergeTitle = '群聊的聊天记录'
      if (this.isGroupChat) {
        const name = (this.current && this.current.conversation && this.current.conversation.title) || '群聊'
        mergeTitle = name + '的聊天记录'
      } else {
        const peer = (this.current && (this.current.peerNickName || this.current.peerUserName)) || '对方'
        const me = this.nickName || this.name || '我'
        mergeTitle = me + '和' + peer + '的聊天记录'
      }
      return { mergeTitle, items, itemCount: items.length }
    },
    confirmForward(item) {
      if (!item || !item.conversation) return
      const targetId = item.conversation.id
      const mode = this.forwardMode || 'single'
      this.forwardVisible = false
      if (mode === 'onebyone') {
        const list = this.forwardMsgs || []
        if (!list.length) return
        this.sending = true
        let chain = Promise.resolve()
        list.forEach(m => {
          chain = chain.then(() => this.sendTo(
            targetId,
            m.contentType || 'text',
            m.content || (m.contentType === 'card' ? '名片' : ''),
            this.buildForwardExtra(m)
          ))
        })
        chain.then(() => {
          this.$message.success('已逐条转发 ' + list.length + ' 条')
          this.exitMultiSelect()
          this.refreshConversations()
        }).catch(() => {
          this.$message.error('转发失败')
        }).finally(() => { this.sending = false })
        return
      }
      if (mode === 'merge') {
        const list = this.forwardMsgs || []
        if (!list.length) return
        const payload = this.buildMergeForwardPayload(list)
        this.sending = true
        this.sendTo(targetId, 'merge', payload.mergeTitle, payload).then(() => {
          this.$message.success('已合并转发')
          this.exitMultiSelect()
          this.refreshConversations()
        }).catch(() => {
          this.$message.error('转发失败')
        }).finally(() => { this.sending = false })
        return
      }
      const m = this.forwardMsg
      if (!m) return
      this.sendTo(targetId, m.contentType || 'text', m.content || '名片', this.buildForwardExtra(m)).then(() => {
        this.$message.success('已转发')
        this.refreshConversations()
      })
    },
    mergeTitleOf(m) {
      const extra = this.parseExtra(m)
      return extra.mergeTitle || m.content || '聊天记录'
    },
    mergeItemsOf(m) {
      const extra = this.parseExtra(m)
      return Array.isArray(extra.items) ? extra.items : []
    },
    mergePreviewItems(m) {
      return this.mergeItemsOf(m).slice(0, 3)
    },
    mergeItemPreview(it) {
      if (!it) return ''
      if (it.contentType === 'image') return '[图片]'
      if (it.contentType === 'file') return '[文件]' + (it.fileName ? ' ' + it.fileName : '')
      if (it.contentType === 'card') return '[个人名片] ' + (it.nickName || it.userName || it.content || '')
      if (it.contentType === 'merge') return '[聊天记录]'
      const t = String(it.content || '')
      return t.length > 36 ? t.slice(0, 36) + '…' : t
    },
    openMergeDetail(m) {
      if (this.multiSelect.active) return
      this.mergeView = {
        visible: true,
        title: this.mergeTitleOf(m),
        items: this.mergeItemsOf(m)
      }
    },
    copyTextOf(m) {
      if (!m) return ''
      if (m.contentType === 'image') return this.mediaUrl(m.content)
      if (m.contentType === 'file') return this.fileLabel(m) + ' ' + this.mediaUrl(m.content)
      if (m.contentType === 'card') return '[个人名片] ' + this.cardDisplayName(m)
      if (m.contentType === 'merge') return '[聊天记录] ' + this.mergeTitleOf(m)
      return m.content || ''
    },
    openCardPicker() {
      if (!this.currentId) return
      this.emojiVisible = false
      this.cardPicker = { visible: true, keyword: '', users: [], searched: false }
    },
    searchCardUsers() {
      const kw = (this.cardPicker.keyword || '').trim()
      if (!kw) {
        this.cardPicker.users = []
        this.cardPicker.searched = false
        return
      }
      searchChatUsers(kw).then(res => {
        this.cardPicker.users = res.data || []
        this.cardPicker.searched = true
      })
    },
    memberPickName(m) {
      if (!m) return ''
      return m.nickname || m.nickName || m.userName || ('用户' + m.userId)
    },
    sendPickedCard(u) {
      if (!u || u.userId == null) return
      this.sendCardMessage(u).then(() => {
        this.cardPicker.visible = false
      })
    },
    sendCardFromUserCard() {
      const u = this.userCard.data
      if (!u || !u.userId) return
      if (!this.currentId) {
        this.$message.warning('请先打开一个会话')
        return
      }
      this.sendCardMessage(u).then(() => {
        this.userCard.visible = false
        this.$message.success('名片已发送')
      })
    },
    sendCardMessage(u) {
      if (!this.currentId || !u || u.userId == null) return Promise.resolve()
      const name = u.nickName || u.nickname || u.userName || ('用户' + u.userId)
      const extra = {
        cardUserId: String(u.userId),
        userName: u.userName || '',
        nickName: u.nickName || u.nickname || '',
        avatar: u.avatar || ''
      }
      this.sending = true
      return this.sendTo(this.currentId, 'card', name, extra).finally(() => {
        this.sending = false
        this.refreshConversations()
      })
    },
    cardOf(m) {
      return this.parseExtra(m) || {}
    },
    cardDisplayName(m) {
      const c = this.cardOf(m)
      return c.nickName || c.userName || m.content || '个人名片'
    },
    cardSubText(m) {
      const c = this.cardOf(m)
      if (c.userName) return '账号 ' + c.userName
      if (c.cardUserId || c.userId) return 'ID ' + (c.cardUserId || c.userId)
      return '个人名片'
    },
    cardAvatar(m) {
      return this.resolveAvatar(this.cardOf(m).avatar)
    },
    openCardFromMsg(m) {
      const c = this.cardOf(m)
      const uid = c.cardUserId != null ? c.cardUserId : c.userId
      if (uid == null) return
      this.openUserCard(uid)
    },
    copyMsg(m) {
      const text = this.copyTextOf(m)
      if (!text) {
        this.$message.warning('没有可复制的内容')
        return
      }
      const done = () => this.$message.success('已复制')
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(text).then(done).catch(() => this.copyByTextarea(text, done))
        return
      }
      this.copyByTextarea(text, done)
    },
    copyByTextarea(text, done) {
      const ta = document.createElement('textarea')
      ta.value = text
      ta.style.position = 'fixed'
      ta.style.left = '-9999px'
      document.body.appendChild(ta)
      ta.select()
      try {
        document.execCommand('copy')
        if (done) done()
      } catch (e) {
        this.$message.error('复制失败')
      }
      document.body.removeChild(ta)
    },
    sendTo(conversationId, contentType, content, extra, mentionOpt) {
      if (!conversationId || content == null || content === '') return Promise.resolve()
      const clientMsgId = 'c-' + Date.now() + '-' + Math.random().toString(16).slice(2)
      const mentionAll = !!(mentionOpt && mentionOpt.mentionAll)
      const mentionUserIds = (mentionOpt && mentionOpt.mentionUserIds) || []
      const mergedExtra = Object.assign({}, extra || {})
      if (mentionAll) mergedExtra.mentionAll = true
      if (mentionUserIds.length) mergedExtra.mentionUserIds = mentionUserIds
      if (mentionOpt && mentionOpt.mentions && mentionOpt.mentions.length) {
        mergedExtra.mentions = mentionOpt.mentions
      }
      const extraJson = Object.keys(mergedExtra).length ? JSON.stringify(mergedExtra) : ''
      const payload = {
        type: 'CHAT',
        conversationId: conversationId,
        contentType: contentType || 'text',
        content: content,
        clientMsgId: clientMsgId,
        extraJson: extraJson
      }
      if (contentType === 'text') {
        payload.mentionUserIds = mentionUserIds
        payload.mentionAll = mentionAll
      }
      const ok = chatWs.send(payload)
      if (ok) return Promise.resolve()
      return sendMessage({
        conversationId: conversationId,
        contentType: payload.contentType,
        content: content,
        clientMsgId: clientMsgId,
        mentionUserIds: payload.mentionUserIds,
        mentionAll: payload.mentionAll,
        extraJson: extraJson
      }).then(res => {
        if (String(conversationId) === String(this.currentId)) this.appendMsg(res.data)
      })
    },
    sendMedia(contentType, url, extra) {
      if (!this.current || !url || this.sending) return
      const merged = Object.assign({}, extra || {}, this.takeQuoteExtra() || {})
      this.pinToBottom = true
      this.sending = true
      this.sendTo(this.currentId, contentType, url, merged).finally(() => { this.sending = false })
    },
    sendText(content, mentionOpt) {
      const text = (content || '').trim()
      if (!this.current || !text || this.sending) return
      const extra = this.takeQuoteExtra()
      this.sending = true
      this.sendTo(this.currentId, 'text', text, extra || {}, mentionOpt).finally(() => { this.sending = false })
    },
    loadHistory(beforeMsgId) {
      return historyMessages({
        conversationId: this.currentId,
        beforeMsgId: beforeMsgId,
        limit: 30
      }).then(res => {
        const body = res.data || {}
        const list = Array.isArray(body) ? body : (body.messages || [])
        const reads = Array.isArray(body) ? [] : (body.reads || [])
        if (!beforeMsgId) this.readCursors = {}
        if (!Array.isArray(body) && body.showMemberNickname != null) {
          this.showMemberNickname = Number(body.showMemberNickname) === 1
          if (this.current) {
            this.$set(this.current, 'showMemberNickname', Number(body.showMemberNickname) === 1 ? 1 : 0)
          }
        }
        reads.forEach(r => {
          this.$set(this.readCursors, String(r.userId), r.lastReadMsgId || '0')
        })
        if (list.length < 30) this.hasMore = false
        if (beforeMsgId) {
          this.messages = list.concat(this.messages)
        } else {
          this.messages = list
        }
        this.applyReadState()
      })
    },
    loadMore() {
      if (this.openingConv || !this.messages.length || this.loadingOlder) return
      this.loadingOlder = true
      this.pinToBottom = false
      const firstId = this.messages[0].id
      const el = this.$refs.msgPanel
      const oldHeight = el ? el.scrollHeight : 0
      this.loadHistory(firstId).then(() => {
        this.$nextTick(() => {
          if (el) el.scrollTop = el.scrollHeight - oldHeight
        })
      }).finally(() => { this.loadingOlder = false })
    },
    onScroll(e) {
      const el = e && e.target
      if (!el) return
      // 距底部超过阈值视为用户上翻，取消贴底
      const dist = el.scrollHeight - el.scrollTop - el.clientHeight
      if (!this.openingConv) this.pinToBottom = dist < 80
      if (this.openingConv || !this.hasMore || this.loadingOlder) return
      // 滚到顶部附近自动加载更早消息（进入会话瞬间 scrollTop=0 必须跳过）
      if (el.scrollTop < 40) this.loadMore()
    },
    /** 滚到最新消息；图片加载用静默贴底，避免多次可见跳动 */
    scrollBottom(force) {
      if (force) this.pinToBottom = true
      if (!this.pinToBottom && !force) return
      this.$nextTick(() => {
        this.applyScrollBottom()
        requestAnimationFrame(() => {
          this.applyScrollBottom()
          this.bindMsgMediaScroll()
        })
      })
    },
    /** 会话内未加载完的图片完成后，若仍贴底则静默补滚 */
    bindMsgMediaScroll() {
      const el = this.$refs.msgPanel
      if (!el) return
      const imgs = el.querySelectorAll('img')
      imgs.forEach(img => {
        if (img.complete || img.dataset.scrollBound === '1') return
        img.dataset.scrollBound = '1'
        const onDone = () => {
          img.removeEventListener('load', onDone)
          img.removeEventListener('error', onDone)
          if (this.pinToBottom) this.applyScrollBottom()
        }
        img.addEventListener('load', onDone)
        img.addEventListener('error', onDone)
      })
    },
    atNamesOf(m) {
      const extra = this.parseExtra(m)
      const names = []
      if (extra.mentionAll) names.push('所有人')
      const list = extra.mentions || []
      list.forEach(row => {
        const n = row && (row.name || row.nickName)
        if (n && names.indexOf(n) < 0) names.push(String(n))
      })
      return names
    },
    mentionDisplayName(m) {
      if (!m) return ''
      const gn = m.nickname && String(m.nickname).trim()
      if (gn) return gn
      return m.nickName || m.userName || ('用户' + m.userId)
    },
    openMentionByButton() {
      if (!this.isGroupChat) return
      this.emojiVisible = false
      // 在光标处插入 @ 再打开面板
      this.insertAtToken()
      this.$nextTick(() => this.detectMentionTrigger())
    },
    insertAtToken() {
      const input = this.$refs.draftInput
      const ta = input && input.$refs && input.$refs.textarea
      const val = this.draft || ''
      if (ta && typeof ta.selectionStart === 'number') {
        const start = ta.selectionStart
        const end = ta.selectionEnd
        this.draft = val.slice(0, start) + '@' + val.slice(end)
        this.$nextTick(() => {
          ta.focus()
          const pos = start + 1
          ta.setSelectionRange(pos, pos)
        })
      } else {
        this.draft = val + '@'
      }
    },
    onDraftKeydown(e) {
      if (this.mention.visible) {
        if (e.key === 'ArrowDown') {
          e.preventDefault()
          this.$refs.mentionPicker && this.$refs.mentionPicker.move(1)
          return
        }
        if (e.key === 'ArrowUp') {
          e.preventDefault()
          this.$refs.mentionPicker && this.$refs.mentionPicker.move(-1)
          return
        }
        if (e.key === 'Enter' && !e.shiftKey) {
          e.preventDefault()
          if (this.$refs.mentionPicker && this.$refs.mentionPicker.confirmActive()) return
        }
        if (e.key === 'Escape') {
          e.preventDefault()
          this.closeMentionPicker()
          return
        }
      }
      if (e.key === 'Enter' && !e.shiftKey) {
        e.preventDefault()
        this.doSend()
      }
    },
    onDraftInput() {
      this.onTyping()
      this.detectMentionTrigger()
      this.pruneDraftMentions()
    },
    detectMentionTrigger() {
      if (!this.isGroupChat) {
        this.closeMentionPicker()
        return
      }
      const ta = this.$refs.draftInput && this.$refs.draftInput.$refs && this.$refs.draftInput.$refs.textarea
      const val = this.draft || ''
      const caret = ta && typeof ta.selectionStart === 'number' ? ta.selectionStart : val.length
      const left = val.slice(0, caret)
      // 最近一个未完成的 @关键字（不含空白）
      const m = left.match(/@([^\s@]*)$/)
      if (!m) {
        this.closeMentionPicker()
        return
      }
      this.mention = {
        visible: true,
        keyword: m[1] || '',
        atStart: caret - m[0].length
      }
    },
    closeMentionPicker() {
      if (!this.mention.visible && this.mention.atStart < 0) return
      this.mention = { visible: false, keyword: '', atStart: -1 }
    },
    onMentionPick(member) {
      if (!member) return
      const name = this.mentionDisplayName(member)
      this.replaceMentionToken('@' + name + '\u2005', {
        userId: member.userId,
        name: name
      })
    },
    onMentionPickAll() {
      this.mentionAllPending = true
      this.replaceMentionToken('@所有人\u2005', { userId: null, name: '所有人', all: true })
    },
    replaceMentionToken(token, meta) {
      const val = this.draft || ''
      const start = this.mention.atStart >= 0 ? this.mention.atStart : val.length
      const ta = this.$refs.draftInput && this.$refs.draftInput.$refs && this.$refs.draftInput.$refs.textarea
      const caret = ta && typeof ta.selectionStart === 'number' ? ta.selectionStart : val.length
      this.draft = val.slice(0, start) + token + val.slice(caret)
      if (meta && !meta.all) {
        const exists = this.draftMentions.some(x => String(x.userId) === String(meta.userId))
        if (!exists) this.draftMentions.push({ userId: meta.userId, name: meta.name })
      }
      this.closeMentionPicker()
      this.$nextTick(() => {
        if (!ta) return
        ta.focus()
        const pos = start + token.length
        ta.setSelectionRange(pos, pos)
      })
    },
    pruneDraftMentions() {
      const text = this.draft || ''
      this.draftMentions = (this.draftMentions || []).filter(x => text.indexOf('@' + x.name) >= 0)
      if (this.mentionAllPending && text.indexOf('@所有人') < 0) this.mentionAllPending = false
    },
    buildMentionPayload(content) {
      const text = content || ''
      const mentions = (this.draftMentions || []).filter(x => text.indexOf('@' + x.name) >= 0)
      const mentionAll = this.mentionAllPending && text.indexOf('@所有人') >= 0
      return {
        mentionAll: mentionAll,
        mentionUserIds: mentions.map(x => x.userId).filter(id => id != null),
        mentions: mentions.map(x => ({ userId: x.userId, name: x.name })).concat(
          mentionAll ? [{ userId: null, name: '所有人' }] : []
        )
      }
    },
    doSend() {
      if (!this.current || !this.draft.trim() || this.sending) return
      if (this.mention.visible) this.closeMentionPicker()
      const content = this.draft.trim()
      const mentionOpt = this.buildMentionPayload(content)
      this.emojiVisible = false
      this.draft = ''
      this.draftMentions = []
      this.mentionAllPending = false
      this.pinToBottom = true
      this.sendText(content, mentionOpt)
    },
    appendMsg(m) {
      if (!m || !m.id) return
      if (this.messages.some(x => String(x.id) === String(m.id))) return
      if (String(m.conversationId) !== String(this.currentId)) return
      this.messages.push(m)
      if (this.isMine(m)) this.applyReadState()
      // 自己发的消息强制贴底；对方消息仅在已贴底时跟随
      this.scrollBottom(this.isMine(m))
    },
    onWs(data) {
      if (!data || !data.type) return
      const type = data.type.toUpperCase()
      if (type === 'PUSH' || type === 'ACK') {
        const msg = data.message
        if (msg) {
          if (type === 'PUSH') {
            this.applyAtMeFromMsg(msg)
            this.applyFollowNotifyFromMsg(msg)
          }
          if (String(msg.conversationId) === String(this.currentId)) {
            this.appendMsg(msg)
            markRead(this.currentId, msg.id)
            const cur = this.conversations.find(x => String(x.conversation.id) === String(this.currentId))
            if (cur) {
              this.$set(cur, 'atMe', false)
              this.$set(cur, 'followNotify', false)
            }
          } else {
            this.refreshConversations()
          }
        }
        this.refreshConversations()
      } else if (type === 'RECALL' && data.message) {
        const idx = this.messages.findIndex(x => String(x.id) === String(data.msgId || data.message.id))
        if (idx >= 0) this.$set(this.messages, idx, data.message)
      } else if (type === 'INVITE_REVOKE' && data.message) {
        const cid = String(data.conversationId || data.message.conversationId)
        if (cid === String(this.currentId)) {
          const idx = this.messages.findIndex(x => String(x.id) === String(data.msgId || data.message.id))
          if (idx >= 0) this.$set(this.messages, idx, data.message)
        }
        // 自己被移出当前群时退回列表
        const extra = this.parseExtra(data.message)
        const revokedIds = extra.revokedUserIds || []
        if (revokedIds.some(id => String(id) === String(this.id))) {
          if (cid === String(this.currentId)) this.leaveChat()
        }
        this.refreshConversations()
      } else if (type === 'READ' && String(data.conversationId) === String(this.currentId)) {
        const reader = data.data && data.data.userId
        const cursor = (data.data && data.data.lastReadMsgId) || data.lastReadMsgId
        if (reader != null && String(reader) !== String(this.id)) {
          const prev = this.readCursors[String(reader)]
          if (prev == null || this.idLe(prev, cursor)) {
            this.$set(this.readCursors, String(reader), cursor)
            this.applyReadState()
          }
        }
      } else if (type === 'TYPING' && String(data.conversationId) === String(this.currentId)) {
        const name = (this.current && (this.current.peerNickName || this.current.peerUserName)) || '对方'
        this.typingText = name + '正在输入…'
        if (this.typingTimer) clearTimeout(this.typingTimer)
        this.typingTimer = setTimeout(() => { this.typingText = '' }, 2000)
      } else if (type === 'SYSTEM') {
        // @ 提醒跟微信一样：只在会话列表显示「[有人@我]」，不弹窗
        if (data.data && data.data.mention) {
          const mid = (data.data && data.data.msgId) || data.msgId
          this.markConvAtMe(data.conversationId, mid)
          this.refreshConversations()
        } else {
          this.$message.info(data.content || '系统通知')
          this.refreshConversations()
        }
      } else if (type === 'ERROR') {
        this.$message.error(data.error || '聊天错误')
      }
    },
    onTyping() {
      if (!this.currentId) return
      const now = Date.now()
      if (now - this.lastTypingAt < 2000) return
      this.lastTypingAt = now
      chatWs.send({ type: 'TYPING', conversationId: this.currentId })
    },
    /** 会话列表：被 @ 时本地先亮「有人@我」，并记下消息ID便于进入后定位 */
    markConvAtMe(conversationId, msgId) {
      if (conversationId == null) return
      // 正在看这个会话时不提示
      if (String(conversationId) === String(this.currentId)) return
      const found = this.conversations.find(x => String(x.conversation.id) === String(conversationId))
      if (found) {
        this.$set(found, 'atMe', true)
        if (msgId != null) this.$set(found, 'atMeMsgId', msgId)
      }
    },
    /** 推送消息若 @ 了当前用户，也同步列表提示 */
    applyAtMeFromMsg(msg) {
      if (!msg || (msg.senderId != null && String(msg.senderId) === String(this.id))) return
      const extra = this.parseExtra(msg)
      if (extra.mentionAll) {
        this.markConvAtMe(msg.conversationId, msg.id)
        return
      }
      const ids = extra.mentionUserIds || []
      if (ids.some(uid => String(uid) === String(this.id))) {
        this.markConvAtMe(msg.conversationId, msg.id)
      }
    },
    openMsgMenu(e, m) {
      this.closeConvMenu()
      // 多选模式下右键改为勾选/取消
      if (this.multiSelect.active) {
        this.toggleMsgSelect(m)
        return
      }
      this.msgMenu = { visible: true, x: e.clientX, y: e.clientY, msg: m }
    },
    closeMsgMenu() {
      if (this.msgMenu.visible) this.msgMenu.visible = false
    },
    doRecall(m) {
      this.$confirm('撤回该消息？', '提示', { type: 'warning' }).then(() => {
        const ok = chatWs.send({ type: 'RECALL', msgId: m.id, conversationId: this.currentId })
        if (!ok) {
          recallMessage(m.id).then(res => {
            const idx = this.messages.findIndex(x => String(x.id) === String(m.id))
            if (idx >= 0) this.$set(this.messages, idx, res.data)
          })
        }
      }).catch(() => {})
    },
    openPrivateDialog() {
      this.peerKeyword = ''
      this.selectedPeerId = null
      this.searchUsers = []
      this.searched = false
      this.privateVisible = true
    },
    onPeerKeywordInput() {
      // 改关键字后清空已选，避免误用上一次点击结果
      this.selectedPeerId = null
    },
    doSearchUser() {
      const kw = (this.peerKeyword || '').trim()
      if (!kw) {
        this.searchUsers = []
        this.searched = false
        this.selectedPeerId = null
        return
      }
      searchChatUsers(kw).then(res => {
        this.searchUsers = res.data || []
        this.searched = true
        // 唯一命中时自动选中，方便直接发起
        if (this.searchUsers.length === 1) {
          this.selectedPeerId = this.searchUsers[0].userId
        } else {
          this.selectedPeerId = null
        }
      })
    },
    onPickUser(row) {
      if (!row) return
      this.selectedPeerId = row.userId
    },
    confirmPrivate() {
      let peer = ''
      if (this.selectedPeerId != null) {
        peer = String(this.selectedPeerId)
      } else if (this.searchUsers.length === 1) {
        peer = String(this.searchUsers[0].userId)
      } else if (this.searchUsers.length > 1) {
        this.$message.warning('匹配到多人，请从结果中选择一位')
        return
      } else {
        peer = (this.peerKeyword || '').trim()
      }
      if (!peer) return
      openPrivate(peer).then(res => {
        this.privateVisible = false
        this.refreshConversations().then(() => {
          const found = this.conversations.find(x => String(x.conversation.id) === String(res.data.id))
          if (found) this.selectConv(found)
        })
      })
    },
    openGroupDialog() {
      this.groupForm = { groupName: '', announcement: '' }
      this.groupMemberKeyword = ''
      this.groupSearchUsers = []
      this.groupMemberSearched = false
      this.groupSelected = {}
      this.groupVisible = true
    },
    searchGroupMembers() {
      const kw = (this.groupMemberKeyword || '').trim()
      if (!kw) {
        this.groupSearchUsers = []
        this.groupMemberSearched = false
        return
      }
      searchChatUsers(kw).then(res => {
        this.groupSearchUsers = res.data || []
        this.groupMemberSearched = true
      })
    },
    isGroupPicked(u) {
      return !!(u && this.groupSelected[u.userId])
    },
    toggleGroupMember(u) {
      if (!u || u.userId == null) return
      if (this.groupSelected[u.userId]) {
        this.$delete(this.groupSelected, u.userId)
      } else {
        this.$set(this.groupSelected, u.userId, u)
      }
    },
    unpickGroupMember(u) {
      if (!u) return
      this.$delete(this.groupSelected, u.userId)
    },
    confirmGroup() {
      const memberIds = this.groupSelectedList.map(u => u.userId)
      createGroup({
        groupName: this.groupForm.groupName,
        announcement: this.groupForm.announcement,
        memberIds: memberIds
      }).then(res => {
        this.groupVisible = false
        this.refreshConversations().then(() => {
          const found = this.conversations.find(x => String(x.conversation.id) === String(res.data.id))
          if (found) this.selectConv(found)
        })
      })
    },
    onGroupChanged() {
      this.onChatSettingsChanged()
      // 群面板操作（拉人/踢人等）产生的系统消息：WS 偶发延迟时，主动合并最新消息到当前聊天框
      this.syncLatestMessages()
    },
    /** 拉取最近一页消息并按 id 去重追加，用于群操作后补齐系统消息 */
    syncLatestMessages() {
      const cid = this.currentId
      if (!cid) return
      historyMessages({
        conversationId: cid,
        limit: 30
      }).then(res => {
        if (String(this.currentId) !== String(cid)) return
        const body = res.data || {}
        const list = Array.isArray(body) ? body : (body.messages || [])
        let added = 0
        list.forEach(m => {
          const before = this.messages.length
          this.appendMsg(m)
          if (this.messages.length > before) added++
        })
        if (added > 0) this.scrollBottom(true)
      }).catch(() => {})
    },
    onGroupQuit() {
      this.leaveChat()
      this.refreshConversations()
    },
    startCustomer() {
      startCs('default').then(res => {
        this.$message.success('已发起客服咨询')
        this.refreshConversations().then(() => {
          const conv = res.data && res.data.conversation
          if (!conv) return
          const found = this.conversations.find(x => String(x.conversation.id) === String(conv.id))
          if (found) this.selectConv(found)
        })
      })
    }
  }
}
</script>

<style scoped lang="scss">
/* 贴合 Winter 工作区：去掉双边框与微信灰底，改用白底分区 */
.chat-page {
  /* 84=顶栏+页签，20=与页签之间的间距，避免搜索栏贴住 Tab */
  height: calc(100vh - 104px);
  margin: 0 -20px -20px;
  padding: 0;
  background: #fff;
}
.wx-shell {
  height: 100%;
  display: flex;
  border: none;
  background: #fff;
  overflow: hidden;
}

/* ===== 左侧会话 ===== */
.wx-side {
  width: 280px;
  min-width: 240px;
  background: #fff;
  display: flex;
  flex-direction: column;
  border-right: 1px solid #e6ebf5;
}
.wx-side-top {
  display: flex;
  gap: 8px;
  padding: 12px 12px 10px;
  align-items: center;
  background: #fff;
  border-bottom: 1px solid #e6ebf5;
}
.wx-side-top .el-input {
  flex: 1;
}
.wx-side-cancel {
  flex-shrink: 0;
  font-size: 13px;
  color: #1890ff;
  text-decoration: none;
  padding: 0 2px;
}
.wx-side-cancel:hover {
  color: #40a9ff;
}
.wx-side-search,
.wx-conv-list {
  flex: 1;
  overflow: auto;
  background: #fff;
}
.wx-search-sec-hd {
  padding: 8px 12px 4px;
  font-size: 12px;
  color: #909399;
  background: #f5f7fa;
}
.wx-search-sec-hd.drill {
  display: flex;
  align-items: center;
  gap: 10px;
  background: #fff;
  border-bottom: 1px solid #e6ebf5;
  color: #303133;
  font-size: 14px;
  a {
    color: #1890ff;
    text-decoration: none;
    flex-shrink: 0;
  }
}
.wx-search-count {
  margin-top: 2px;
  font-size: 11px;
  color: #1890ff;
}
.wx-search-hit {
  padding: 12px 12px;
  border-bottom: 1px solid #f0f2f5;
  cursor: pointer;
}
.wx-search-hit:hover {
  background: #f5f7fa;
}
.wx-search-hit-line {
  font-size: 13px;
  color: #303133;
  line-height: 1.45;
  word-break: break-all;
  ::v-deep .hit {
    color: #1890ff;
    font-style: normal;
  }
}
.wx-search-hit-meta {
  margin-top: 4px;
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: #909399;
}
.wx-conv-name ::v-deep .hit,
.wx-conv-preview ::v-deep .hit {
  color: #1890ff;
  font-style: normal;
}
.wx-side-empty {
  text-align: center;
  color: #909399;
  padding: 40px 12px;
  font-size: 13px;
}
.wx-conv-item {
  display: flex;
  gap: 10px;
  padding: 12px 12px;
  cursor: pointer;
  border-bottom: 1px solid #f0f2f5;
}
.wx-conv-item:hover {
  background: #f5f7fa;
}
.wx-conv-item.active {
  background: #e8f4ff;
}
.wx-conv-item.top {
  background: #fafafa;
}
.wx-conv-item.top.active {
  background: #e8f4ff;
}
.wx-conv-row.sub {
  margin-top: 1px;
  margin-bottom: 0;
  align-items: center;
  gap: 6px;
}
.wx-mute-ico {
  flex-shrink: 0;
  width: 14px;
  font-size: 14px;
  line-height: 1;
  color: #b2b2b2;
}
.wx-remind-ico {
  margin-right: 2px;
  font-size: 12px;
  color: #fa9d3b;
}
.wx-dot.mute {
  min-width: 8px;
  width: 8px;
  height: 8px;
  padding: 0;
  border-radius: 50%;
  background: #b2b2b2;
  right: -2px;
  top: -2px;
}
.wx-avatar-wrap {
  position: relative;
  width: 42px;
  height: 42px;
  flex-shrink: 0;
}
.wx-avatar {
  width: 42px;
  height: 42px;
  border-radius: 4px;
  background: #ddd;
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  font-weight: 600;
  overflow: hidden;
}
.wx-avatar.sm {
  width: 36px;
  height: 36px;
  font-size: 14px;
}
.wx-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.wx-ava-text {
  font-size: 16px;
  font-weight: 600;
  line-height: 1;
  user-select: none;
}
.wx-avatar.t-group { background: #1890ff; }
.wx-avatar.t-cs { background: #fa9d3b; }
.wx-avatar.t-private { background: #36cfc9; }
.wx-avatar.t-me { background: #1890ff; }
.wx-avatar.t-fold {
  background: #8c8c8c;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 20px;
}
.wx-fold-bucket {
  background: #f7f8fa;
}
.wx-conv-item.folded {
  opacity: 0.92;
  padding-left: 8px;
}
.wx-avatar.clickable {
  cursor: pointer;
}
.wx-avatar.clickable:hover {
  opacity: 0.92;
}
.wx-dot {
  position: absolute;
  top: -6px;
  right: -6px;
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  border-radius: 8px;
  background: #fa5151;
  color: #fff;
  font-size: 10px;
  line-height: 16px;
  text-align: center;
  font-style: normal;
  z-index: 1;
}
.wx-conv-body {
  flex: 1;
  min-width: 0;
}
.wx-conv-row {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 0;
  align-items: center;
}
.wx-conv-name {
  font-size: 14px;
  color: #191919;
  font-weight: 500;
  line-height: 20px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.wx-conv-time {
  font-size: 11px;
  color: #999;
  flex-shrink: 0;
}
.wx-conv-preview {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  font-size: 12px;
  line-height: 18px;
  color: #999;
  overflow: hidden;
  white-space: nowrap;
}
.wx-conv-preview ::v-deep .wx-emo-text {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
/* 微信：会话列表被 @ 提示（摘要前蓝色标签） */
.wx-at-me {
  color: #576b95;
  margin-right: 4px;
  font-weight: 600;
  flex-shrink: 0;
}
.wx-tag {
  display: inline-block;
  margin-right: 4px;
  padding: 0 3px;
  font-size: 10px;
  color: #1890ff;
  border: 1px solid #91d5ff;
  border-radius: 2px;
  line-height: 14px;
  background: #e6f7ff;
}
.wx-tag.cs {
  color: #fa8c16;
  border-color: #ffd591;
  background: #fff7e6;
}

/* ===== 右侧主区 ===== */
.wx-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
}
.wx-empty {
  margin: auto;
  text-align: center;
  color: #c0c4cc;
}
.wx-empty i {
  font-size: 56px;
  margin-bottom: 12px;
  color: #dcdfe6;
}
.wx-header {
  height: 50px;
  padding: 0 16px 0 8px;
  display: flex;
  align-items: center;
  background: #fff;
  border-bottom: 1px solid #e6ebf5;
}
.wx-header-left {
  display: flex;
  align-items: center;
  min-width: 0;
  flex: 1;
  gap: 2px;
}
.wx-back {
  flex-shrink: 0;
  padding: 0 8px !important;
  font-size: 14px !important;
  color: #1890ff !important;
}
.wx-back:hover {
  color: #40a9ff !important;
}
.wx-header-title {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  overflow: hidden;
}
.wx-header-names {
  min-width: 0;
  overflow: hidden;
}
.wx-header-main {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  line-height: 1.25;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.wx-header-sub {
  margin-top: 2px;
  font-size: 12px;
  font-weight: 400;
  color: #909399;
  line-height: 1.2;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.wx-typing {
  font-style: normal;
  font-size: 12px;
  color: #1890ff;
  font-weight: 400;
  flex-shrink: 0;
}
.wx-header-actions {
  margin-left: auto;
  flex-shrink: 0;
  display: flex;
  align-items: center;
}
.wx-ico-btn {
  padding: 6px 8px !important;
  font-size: 18px !important;
  color: #606266 !important;
}
.wx-ico-btn:hover {
  color: #1890ff !important;
}

/* 会话内查找覆盖层 */
.wx-find-mask {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
}
.wx-find-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
  background: #fff;
  border-bottom: 1px solid #e6ebf5;
}
.wx-find-bar .el-input {
  flex: 1;
}
.wx-find-cancel {
  flex-shrink: 0;
  color: #1890ff;
  font-size: 14px;
  text-decoration: none;
}
.wx-find-cancel:hover {
  color: #40a9ff;
}
.wx-find-body {
  flex: 1;
  overflow: auto;
  background: #fff;
}
.wx-find-empty {
  text-align: center;
  padding: 80px 16px;
  color: #c0c4cc;
  p {
    margin: 0 0 8px;
    font-size: 15px;
    color: #909399;
  }
  span {
    font-size: 12px;
  }
}
.wx-find-item {
  padding: 12px 16px;
  border-bottom: 1px solid #f0f2f5;
  cursor: pointer;
}
.wx-find-item:hover {
  background: #f5f7fa;
}
.wx-find-item-top {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 4px;
  font-size: 12px;
  color: #909399;
  em {
    font-style: normal;
    color: #c0c4cc;
    flex-shrink: 0;
  }
}
.wx-find-item-content {
  font-size: 14px;
  color: #303133;
  line-height: 1.5;
  word-break: break-all;
  ::v-deep .hit {
    color: #1890ff;
    font-style: normal;
  }
}

/* 进入会话后：窄屏隐藏列表，宽屏仍左右同屏，返回可退出当前聊天 */
@media (max-width: 960px) {
  .chat-page.in-chat .wx-side {
    display: none;
  }
  .chat-page.in-chat .wx-main {
    width: 100%;
  }
}

.wx-msg-wrap {
  position: relative;
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}
/* 微信：聊天区右侧「有人@我」入口，点击才定位 */
.wx-at-jump {
  position: absolute;
  top: 12px;
  right: 12px;
  z-index: 5;
  padding: 6px 12px;
  background: #fff;
  border: 1px solid #e6ebf5;
  border-radius: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  color: #576b95;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  user-select: none;
}
.wx-at-jump:hover {
  background: #f5f7fa;
}
.wx-msg-panel {
  flex: 1;
  overflow: auto;
  padding: 16px 18px 8px;
  background: #f5f7fa;
  opacity: 1;
  transition: opacity 0.18s ease;
}
/* 切换会话：先隐形贴底，再淡入，去掉「先顶后跳」的突兀感 */
.wx-msg-panel.is-preparing {
  opacity: 0;
  transition: none;
}
.wx-load-more {
  text-align: center;
  color: #1890ff;
  font-size: 12px;
  cursor: pointer;
  margin-bottom: 12px;
}
.wx-time-chip {
  text-align: center;
  margin: 12px 0;
  font-size: 12px;
  color: #fff;
}
.wx-time-chip::before {
  content: attr(data-x);
}
.wx-time-chip {
  display: flex;
  justify-content: center;
}
.wx-time-chip {
  color: #b2b2b2;
}
.wx-sys {
  text-align: center;
  margin: 10px 0;
  font-size: 12px;
  color: #b2b2b2;
}
.wx-reedit {
  margin-left: 8px;
  color: #1890ff;
  text-decoration: none;
  cursor: pointer;
}
.wx-reedit:hover {
  text-decoration: underline;
  color: #40a9ff;
}
.invite-revoke-tip {
  margin: 0 0 12px;
  color: #606266;
  font-size: 13px;
}
.invite-revoke-list {
  display: flex;
  flex-direction: column;
  margin-top: 10px;
  max-height: 280px;
  overflow: auto;
}
.invite-revoke-list .el-checkbox {
  margin: 6px 0;
}
.wx-msg {
  display: flex;
  gap: 10px;
  margin-bottom: 14px;
  align-items: flex-start;
}
.wx-msg.mine {
  flex-direction: row-reverse;
}
.wx-msg.selecting {
  cursor: pointer;
}
.wx-msg.selected {
  background: rgba(24, 144, 255, 0.06);
  border-radius: 6px;
}
.wx-msg-check {
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  margin-top: 10px;
  cursor: pointer;
}
.wx-msg-check input {
  width: 16px;
  height: 16px;
  cursor: pointer;
}
.wx-msg.mine .wx-msg-check {
  order: 3;
}
.wx-multi-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 16px;
  border-top: 1px solid #e6ebf5;
  background: #fff;
}
.wx-multi-count {
  color: #606266;
  font-size: 13px;
}
.wx-multi-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}
.wx-bubble.merge {
  padding: 0;
  min-width: 220px;
  max-width: 280px;
  overflow: hidden;
  background: #fff;
  border: 1px solid #e6ebf5;
}
.wx-msg.mine .wx-bubble.merge {
  background: #fff;
  border-color: #d9ecff;
}
.wx-merge-msg {
  cursor: pointer;
  text-align: left;
  padding: 10px 12px 0;
}
.wx-merge-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.wx-merge-line {
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.wx-merge-line em {
  font-style: normal;
  color: #909399;
}
.wx-merge-foot {
  margin-top: 8px;
  padding: 6px 0;
  border-top: 1px solid #f0f2f5;
  font-size: 12px;
  color: #909399;
}
.wx-merge-detail {
  max-height: 420px;
  overflow: auto;
}
.wx-merge-detail-item {
  padding: 10px 0;
  border-bottom: 1px solid #f0f2f5;
}
.wx-merge-detail-hd {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 4px;
  font-size: 12px;
  color: #909399;
}
.wx-merge-detail-bd {
  font-size: 14px;
  color: #303133;
  word-break: break-word;
}
.wx-img.sm {
  max-width: 120px;
  max-height: 120px;
}
.wx-msg-main {
  max-width: 62%;
  min-width: 0;
}
.wx-sender {
  font-size: 12px;
  color: #999;
  margin-bottom: 4px;
}
.wx-msg.mine .wx-sender {
  text-align: right;
}
.wx-bubble-wrap {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}
.wx-msg.mine .wx-bubble-wrap {
  align-items: flex-end;
}
.wx-bubble {
  position: relative;
  padding: 9px 12px;
  border-radius: 4px;
  background: #fff;
  color: #303133;
  font-size: 14px;
  line-height: 1.5;
  word-break: break-word;
  border: 1px solid #ebeef5;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.04);
}
.wx-msg.mine .wx-bubble {
  background: #e8f4ff;
  border-color: #91d5ff;
  color: #303133;
}
.wx-bubble.pic {
  padding: 0;
  background: transparent;
  border: none;
  box-shadow: none;
  line-height: 0;
  overflow: hidden;
}
.wx-msg.mine .wx-bubble.pic {
  background: transparent;
  border: none;
}
.wx-bubble.card {
  padding: 0;
  overflow: hidden;
  min-width: 220px;
  max-width: 260px;
  background: #fff;
  border: 1px solid #e6ebf5;
}
.wx-msg.mine .wx-bubble.card {
  background: #fff;
  border-color: #d9ecff;
}
.wx-card-msg {
  cursor: pointer;
  text-align: left;
}
.wx-card-msg-ava {
  float: left;
  width: 42px;
  height: 42px;
  margin: 12px 10px 8px 12px;
  border-radius: 4px;
  object-fit: cover;
  background: #eee;
}
.wx-card-msg-meta {
  padding: 12px 12px 8px 0;
  overflow: hidden;
}
.wx-card-msg-name {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  line-height: 1.3;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.wx-card-msg-sub {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.wx-card-msg-foot {
  clear: both;
  padding: 6px 12px;
  border-top: 1px solid #f0f2f5;
  font-size: 12px;
  color: #909399;
}
.wx-card-pick-sec {
  margin-top: 12px;
}
.wx-card-pick-title {
  margin-bottom: 6px;
  font-size: 12px;
  color: #909399;
}
.wx-card-pick-list {
  max-height: 220px;
  overflow: auto;
  border: 1px solid #ebeef5;
  border-radius: 4px;
}
.wx-card-pick-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  cursor: pointer;
  border-bottom: 1px solid #f5f7fa;
}
.wx-card-pick-item:hover {
  background: #f5f7fa;
}
.wx-card-pick-item img {
  width: 36px;
  height: 36px;
  border-radius: 4px;
  object-fit: cover;
}
.wx-card-pick-item div {
  min-width: 0;
  flex: 1;
}
.wx-card-pick-item div > div {
  color: #303133;
  font-size: 14px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.wx-card-pick-item small {
  color: #909399;
  font-size: 12px;
}
.wx-img {
  display: block;
  max-width: 240px;
  max-height: 240px;
  border-radius: 4px;
  overflow: hidden;
}
.wx-img ::v-deep .el-image__inner {
  display: block;
  max-width: 240px;
  max-height: 240px;
  width: 100%;
  height: auto;
  object-fit: cover;
  vertical-align: top;
}
.wx-file {
  color: #1890ff;
}
.wx-msg-status {
  margin-top: 2px;
  font-size: 11px;
  color: #c0c4cc;
}
.wx-msg-status.read {
  color: #1890ff;
}

.wx-composer {
  position: relative;
  background: #fff;
  border-top: 1px solid #e6ebf5;
  padding: 0 0 10px;
}
.wx-tools {
  height: 36px;
  padding: 0 16px;
  display: flex;
  align-items: center;
  gap: 8px;
  color: #606266;
}
.wx-tool-btn {
  border: none;
  background: transparent;
  width: 28px;
  height: 28px;
  padding: 0;
  cursor: pointer;
  border-radius: 4px;
  color: #606266;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.wx-tool-btn:hover,
.wx-tool-btn.on {
  background: #e8f4ff;
  color: #1890ff;
}
.wx-tool-btn:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}
.wx-tool-btn i {
  font-size: 18px;
}
.wx-file-input {
  display: none;
}
.wx-uploading {
  font-size: 12px;
  color: #999;
}
.wx-file {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #1890ff;
  max-width: 220px;
}
.wx-file span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.wx-tool-emoji {
  font-size: 20px;
  line-height: 1;
}
.wx-tool-info {
  font-size: 16px;
  cursor: help;
}
.wx-composer ::v-deep .el-textarea {
  padding: 0 16px;
}
.wx-composer ::v-deep textarea {
  background: #f5f7fa;
  border: 1px solid #e6ebf5;
  border-radius: 4px;
  box-shadow: none;
  padding: 8px 10px;
  font-size: 14px;
  color: #303133;
}
.wx-composer ::v-deep textarea:focus {
  border-color: #1890ff;
  box-shadow: none;
}
.wx-composer-bar {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 12px;
  padding: 8px 16px 0;
}
.wx-hint {
  font-size: 12px;
  color: #c0c4cc;
}

.wx-ctx {
  position: fixed;
  z-index: 3000;
  margin: 0;
  padding: 4px 0;
  list-style: none;
  background: #fff;
  border: 1px solid #e6ebf5;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  border-radius: 4px;
  min-width: 100px;
}
.wx-ctx li {
  padding: 8px 16px;
  font-size: 13px;
  cursor: pointer;
  color: #606266;
}
.wx-ctx li:hover {
  background: #f5f7fa;
  color: #1890ff;
}
.wx-ctx li.danger {
  color: #fa5151;
}
.wx-ctx li.danger:hover {
  background: #fff1f0;
  color: #fa5151;
}
.wx-quote-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0 16px 6px;
  padding: 6px 8px;
  background: #f5f7fa;
  border-left: 3px solid #1890ff;
  border-radius: 2px;
}
.wx-quote-bar-main {
  flex: 1;
  min-width: 0;
  font-size: 12px;
  color: #909399;
  em {
    display: block;
    font-style: normal;
    color: #1890ff;
    margin-bottom: 2px;
  }
  span {
    display: block;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}
.wx-quote-bar .el-icon-close {
  cursor: pointer;
  color: #999;
}
.wx-quote-ref {
  margin-bottom: 6px;
  padding: 4px 8px;
  background: #f5f7fa;
  border-left: 2px solid #dcdfe6;
  border-radius: 2px;
  font-size: 12px;
  color: #909399;
  cursor: pointer;
  max-width: 240px;
  em {
    display: block;
    font-style: normal;
    color: #1890ff;
  }
  span {
    display: block;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}
.wx-forward-list {
  max-height: 360px;
  overflow: auto;
}
.wx-forward-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 4px;
  cursor: pointer;
  border-bottom: 1px solid #f5f5f5;
}
.wx-forward-item:hover {
  background: #f5f7fa;
}

.wx-user-list {
  max-height: 280px;
  overflow: auto;
  border: 1px solid #eee;
  border-radius: 4px;
}
.wx-user-item {
  display: flex;
  gap: 10px;
  padding: 10px 12px;
  cursor: pointer;
  align-items: center;
}
.wx-user-item:hover,
.wx-user-item.active {
  background: #f5f7fa;
}
.wx-user-name {
  font-size: 14px;
  color: #303133;
}
.wx-user-sub {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}
.search-empty {
  color: #909399;
  font-size: 13px;
  padding: 8px 0 0;
}
.wx-picked {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 8px;
}
.wx-pick-box {
  pointer-events: none;
  margin-right: 0;
}

/* 用户名片 */
.wx-card {
  min-height: 180px;
}
.wx-card-cover {
  display: flex;
  justify-content: center;
  padding: 8px 0 16px;
  background: linear-gradient(180deg, #e6f7ff 0%, #fff 100%);
  margin: -16px -16px 0;
  border-radius: 4px 4px 0 0;
}
.wx-card-avatar {
  width: 72px;
  height: 72px;
  border-radius: 8px;
  object-fit: cover;
  background: #ddd;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}
.wx-card-body {
  padding-top: 8px;
}
.wx-card-name {
  text-align: center;
  font-size: 18px;
  font-weight: 600;
  color: #191919;
  margin-bottom: 14px;
}
.wx-card-name .sex-m {
  color: #1890ff;
  margin-left: 4px;
  font-size: 14px;
}
.wx-card-name .sex-f {
  color: #fa5151;
  margin-left: 4px;
  font-size: 14px;
}
.wx-card-rows {
  border-top: 1px solid #f0f0f0;
}
.wx-card-row {
  display: flex;
  justify-content: space-between;
  padding: 12px 4px;
  border-bottom: 1px solid #f5f5f5;
  font-size: 13px;
}
.wx-card-row span {
  color: #888;
}
.wx-card-row em {
  font-style: normal;
  color: #191919;
  max-width: 220px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.wx-card-actions {
  margin-top: 18px;
}
.wx-card-empty {
  text-align: center;
  color: #999;
  padding: 40px 0;
}
.wx-my-qr {
  text-align: center;
  padding: 8px 0 4px;
}
.wx-my-qr img {
  width: 200px;
  height: 200px;
  display: block;
  margin: 0 auto 12px;
}
.wx-my-qr p {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}
.wx-my-qr small {
  display: block;
  margin-top: 6px;
  color: #909399;
  font-size: 12px;
}

/* 定位消息：微信黄底闪一下 */
.wx-msg.highlight .wx-bubble {
  animation: wx-msg-flash 2.2s ease;
}
@keyframes wx-msg-flash {
  0%, 35% { background: #ffe58f; }
  100% { background: #fff; }
}
.wx-msg.mine.highlight .wx-bubble {
  animation: wx-msg-flash-mine 2.2s ease;
}
@keyframes wx-msg-flash-mine {
  0%, 35% { background: #ffe58f; }
  100% { background: #e8f4ff; }
}
</style>
