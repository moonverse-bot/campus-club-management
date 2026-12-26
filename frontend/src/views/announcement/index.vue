<template>
  <div class="page-container">
    <div class="page-header">
      <h2>公告管理</h2>
      <p>管理系统公告和社团公告</p>
    </div>

    <div class="card-container">
      <div class="table-toolbar">
        <span>共 {{ total }} 条公告</span>
        <el-button v-if="canPublish" type="primary" @click="handleAdd">
          <el-icon><Plus /></el-icon> 发布公告
        </el-button>
      </div>

      <el-table :data="tableData" stripe style="width: 100%" v-loading="loading">
        <el-table-column label="置顶" width="80">
          <template #default="{ row }">
            <el-tag v-if="row.isTop === 1" type="danger" size="small">置顶</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="公告标题" min-width="200" show-overflow-tooltip />
        <el-table-column label="所属社团" width="150">
          <template #default="{ row }">
            <el-tag v-if="!row.clubId" type="warning" size="small">全校公告</el-tag>
            <span v-else>{{ row.clubName || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="发布人" width="120">
          <template #default="{ row }">{{ row.publisherName || '-' }}</template>
        </el-table-column>
        <el-table-column prop="createTime" label="发布时间" width="180">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column v-if="canManageAny" label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button v-if="canManageRow(row)" size="small" type="primary" link @click="handleEdit(row)">编辑</el-button>
            <el-button v-if="canManageRow(row)" size="small" type="danger" link @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="current"
          v-model:page-size="size"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="loadData"
          @current-change="loadData"
        />
      </div>
    </div>

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="600px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="所属社团">
          <el-select v-if="!isEdit" v-model="form.clubId" style="width: 100%">
            <el-option v-if="userStore.isAdmin" label="全校公告" :value="CAMPUS_VALUE" />
            <el-option
              v-for="club in selectableClubs"
              :key="club.id"
              :value="club.id"
              :label="club.clubName"
            />
          </el-select>
          <span v-else class="readonly-text">{{ form.clubName || '全校公告' }}</span>
        </el-form-item>
        <el-form-item label="公告标题" required>
          <el-input v-model="form.title" placeholder="请输入公告标题" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item label="公告内容" required>
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="6"
            placeholder="请输入公告内容"
            maxlength="5000"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="置顶">
          <el-switch v-model="form.isTop" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAnnouncementPage, addAnnouncement, updateAnnouncement, deleteAnnouncement } from '@/api/announcement'
import { getClubPage } from '@/api/club'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
// 空字符串会被 Element Plus 当作未选择，全校公告使用非空固定值占位
const CAMPUS_VALUE = '__campus__'
const MANAGER_POSITIONS = ['president', 'vice_president', 'minister']

const loading = ref(false)
const submitLoading = ref(false)
const tableData = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const dialogVisible = ref(false)
const isEdit = ref(false)
const allClubs = ref([])

const form = reactive({
  id: null,
  clubId: CAMPUS_VALUE,
  clubName: '',
  title: '',
  content: '',
  isTop: 0
})

const dialogTitle = computed(() => isEdit.value ? '编辑公告' : '发布公告')
const formatTime = (time) => time?.replace('T', ' ').substring(0, 16) || '-'

// 当前用户有管理职位的社团
const managedClubs = computed(() =>
  userStore.clubs.filter(club => MANAGER_POSITIONS.includes(club.position))
)
const canPublish = computed(() => userStore.isAdmin || managedClubs.value.length > 0)
const canManageAny = computed(() => userStore.isAdmin || managedClubs.value.length > 0)

// 发布时可选社团：管理员可选全部，其他用户只能选自己管理的社团
const selectableClubs = computed(() => {
  if (userStore.isAdmin) {
    return allClubs.value
  }
  return managedClubs.value.map(club => ({ id: club.clubId, clubName: club.clubName }))
})

// 全校公告仅系统管理员可管理，社团公告限该社团管理职位
const canManageRow = (row) => {
  if (userStore.isAdmin) {
    return true
  }
  if (!row.clubId) {
    return false
  }
  return userStore.hasClubPosition(row.clubId, MANAGER_POSITIONS)
}

const loadClubs = async () => {
  if (!userStore.isAdmin) {
    return
  }
  try {
    const res = await getClubPage({ current: 1, size: 100 })
    allClubs.value = res.data?.records || []
  } catch (e) { /* 忽略 */ }
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getAnnouncementPage({ current: current.value, size: size.value })
    tableData.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

const handleAdd = () => {
  isEdit.value = false
  Object.assign(form, {
    id: null,
    clubId: userStore.isAdmin ? CAMPUS_VALUE : (managedClubs.value[0]?.clubId ?? CAMPUS_VALUE),
    clubName: '',
    title: '',
    content: '',
    isTop: 0
  })
  dialogVisible.value = true
}

const handleEdit = (row) => {
  isEdit.value = true
  Object.assign(form, {
    id: row.id,
    clubId: row.clubId,
    clubName: row.clubName,
    title: row.title,
    content: row.content,
    isTop: row.isTop ?? 0
  })
  dialogVisible.value = true
}

const handleSubmit = async () => {
  if (!form.title?.trim() || !form.content?.trim()) {
    ElMessage.warning('请填写完整信息')
    return
  }
  submitLoading.value = true
  try {
    if (isEdit.value) {
      // 编辑时只提交标题、内容与置顶，所属社团不可修改
      await updateAnnouncement({
        id: form.id,
        title: form.title.trim(),
        content: form.content.trim(),
        isTop: form.isTop
      })
      ElMessage.success('更新成功')
    } else {
      await addAnnouncement({
        clubId: form.clubId === CAMPUS_VALUE ? null : form.clubId,
        title: form.title.trim(),
        content: form.content.trim(),
        isTop: form.isTop
      })
      ElMessage.success('发布成功')
    }
    dialogVisible.value = false
    await loadData()
  } finally {
    submitLoading.value = false
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除公告「${row.title}」吗？`, '提示', { type: 'warning' })
    await deleteAnnouncement(row.id)
    ElMessage.success('删除成功')
    await loadData()
  } catch (e) { /* 取消 */ }
}

onMounted(async () => {
  await loadClubs()
  await loadData()
})
</script>

<style lang="scss" scoped>
.pagination-wrapper {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.readonly-text {
  color: #606266;
}
</style>
