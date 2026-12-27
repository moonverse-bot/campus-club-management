<template>
  <div class="multi-image-upload">
    <div class="multi-image-upload__list">
      <div v-for="(url, index) in images" :key="url" class="multi-image-upload__item">
        <el-image
          :src="url"
          fit="cover"
          class="multi-image-upload__image"
          :preview-src-list="images"
          :initial-index="index"
          preview-teleported
        />
        <div class="multi-image-upload__remove" @click="removeImage(index)">
          <el-icon><Close /></el-icon>
        </div>
      </div>
      <div
        v-if="images.length < limit"
        class="multi-image-upload__trigger"
        v-loading="uploading"
        @click="chooseFile"
      >
        <el-icon :size="22"><Plus /></el-icon>
        <span>{{ images.length }}/{{ limit }}</span>
      </div>
    </div>
    <input
      ref="inputRef"
      type="file"
      accept=".jpg,.jpeg,.png,.gif"
      multiple
      class="multi-image-upload__input"
      @change="handleChange"
    />
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { uploadImage } from '@/api/file'
import { validateImageFile } from '@/utils/image'

const props = defineProps({
  modelValue: { type: Array, default: () => [] },
  limit: { type: Number, default: 9 }
})
const emit = defineEmits(['update:modelValue'])

const inputRef = ref()
const uploading = ref(false)
const images = computed(() => props.modelValue || [])

const chooseFile = () => {
  if (uploading.value) return
  inputRef.value?.click()
}

const handleChange = async (event) => {
  const files = Array.from(event.target.files || [])
  event.target.value = ''
  if (!files.length) return
  const remaining = props.limit - images.value.length
  if (remaining <= 0) {
    ElMessage.warning(`最多上传${props.limit}张图片`)
    return
  }
  if (files.length > remaining) {
    ElMessage.warning(`最多还能上传${remaining}张图片`)
  }
  const accepted = files.slice(0, remaining).filter(validateImageFile)
  if (!accepted.length) return
  uploading.value = true
  // 每成功一张立即追加并回显，中途失败保留已成功的图片
  const urls = [...images.value]
  let uploaded = 0
  for (const file of accepted) {
    try {
      const res = await uploadImage(file)
      if (res.data?.url) {
        urls.push(res.data.url)
        uploaded += 1
        emit('update:modelValue', [...urls])
      }
    } catch (e) {
      // 错误提示由请求拦截器统一处理，继续上传剩余图片
    }
  }
  uploading.value = false
  if (uploaded > 0) {
    ElMessage.success('图片上传成功')
  }
}

const removeImage = (index) => {
  const urls = [...images.value]
  urls.splice(index, 1)
  emit('update:modelValue', urls)
}
</script>

<style lang="scss" scoped>
.multi-image-upload {
  &__list {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
  }

  &__item {
    position: relative;
    width: 96px;
    height: 96px;
  }

  &__image {
    width: 100%;
    height: 100%;
    border-radius: 8px;
    border: 1px solid #ebeef5;
  }

  &__remove {
    position: absolute;
    top: -6px;
    right: -6px;
    width: 20px;
    height: 20px;
    border-radius: 50%;
    background: rgba(0, 0, 0, 0.6);
    color: #fff;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 12px;
    cursor: pointer;
  }

  &__trigger {
    width: 96px;
    height: 96px;
    border: 1px dashed #dcdfe6;
    border-radius: 8px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 6px;
    color: #909399;
    font-size: 12px;
    cursor: pointer;
    transition: border-color 0.2s;

    &:hover {
      border-color: #409eff;
      color: #409eff;
    }
  }

  &__input {
    display: none;
  }
}
</style>
