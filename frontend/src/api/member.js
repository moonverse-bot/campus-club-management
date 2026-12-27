import request from '@/utils/request'

// 查询社团在职成员
export function getClubMembers(clubId) {
  return request({
    url: `/members/club/${clubId}`,
    method: 'get'
  })
}

// 查询用户加入的社团
export function getMembersByUserId(userId) {
  return request({
    url: `/members/user/${userId}`,
    method: 'get'
  })
}

// 退出社团
export function quitClub(clubId, userId) {
  return request({
    url: '/members/quit',
    method: 'post',
    params: { clubId, userId }
  })
}

// 按学号查询可添加的用户
export function lookupMember(clubId, username) {
  return request({
    url: `/members/club/${clubId}/lookup`,
    method: 'get',
    params: { username }
  })
}

// 添加社团成员
export function addMember(data) {
  return request({
    url: '/members',
    method: 'post',
    data
  })
}

// 更新社团成员
export function updateMember(data) {
  return request({
    url: '/members',
    method: 'put',
    data
  })
}

// 移除社团成员
export function removeMember(id) {
  return request({
    url: `/members/${id}`,
    method: 'delete'
  })
}
