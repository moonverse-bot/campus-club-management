<template>
  <div class="page-container">
    <div class="page-header">
      <h2>社团动态</h2>
      <p>发布和浏览校园社团动态</p>
    </div>

    <div class="card-container">
      <el-card class="publish-card">
        <el-form :model="publishForm" label-width="80px">
          <el-form-item label="发布范围">
            <el-select v-model="publishForm.clubId" style="width: 260px">
              <el-option label="校园动态（全校可见）" :value="CAMPUS_CLUB_VALUE" />
              <el-option
                v-for="club in selectableClubs"
                :key="club.id"
                :value="club.id"
                :label="club.clubName"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="动态内容">
            <el-input
              v-model="publishForm.content"
              type="textarea"
              :rows="3"
              maxlength="500"
              show-word-limit
              placeholder="说点什么吧..."
            />
          </el-form-item>
          <el-form-item label="动态图片">
            <MultiImageUpload v-model="publishForm.images" :limit="9" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="submitting" @click="submit">发布动态</el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <div class="dynamic-list" v-loading="loading">
        <el-card v-for="item in list" :key="item.id" class="dynamic-item" shadow="never">
          <div class="dynamic-meta">
            <span class="club-tag">{{ clubMap[item.clubId] || '校园动态' }}</span>
            <span class="time">{{ formatTime(item.createTime) }}</span>
          </div>
          <div class="dynamic-content">{{ item.content }}</div>
          <div v-if="imagesOf(item).length" class="dynamic-images">
            <el-image
              v-for="(url, index) in imagesOf(item)"
              :key="url"
              :src="url"
              fit="cover"
              class="dynamic-image"
              :preview-src-list="imagesOf(item)"
              :initial-index="index"
              preview-teleported
            />
          </div>
          <div class="dynamic-footer">
            <span class="action"><el-icon><Star /></el-icon> {{ item.likeCount || 0 }}</span>
            <span class="action"><el-icon><ChatDotRound /></el-icon> {{ item.commentCount || 0 }}</span>
            <el-button v-if="isMine(item)" size="small" type="danger" link @click="handleDelete(item)">删除</el-button>
          </div>
        </el-card>
        <el-empty v-if="!loading && list.length === 0" description="还没有动态，快来发布第一条吧" />
      </div>

      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="query.current"
          v-model:page-size="query.size"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="total, prev, pager, next"
          background
          @current-change="loadData"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Star, ChatDotRound } from '@element-plus/icons-vue'
import { getDynamicPage, addDynamic, deleteDynamic } from '@/api/dynamic'
import { getClubPage } from '@/api/club'
import MultiImageUpload from '@/components/MultiImageUpload.vue'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
// 空字符串会被 Element Plus 当作未选择，校园动态使用非空固定值占位
const CAMPUS_CLUB_VALUE = '__campus__'
const list = ref([])
const total = ref(0)
const query = reactive({ current: 1, size: 10 })
const clubOptions = ref([])
const clubMap = ref({})
const publishForm = reactive({ clubId: CAMPUS_CLUB_VALUE, content: '', images: [] })
const loading = ref(false)
const submitting = ref(false)

// 普通用户只能选择自己所属的社团，管理员可选全部社团
const selectableClubs = computed(() => {
  if (userStore.isAdmin) {
    return clubOptions.value
  }
  return userStore.clubs.map(club => ({ id: club.clubId, clubName: club.clubName }))
})

const loadClubs = async () => {
  try {
    const res = await getClubPage({ current: 1, size: 100 })
    const records = res.data?.records || []
    clubOptions.value = records
    const map = {}
    records.forEach(c => { map[c.id] = c.clubName })
    clubMap.value = map
  } catch (e) { /* 忽略 */ }
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getDynamicPage(query)
    list.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

const submit = async () => {
  if (!publishForm.content?.trim()) {
    ElMessage.warning('请输入动态内容')
    return
  }
  submitting.value = true
  try {
    await addDynamic({
      clubId: publishForm.clubId === CAMPUS_CLUB_VALUE ? null : publishForm.clubId,
      content: publishForm.content.trim(),
      images: publishForm.images.join(',')
    })
    ElMessage.success('发布成功')
    publishForm.content = ''
    publishForm.clubId = CAMPUS_CLUB_VALUE
    publishForm.images = []
    query.current = 1
    await loadData()
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定删除该动态吗？', '提示', { type: 'warning' })
    await deleteDynamic(row.id)
    ElMessage.success('已删除')
    loadData()
  } catch (e) { /* 用户取消 */ }
}

const isMine = (row) => userStore.userInfo?.id === row.userId
const imagesOf = (item) => (item.images ? item.images.split(',').filter(Boolean) : [])
const formatTime = (time) => time?.replace('T', ' ').substring(0, 16) || ''

onMounted(async () => {
  await loadClubs()
  loadData()
})
</script>

<style lang="scss" scoped>
.publish-card { margin-bottom: 18px; }
.dynamic-list { display: flex; flex-direction: column; gap: 12px; }
.dynamic-item { border-radius: 8px; }
.dynamic-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  .club-tag {
    color: #409eff;
    font-size: 13px;
    font-weight: 600;
  }
  .time { color: #909399; font-size: 12px; }
}
.dynamic-content {
  font-size: 14px;
  line-height: 1.7;
  color: #303133;
  white-space: pre-wrap;
  word-break: break-word;
}
.dynamic-footer {
  display: flex;
  gap: 20px;
  margin-top: 10px;
  color: #909399;
  font-size: 13px;
  .action { display: flex; align-items: center; gap: 4px; }
  margin-left: auto;
}
.dynamic-images {
  display: grid;
  grid-template-columns: repeat(3, 120px);
  gap: 8px;
  margin-top: 10px;

  .dynamic-image {
    width: 120px;
    height: 120px;
    border-radius: 8px;
    border: 1px solid #ebeef5;
    cursor: pointer;
  }
}
.pagination-wrapper {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
