<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-tabs v-model="activeTab">
        <!-- 已加入社团 -->
        <el-tab-pane label="已加入社团" name="joined">
          <el-table v-loading="joinedLoading" :data="joinedClubs" stripe style="width: 100%">
            <el-table-column prop="clubName" label="社团名称" />
            <el-table-column label="职位" width="120">
              <template #default="{ row }">
                <el-tag size="small" :type="getPositionTagType(row.position)">
                  {{ getPositionText(row.position) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="部门" width="160">
              <template #default="{ row }">{{ row.departmentName || '-' }}</template>
            </el-table-column>
            <el-table-column prop="joinDate" label="加入时间" width="140">
              <template #default="{ row }">{{ row.joinDate || '-' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="120">
              <template #default="{ row }">
                <el-button size="small" type="danger" link @click="handleQuit(row)">退出社团</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!joinedLoading && joinedClubs.length === 0" description="暂未加入任何社团" />
        </el-tab-pane>

        <!-- 我的入社申请 -->
        <el-tab-pane label="我的入社申请" name="applications">
          <el-table v-loading="applicationLoading" :data="applications" stripe style="width: 100%">
            <el-table-column prop="clubName" label="申请社团" />
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag size="small" :type="getStatusTagType(row.status)">
                  {{ getStatusText(row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="reason" label="申请理由" show-overflow-tooltip />
            <el-table-column label="审批意见" show-overflow-tooltip>
              <template #default="{ row }">{{ row.reviewRemark || '-' }}</template>
            </el-table-column>
            <el-table-column label="申请时间" width="170">
              <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!applicationLoading && applications.length === 0" description="暂无入社申请" />
          <div class="pagination">
            <el-pagination
              v-model:current-page="applicationPage.current"
              v-model:page-size="applicationPage.size"
              :total="applicationPage.total"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="loadApplications"
              @size-change="handleApplicationSizeChange"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMembersByUserId, quitClub } from '@/api/member'
import { getDepartmentsByClubId } from '@/api/department'
import { getMyJoinApplications } from '@/api/joinApplication'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const activeTab = ref('joined')

const joinedLoading = ref(false)
const joinedClubs = ref([])

const applicationLoading = ref(false)
const applications = ref([])
const applicationPage = ref({ current: 1, size: 10, total: 0 })

const positionOptions = [
  { label: '社长', value: 'president' },
  { label: '副社长', value: 'vice_president' },
  { label: '部长', value: 'minister' },
  { label: '副部长', value: 'vice_minister' },
  { label: '普通成员', value: 'member' }
]
const positionTexts = positionOptions.reduce((acc, item) => ({ ...acc, [item.value]: item.label }), {})
const positionTagTypes = {
  president: 'danger',
  vice_president: 'warning',
  minister: 'success',
  vice_minister: 'info',
  member: 'info'
}
const getPositionText = (position) => positionTexts[position] || '-'
const getPositionTagType = (position) => positionTagTypes[position] || 'info'

const statusTexts = { 0: '待审批', 1: '已通过', 2: '已拒绝' }
const statusTagTypes = { 0: 'warning', 1: 'success', 2: 'danger' }
const getStatusText = (status) => statusTexts[status] || '-'
const getStatusTagType = (status) => statusTagTypes[status] || 'info'

const formatTime = (time) => time?.replace('T', ' ').substring(0, 16) || '-'

const currentUserId = computed(() => userStore.userInfo?.id)

const clubNameMap = computed(() =>
  (userStore.clubs || []).reduce((acc, club) => ({ ...acc, [String(club.clubId)]: club.clubName }), {})
)

const loadJoinedClubs = async () => {
  if (!currentUserId.value) return
  joinedLoading.value = true
  try {
    const res = await getMembersByUserId(currentUserId.value)
    const memberships = res.data || []
    const departmentMaps = {}
    await Promise.all(
      [...new Set(memberships.map(item => String(item.clubId)))].map(async (clubId) => {
        try {
          const deptRes = await getDepartmentsByClubId(clubId)
          departmentMaps[clubId] = (deptRes.data || []).reduce(
            (acc, dept) => ({ ...acc, [String(dept.id)]: dept.deptName }),
            {}
          )
        } catch (e) {
          departmentMaps[clubId] = {}
        }
      })
    )
    joinedClubs.value = memberships.map(item => ({
      ...item,
      clubName: clubNameMap.value[String(item.clubId)] || `社团${item.clubId}`,
      departmentName: item.departmentId
        ? departmentMaps[String(item.clubId)]?.[String(item.departmentId)] || null
        : null
    }))
  } finally {
    joinedLoading.value = false
  }
}

const handleQuit = async (row) => {
  try {
    await ElMessageBox.confirm(`确定退出「${row.clubName}」吗？`, '提示', { type: 'warning' })
  } catch (e) {
    return
  }
  await quitClub(row.clubId, currentUserId.value)
  ElMessage.success('已退出社团')
  await userStore.fetchUserInfo()
  await loadJoinedClubs()
}

const loadApplications = async () => {
  applicationLoading.value = true
  try {
    const res = await getMyJoinApplications({
      current: applicationPage.value.current,
      size: applicationPage.value.size
    })
    applications.value = res.data?.records || []
    applicationPage.value.total = res.data?.total || 0
  } finally {
    applicationLoading.value = false
  }
}

const handleApplicationSizeChange = () => {
  applicationPage.value.current = 1
  loadApplications()
}

onMounted(async () => {
  // 先刷新用户信息，确保审批通过的社团能取到社团名称
  try {
    await userStore.fetchUserInfo()
  } catch (e) { /* 刷新失败时沿用本地缓存信息 */ }
  await Promise.all([loadJoinedClubs(), loadApplications()])
})
</script>

<style lang="scss" scoped>
.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
