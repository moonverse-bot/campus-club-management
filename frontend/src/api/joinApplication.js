import request from '@/utils/request'

// 提交入社申请
export function createJoinApplication(data) {
  return request({
    url: '/join-applications',
    method: 'post',
    data
  })
}

// 我的入社申请
export function getMyJoinApplications(params) {
  return request({
    url: '/join-applications/my',
    method: 'get',
    params
  })
}

// 指定社团的入社申请
export function getClubJoinApplications(clubId, params) {
  return request({
    url: `/join-applications/club/${clubId}`,
    method: 'get',
    params
  })
}

// 审批入社申请
export function reviewJoinApplication(id, data) {
  return request({
    url: `/join-applications/${id}/review`,
    method: 'put',
    data
  })
}
