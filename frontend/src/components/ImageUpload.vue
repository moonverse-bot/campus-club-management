<template>
  <div class="image-upload">
    <div v-if="modelValue" class="image-upload__preview">
      <el-image
        :src="modelValue"
        fit="cover"
        class="image-upload__image"
        :preview-src-list="[modelValue]"
        preview-teleported
      />
      <div class="image-upload__actions">
        <el-button size="small" :loading="uploading" @click="chooseFile">更换</el-button>
        <el-button size="small" type="danger" link @click="removeImage">删除</el-button>
      </div>
    </div>
    <div v-else class="image-upload__trigger" v-loading="uploading" @click="chooseFile">
      <el-icon :size="22"><Plus /></el-icon>
      <span>{{ uploading ? '上传中...' : '选择图片' }}</span>
    </div>
    <input
      ref="inputRef"
      type="file"
      accept=".jpg,.jpeg,.png,.gif"
      class="image-upload__input"
      @change="handleChange"
    />
    <p v-if="tip" class="image-upload__tip">{{ tip }}</p>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { uploadImage } from '@/api/file'
import { validateImageFile } from '@/utils/image'

defineProps({
  modelValue: { type: String, default: '' },
  tip: { type: String, default: '' }
})
const emit = defineEmits(['update:modelValue'])

const inputRef = ref()
const uploading = ref(false)

const chooseFile = () => {
  if (uploading.value) return
  inputRef.value?.click()
}

const handleChange = async (event) => {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file || !validateImageFile(file)) return
  uploading.value = true
  try {
    const res = await uploadImage(file)
    const url = res.data?.url
    if (url) {
      emit('update:modelValue', url)
      ElMessage.success('图片上传成功')
    }
  } catch (e) {
    // 失败提示由请求拦截器统一处理，保持原有图片不变
  } finally {
    uploading.value = false
  }
}

const removeImage = () => emit('update:modelValue', '')
</script>

<style lang="scss" scoped>
.image-upload {
  display: flex;
  flex-direction: column;
  gap: 6px;

  &__preview {
    display: flex;
    align-items: flex-end;
    gap: 12px;
  }

  &__image {
    width: 120px;
    height: 120px;
    border-radius: 8px;
    border: 1px solid #ebeef5;
  }

  &__actions {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 4px;
  }

  &__trigger {
    width: 120px;
    height: 120px;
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

  &__tip {
    margin: 0;
    color: #909399;
    font-size: 12px;
    line-height: 1.4;
  }
}
</style>
