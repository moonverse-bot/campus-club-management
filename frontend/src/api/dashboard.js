import request from '@/utils/request'

// 获取首页统计数据
export function getDashboardStats() {
  return request({
    url: '/dashboard/stats',
    method: 'get'
  })
}

// 获取首页图表统计
export function getDashboardCharts() {
  return request({
    url: '/dashboard/charts',
    method: 'get'
  })
}
