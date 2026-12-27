import request from '@/utils/request'

// 上传图片，字段名 file；Content-Type 由浏览器自动生成 multipart 边界
export function uploadImage(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/files/upload',
    method: 'post',
    data: formData
  })
}
