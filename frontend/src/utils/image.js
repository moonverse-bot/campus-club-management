import { ElMessage } from 'element-plus'

const ALLOWED_EXTENSIONS = ['jpg', 'jpeg', 'png', 'gif']
const MAX_SIZE = 5 * 1024 * 1024

/**
 * 图片文件前端预校验：扩展名与大小
 * @returns {boolean} 是否通过校验
 */
export function validateImageFile(file) {
  const extension = file.name.includes('.') ? file.name.split('.').pop().toLowerCase() : ''
  if (!ALLOWED_EXTENSIONS.includes(extension)) {
    ElMessage.warning('仅支持 jpg、jpeg、png、gif 格式的图片')
    return false
  }
  if (file.size > MAX_SIZE) {
    ElMessage.warning('图片大小不能超过5MB')
    return false
  }
  return true
}
