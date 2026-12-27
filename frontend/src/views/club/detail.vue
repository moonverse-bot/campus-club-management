<template>
  <div class="page-container">
    <div class="page-header">
      <el-button link @click="router.back()">
        <el-icon><ArrowLeft /></el-icon> 返回列表
      </el-button>
    </div>

    <div v-loading="loading">
      <!-- 社团基本信息 -->
      <el-card shadow="hover" class="info-card">
        <div class="info-header">
          <div class="info-logo">
            <el-image
              v-if="club?.logo"
              :src="club.logo"
              fit="cover"
              class="club-logo-image"
              :preview-src-list="[club.logo]"
              preview-teleported
            />
            <el-icon v-else :size="60"><OfficeBuilding /></el-icon>
          </div>
          <div class="info-detail">
            <h2>{{ club?.clubName }}</h2>
            <div class="info-tags">
              <el-tag size="small">{{ club?.category }}</el-tag>
              <el-tag size="small" :type="getClubStatusType(club?.status)">
                {{ getClubStatusText(club?.status) }}
              </el-tag>
              <span class="info-item"><el-icon><User /></el-icon> 成员 {{ club?.memberCount || 0 }} 人</span>
              <span class="info-item"><el-icon><UserFilled /></el-icon> 社长：{{ presidentName }}</span>
              <span class="info-item"><el-icon><User /></el-icon> 指导老师：{{ club?.advisor || '-' }}</span>
            </div>
            <p class="info-desc">{{ club?.description }}</p>
            <div class="join-action">
              <el-button v-if="isMember" type="success" plain disabled>已加入</el-button>
              <el-button v-else-if="club && club.status !== 1" type="info" plain disabled>暂不可申请</el-button>
              <el-button v-else-if="myApplication?.status === 0" type="warning" plain disabled>审批中</el-button>
              <template v-else>
                <el-button type="primary" @click="openApplyDialog">
                  {{ myApplication?.status === 2 ? '重新申请' : '申请加入' }}
                </el-button>
                <span v-if="myApplication?.status === 2" class="apply-remark">
                  上次审批意见：{{ myApplication.reviewRemark || '无' }}
                </span>
              </template>
            </div>
          </div>
        </div>
      </el-card>

      <!-- Tab标签页 -->
      <el-card shadow="hover" class="content-card">
        <el-tabs v-model="activeTab">
          <!-- 成员 -->
          <el-tab-pane label="社团成员" name="members">
            <div class="tab-header">
              <span>在职成员</span>
              <el-button v-if="canManageMembers" type="primary" size="small" @click="handleAddMember">
                <el-icon><Plus /></el-icon> 添加成员
              </el-button>
            </div>
            <el-table :data="members" stripe style="width: 100%">
              <el-table-column label="姓名" width="120">
                <template #default="{ row }">{{ row.realName || row.nickname || row.username }}</template>
              </el-table-column>
              <el-table-column prop="username" label="学号" width="130" />
              <el-table-column prop="college" label="学院" />
              <el-table-column prop="major" label="专业" />
              <el-table-column prop="grade" label="年级" width="100" />
              <el-table-column label="部门" width="130">
                <template #default="{ row }">{{ row.departmentName || '-' }}</template>
              </el-table-column>
              <el-table-column label="职位" width="110">
                <template #default="{ row }">
                  <el-tag size="small" :type="getPositionTagType(row.position)">
                    {{ getPositionText(row.position) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="joinDate" label="加入时间" width="120" />
              <el-table-column prop="remark" label="备注" show-overflow-tooltip />
              <el-table-column v-if="canManageMembers" label="操作" width="140">
                <template #default="{ row }">
                  <el-button size="small" type="primary" link @click="handleEditMember(row)">编辑</el-button>
                  <el-button size="small" type="danger" link @click="handleRemoveMember(row)">移除</el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-empty v-if="members.length === 0" description="暂无成员" />
          </el-tab-pane>

          <!-- 部门 -->
          <el-tab-pane label="部门设置" name="departments">
            <div class="tab-header">
              <span>社团部门架构</span>
              <el-button v-if="canManageDepartments" type="primary" size="small" @click="handleAddDept">
                <el-icon><Plus /></el-icon> 新增部门
              </el-button>
            </div>
            <el-table :data="departments" stripe style="width: 100%">
              <el-table-column prop="deptName" label="部门名称" width="180" />
              <el-table-column prop="description" label="描述" />
              <el-table-column prop="sortOrder" label="排序" width="100" />
              <el-table-column label="操作" width="180">
                <template #default="{ row }">
                  <el-button v-if="canManageDepartments" size="small" type="primary" link @click="handleEditDept(row)">编辑</el-button>
                  <el-button v-if="canManageDepartments" size="small" type="danger" link @click="handleDeleteDept(row)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-empty v-if="departments.length === 0" description="暂无部门" />
          </el-tab-pane>

          <!-- 活动 -->
          <el-tab-pane label="社团活动" name="activities">
            <div class="tab-header">
              <span>社团近期活动</span>
              <el-button v-if="canEditActivities" type="primary" size="small" @click="handleAddActivity">
                <el-icon><Plus /></el-icon> 发布活动
              </el-button>
            </div>
            <el-table :data="activities" stripe style="width: 100%">
              <el-table-column prop="title" label="活动标题" />
              <el-table-column prop="location" label="地点" width="140" />
              <el-table-column prop="startTime" label="开始时间" width="180">
                <template #default="{ row }">{{ formatTime(row.startTime) }}</template>
              </el-table-column>
              <el-table-column prop="status" label="状态" width="100">
                <template #default="{ row }">
                  <el-tag :type="getActivityStatusType(row.status)" size="small">
                    {{ getActivityStatusText(row.status) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="180">
                <template #default="{ row }">
                  <el-button v-if="canEditActivities" size="small" type="primary" link @click="handleEditActivity(row)">编辑</el-button>
                  <el-button v-if="canManageActivities" size="small" type="danger" link @click="handleDeleteActivity(row)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>

          <!-- 入社申请（管理者） -->
          <el-tab-pane v-if="canManageJoinApplications" label="入社申请" name="join-applications">
            <div class="tab-header">
              <span>入社申请</span>
              <el-select
                v-model="joinStatusFilter"
                placeholder="全部"
                clearable
                size="small"
                style="width: 140px"
                @change="handleJoinStatusChange"
              >
                <el-option label="全部" :value="null" />
                <el-option label="待审批" :value="0" />
                <el-option label="已通过" :value="1" />
                <el-option label="已拒绝" :value="2" />
              </el-select>
            </div>
            <el-table v-loading="joinLoading" :data="joinApplications" stripe style="width: 100%">
              <el-table-column label="姓名" width="110">
                <template #default="{ row }">{{ row.realName || row.nickname || row.username }}</template>
              </el-table-column>
              <el-table-column prop="username" label="学号" width="120" />
              <el-table-column prop="college" label="学院" />
              <el-table-column prop="major" label="专业" />
              <el-table-column prop="grade" label="年级" width="90" />
              <el-table-column prop="reason" label="申请理由" show-overflow-tooltip />
              <el-table-column label="申请时间" width="160">
                <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
              </el-table-column>
              <el-table-column label="状态" width="100">
                <template #default="{ row }">
                  <el-tag size="small" :type="getJoinStatusType(row.status)">
                    {{ getJoinStatusText(row.status) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="审批意见" show-overflow-tooltip>
                <template #default="{ row }">{{ row.reviewRemark || '-' }}</template>
              </el-table-column>
              <el-table-column label="操作" width="140">
                <template #default="{ row }">
                  <template v-if="row.status === 0">
                    <el-button size="small" type="success" link @click="handleApproveJoin(row)">通过</el-button>
                    <el-button size="small" type="danger" link @click="handleRejectJoin(row)">拒绝</el-button>
                  </template>
                  <span v-else class="readonly-text">已处理</span>
                </template>
              </el-table-column>
            </el-table>
            <el-empty v-if="!joinLoading && joinApplications.length === 0" description="暂无入社申请" />
            <div class="join-pagination">
              <el-pagination
                v-model:current-page="joinPage.current"
                v-model:page-size="joinPage.size"
                :total="joinPage.total"
                :page-sizes="[10, 20, 50]"
                layout="total, sizes, prev, pager, next"
                @current-change="loadJoinApplications"
                @size-change="handleJoinSizeChange"
              />
            </div>
          </el-tab-pane>
        </el-tabs>
      </el-card>
    </div>

    <!-- 成员编辑弹窗 -->
    <el-dialog v-model="memberDialogVisible" :title="memberForm.id ? '编辑成员' : '添加成员'" width="520px">
      <el-form :model="memberForm" label-width="90px">
        <template v-if="!memberForm.id">
          <el-form-item label="学号">
            <div class="lookup-row">
              <el-input v-model="lookupUsername" placeholder="请输入完整学号" @input="handleLookupInput" @keyup.enter="handleLookup" />
              <el-button :loading="lookupLoading" @click="handleLookup">查找</el-button>
            </div>
          </el-form-item>
          <el-form-item v-if="lookupUser" label="匹配用户">
            <div class="lookup-info">
              {{ lookupUser.realName || lookupUser.username }}（{{ lookupUser.username }}）
              <span>{{ lookupUser.college }} {{ lookupUser.major }} {{ lookupUser.grade }}</span>
            </div>
          </el-form-item>
        </template>
        <el-form-item label="部门">
          <el-select v-model="memberForm.departmentId" placeholder="可不选" clearable style="width: 100%">
            <el-option v-for="dept in departments" :key="dept.id" :label="dept.deptName" :value="dept.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="职位">
          <el-select v-if="userStore.isAdmin" v-model="memberForm.position" style="width: 100%">
            <el-option v-for="item in positionOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <span v-else class="readonly-text">{{ getPositionText(memberForm.position) }}</span>
        </el-form-item>
        <el-form-item label="加入时间">
          <el-date-picker v-model="memberForm.joinDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="memberForm.remark" type="textarea" :rows="2" maxlength="255" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="memberDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="memberSubmitting" @click="handleSubmitMember">确定</el-button>
      </template>
    </el-dialog>

    <!-- 入社申请弹窗 -->
    <el-dialog
      v-model="applyDialogVisible"
      :title="myApplication?.status === 2 ? '重新申请加入' : '申请加入社团'"
      width="480px"
    >
      <el-form label-width="80px">
        <el-form-item label="申请理由">
          <el-input
            v-model="applyForm.reason"
            type="textarea"
            :rows="4"
            maxlength="500"
            show-word-limit
            placeholder="请填写申请理由（选填）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="applyDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="applySubmitting" @click="handleSubmitApply">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getClubById } from '@/api/club'
import { getDepartmentsByClubId, addDepartment, updateDepartment, deleteDepartment } from '@/api/department'
import { getActivityPage, addActivity, updateActivity, deleteActivity } from '@/api/activity'
import { getClubMembers, lookupMember, addMember, updateMember, removeMember } from '@/api/member'
import {
  getMyJoinApplications,
  createJoinApplication,
  getClubJoinApplications,
  reviewJoinApplication
} from '@/api/joinApplication'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const clubId = route.params.id

const canManageDepartments = computed(() =>
  userStore.isAdmin || userStore.hasClubPosition(clubId, ['president', 'vice_president'])
)
const canManageActivities = computed(() =>
  userStore.isAdmin || userStore.hasClubPosition(clubId, ['president', 'vice_president', 'minister'])
)
const canEditActivities = computed(() => !userStore.isSuperAdmin && canManageActivities.value)
const canManageMembers = computed(() =>
  userStore.isAdmin || userStore.hasClubPosition(clubId, ['president', 'vice_president', 'minister'])
)
const canManageJoinApplications = computed(() =>
  userStore.isAdmin || userStore.hasClubPosition(clubId, ['president', 'vice_president', 'minister'])
)
const isMember = computed(() =>
  (userStore.clubs || []).some(item => String(item.clubId) === String(clubId))
)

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

const loading = ref(false)
const club = ref(null)
const departments = ref([])
const activities = ref([])
const members = ref([])
const activeTab = ref('members')

const presidentName = ref('暂未设置')

// 入社申请相关状态
const myApplication = ref(null)
const applyDialogVisible = ref(false)
const applySubmitting = ref(false)
const applyForm = ref({ reason: '' })
const joinApplications = ref([])
const joinLoading = ref(false)
const joinStatusFilter = ref(null)
const joinPage = ref({ current: 1, size: 10, total: 0 })

const memberDialogVisible = ref(false)
const memberSubmitting = ref(false)
const lookupUsername = ref('')
const lookupUser = ref(null)
const lookupLoading = ref(false)
const memberForm = ref(createEmptyMemberForm())

function createEmptyMemberForm() {
  const now = new Date()
  const today = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
  return { id: null, departmentId: null, position: 'member', joinDate: today, remark: '' }
}

const formatTime = (time) => time?.replace('T', ' ').substring(0, 16) || '-'

const getClubStatusType = (status) => ({ 0: 'info', 1: 'success', 2: 'warning' })[status] || 'info'
const getClubStatusText = (status) => ({ 0: '注销', 1: '正常', 2: '待审核' })[status] || '-'
const getActivityStatusType = (status) => ({ 0: 'info', 1: 'success', 2: 'warning', 3: 'danger' })[status] || 'info'
const getActivityStatusText = (status) => ({ 0: '已结束', 1: '进行中', 2: '未开始', 3: '已取消' })[status] || '-'
const getJoinStatusType = (status) => ({ 0: 'warning', 1: 'success', 2: 'danger' })[status] || 'info'
const getJoinStatusText = (status) => ({ 0: '待审批', 1: '已通过', 2: '已拒绝' })[status] || '-'

const loadClubInfo = async () => {
  const res = await getClubById(clubId)
  club.value = res.data
  presidentName.value = res.data?.presidentName || '暂未设置'
}

const loadMembers = async () => {
  const res = await getClubMembers(clubId)
  members.value = res.data || []
}

const loadData = async () => {
  loading.value = true
  try {
    await loadClubInfo()
    // 加载成员、部门和活动
    const [deptRes, actRes] = await Promise.all([
      getDepartmentsByClubId(clubId),
      getActivityPage({ clubId, current: 1, size: 50 }),
      loadMembers()
    ])
    departments.value = deptRes.data || []
    activities.value = actRes.data?.records || []
    await Promise.all([loadMyApplication(), loadJoinApplications()])
  } finally {
    loading.value = false
  }
}

// 当前用户在本社团的入社申请状态
const loadMyApplication = async () => {
  try {
    const res = await getMyJoinApplications({ clubId, current: 1, size: 10 })
    const records = [...(res.data?.records || [])].sort(
      (a, b) => new Date(b.createTime || 0) - new Date(a.createTime || 0)
    )
    // 优先展示待审批记录，其次展示最新一条记录
    myApplication.value = records.find(item => item.status === 0) || records[0] || null
  } catch (e) {
    myApplication.value = null
  }
}

const openApplyDialog = () => {
  applyForm.value = { reason: '' }
  applyDialogVisible.value = true
}

const handleSubmitApply = async () => {
  applySubmitting.value = true
  try {
    await createJoinApplication({
      clubId: Number(clubId),
      reason: applyForm.value.reason || null
    })
    ElMessage.success('申请已提交，请等待审批')
    applyDialogVisible.value = false
    await loadMyApplication()
  } catch (e) { /* 错误提示由请求拦截器处理 */ } finally {
    applySubmitting.value = false
  }
}

// 入社申请管理
const loadJoinApplications = async () => {
  if (!canManageJoinApplications.value) {
    return
  }
  joinLoading.value = true
  try {
    const res = await getClubJoinApplications(clubId, {
      status: joinStatusFilter.value,
      current: joinPage.value.current,
      size: joinPage.value.size
    })
    joinApplications.value = res.data?.records || []
    joinPage.value.total = res.data?.total || 0
  } finally {
    joinLoading.value = false
  }
}

const handleJoinStatusChange = () => {
  joinPage.value.current = 1
  loadJoinApplications()
}

const handleJoinSizeChange = () => {
  joinPage.value.current = 1
  loadJoinApplications()
}

const handleApproveJoin = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定通过「${row.realName || row.nickname || row.username}」的入社申请吗？`,
      '提示',
      { type: 'warning' }
    )
  } catch (e) {
    return
  }
  await reviewJoinApplication(row.id, { status: 1 })
  ElMessage.success('已通过该申请')
  await Promise.all([loadJoinApplications(), loadMembers(), loadClubInfo()])
}

const handleRejectJoin = async (row) => {
  let remark = ''
  try {
    const { value } = await ElMessageBox.prompt('请输入拒绝理由（可留空）', '拒绝申请', {
      inputPlaceholder: '审批意见',
      inputValidator: (value) => !value || value.length <= 500 || '审批意见不能超过500个字符'
    })
    remark = value || ''
  } catch (e) {
    return
  }
  await reviewJoinApplication(row.id, { status: 2, reviewRemark: remark })
  ElMessage.success('已拒绝该申请')
  await loadJoinApplications()
}

// 成员操作
const handleAddMember = () => {
  memberForm.value = createEmptyMemberForm()
  lookupUsername.value = ''
  lookupUser.value = null
  memberDialogVisible.value = true
}

const handleEditMember = (row) => {
  memberForm.value = {
    id: row.id,
    departmentId: row.departmentId || null,
    position: row.position || 'member',
    joinDate: row.joinDate || null,
    remark: row.remark || ''
  }
  lookupUsername.value = ''
  lookupUser.value = null
  memberDialogVisible.value = true
}

const handleLookupInput = () => {
  // 学号变化后旧的查找结果失效，避免误提交其他用户
  lookupUser.value = null
}

const handleLookup = async () => {
  if (!lookupUsername.value.trim()) {
    ElMessage.warning('请输入学号')
    return
  }
  lookupLoading.value = true
  try {
    const res = await lookupMember(clubId, lookupUsername.value.trim())
    lookupUser.value = res.data
  } catch (e) {
    lookupUser.value = null
  } finally {
    lookupLoading.value = false
  }
}

const handleSubmitMember = async () => {
  memberSubmitting.value = true
  try {
    if (memberForm.value.id) {
      const payload = {
        id: memberForm.value.id,
        departmentId: memberForm.value.departmentId ?? null,
        joinDate: memberForm.value.joinDate,
        remark: memberForm.value.remark
      }
      // 仅系统管理员可调整职位
      if (userStore.isAdmin) {
        payload.position = memberForm.value.position
      }
      await updateMember(payload)
      ElMessage.success('更新成功')
    } else {
      if (!lookupUser.value) {
        ElMessage.warning('请先按学号查找成员')
        return
      }
      if (lookupUser.value.username !== lookupUsername.value.trim()) {
        ElMessage.warning('学号已变更，请重新查找')
        lookupUser.value = null
        return
      }
      await addMember({
        clubId: Number(clubId),
        userId: lookupUser.value.id,
        departmentId: memberForm.value.departmentId ?? null,
        position: userStore.isAdmin ? memberForm.value.position : 'member',
        joinDate: memberForm.value.joinDate,
        remark: memberForm.value.remark
      })
      ElMessage.success('添加成功')
    }
    memberDialogVisible.value = false
    await Promise.all([loadMembers(), loadClubInfo()])
  } catch (e) { /* 错误提示由请求拦截器处理 */ } finally {
    memberSubmitting.value = false
  }
}

const handleRemoveMember = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定将「${row.realName || row.nickname || row.username}」移出社团吗？`,
      '提示',
      { type: 'warning' }
    )
    await removeMember(row.id)
    ElMessage.success('已移除')
    await Promise.all([loadMembers(), loadClubInfo()])
  } catch (e) { /* 取消 */ }
}

// 部门操作
const handleAddDept = async () => {
  try {
    const { value } = await ElMessageBox.prompt('请输入部门名称', '新增部门', {
      inputPlaceholder: '如：技术部'
    })
    await addDepartment({ clubId: Number(clubId), deptName: value, sortOrder: 0 })
    ElMessage.success('新增成功')
    loadData()
  } catch (e) { /* 取消或已存在 */ }
}

const handleEditDept = async (row) => {
  try {
    const { value } = await ElMessageBox.prompt('请输入新的部门名称', '编辑部门', {
      inputValue: row.deptName
    })
    await updateDepartment({ ...row, deptName: value })
    ElMessage.success('更新成功')
    loadData()
  } catch (e) { /* 取消 */ }
}

const handleDeleteDept = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除部门「${row.deptName}」吗？`, '提示', { type: 'warning' })
    await deleteDepartment(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) { /* 取消 */ }
}

// 活动操作
const handleAddActivity = () => {
  router.push('/activities')
}
const handleEditActivity = (row) => {
  router.push('/activities')
}
const handleDeleteActivity = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除活动「${row.title}」吗？`, '提示', { type: 'warning' })
    await deleteActivity(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) { /* 取消 */ }
}

onMounted(() => loadData())
</script>

<style lang="scss" scoped>
.info-card {
  margin-bottom: 20px;
  border: none;

  .info-header {
    display: flex;
    gap: 24px;
  }

  .info-logo {
    width: 100px;
    height: 100px;
    border-radius: 16px;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;
    flex-shrink: 0;

    .club-logo-image {
      width: 100px;
      height: 100px;
      border-radius: 16px;
    }
  }

  .info-detail {
    flex: 1;

    h2 {
      margin: 0 0 12px;
      font-size: 22px;
    }

    .info-tags {
      display: flex;
      align-items: center;
      flex-wrap: wrap;
      gap: 16px;
      margin-bottom: 12px;

      .info-item {
        display: flex;
        align-items: center;
        gap: 4px;
        color: #606266;
        font-size: 14px;
      }
    }

    .info-desc {
      color: #606266;
      line-height: 1.6;
    }
  }
}

.content-card {
  border: none;

  .tab-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 16px;
    font-size: 15px;
    font-weight: 600;
  }
}

.lookup-row {
  display: flex;
  gap: 8px;
  width: 100%;
}

.lookup-info {
  display: flex;
  flex-direction: column;
  line-height: 1.5;

  span {
    color: #909399;
    font-size: 12px;
  }
}

.readonly-text {
  color: #606266;
}

.join-action {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 16px;

  .apply-remark {
    color: #909399;
    font-size: 13px;
  }
}

.join-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
