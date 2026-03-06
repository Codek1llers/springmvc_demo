<template>
  <el-dialog
    v-model="dialogVisible"
    :title="isEdit ? '编辑题目' : '创建题目'"
    width="800px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
      <!-- 基本信息 -->
      <el-form-item label="课程" prop="courseId">
        <el-select v-model="form.courseId" placeholder="请选择课程" style="width: 100%">
          <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
        </el-select>
      </el-form-item>

      <el-form-item label="题型" prop="type">
        <el-radio-group v-model="form.type" @change="handleTypeChange">
          <el-radio label="SINGLE_CHOICE">单选题</el-radio>
          <el-radio label="MULTIPLE_CHOICE">多选题</el-radio>
          <el-radio label="TRUE_FALSE">判断题</el-radio>
          <el-radio label="FILL_BLANK">填空题</el-radio>
          <el-radio label="SHORT_ANSWER">简答题</el-radio>
        </el-radio-group>
      </el-form-item>

      <el-form-item label="难度" prop="difficulty">
        <el-radio-group v-model="form.difficulty">
          <el-radio label="EASY">简单</el-radio>
          <el-radio label="MEDIUM">中等</el-radio>
          <el-radio label="HARD">困难</el-radio>
        </el-radio-group>
      </el-form-item>

      <!-- 题目内容 -->
      <el-form-item label="题干" prop="content">
        <el-input
          v-model="form.content"
          type="textarea"
          :rows="4"
          placeholder="请输入题目内容"
        />
      </el-form-item>

      <!-- 选项（单选题、多选题） -->
      <el-form-item 
        v-if="showOptions"
        label="选项" 
        prop="options"
      >
        <div class="options-container">
          <div v-for="(option, index) in form.optionsList" :key="index" class="option-item">
            <el-input
              v-model="option.value"
              :placeholder="`选项 ${String.fromCharCode(65 + index)}`"
              style="flex: 1"
            >
              <template #prepend>{{ String.fromCharCode(65 + index) }}</template>
            </el-input>
            <el-button 
              v-if="form.optionsList.length > 2"
              type="danger" 
              icon="Delete" 
              circle 
              @click="removeOption(index)"
            />
          </div>
          <el-button 
            v-if="form.optionsList.length < 10"
            type="primary" 
            icon="Plus" 
            @click="addOption"
            style="margin-top: 10px"
          >
            添加选项
          </el-button>
        </div>
      </el-form-item>

      <!-- 判断题选项 -->
      <el-form-item 
        v-if="form.type === 'TRUE_FALSE'"
        label="选项"
      >
        <div class="true-false-options">
          <el-tag>A. 正确</el-tag>
          <el-tag style="margin-left: 10px">B. 错误</el-tag>
        </div>
      </el-form-item>

      <!-- 答案 -->
      <el-form-item label="答案" prop="answer">
        <!-- 单选题 -->
        <el-radio-group v-if="form.type === 'SINGLE_CHOICE'" v-model="form.answer">
          <el-radio 
            v-for="(option, index) in form.optionsList" 
            :key="index" 
            :label="String.fromCharCode(65 + index)"
          >
            {{ String.fromCharCode(65 + index) }}
          </el-radio>
        </el-radio-group>

        <!-- 多选题 -->
        <el-checkbox-group v-else-if="form.type === 'MULTIPLE_CHOICE'" v-model="form.answerList">
          <el-checkbox 
            v-for="(option, index) in form.optionsList" 
            :key="index" 
            :label="String.fromCharCode(65 + index)"
          >
            {{ String.fromCharCode(65 + index) }}
          </el-checkbox>
        </el-checkbox-group>

        <!-- 判断题 -->
        <el-radio-group v-else-if="form.type === 'TRUE_FALSE'" v-model="form.answer">
          <el-radio label="A">正确</el-radio>
          <el-radio label="B">错误</el-radio>
        </el-radio-group>

        <!-- 填空题、简答题 -->
        <el-input
          v-else
          v-model="form.answer"
          type="textarea"
          :rows="3"
          placeholder="请输入参考答案"
        />
      </el-form-item>

      <!-- 解析 -->
      <el-form-item label="解析">
        <el-input
          v-model="form.explanation"
          type="textarea"
          :rows="3"
          placeholder="请输入答案解析（可选）"
        />
      </el-form-item>

      <!-- 知识点功能暂未实现，后续版本支持 -->
    </el-form>

    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" @click="handleSubmit" :loading="submitting">
        {{ isEdit ? '保存' : '创建' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import api from '@/api'

const props = defineProps({
  modelValue: Boolean,
  questionData: Object
})

const emit = defineEmits(['update:modelValue', 'success'])

const dialogVisible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const formRef = ref(null)
const submitting = ref(false)
const courses = ref([])

const isEdit = computed(() => !!props.questionData?.id)

const form = reactive({
  courseId: null,
  type: 'SINGLE_CHOICE',
  difficulty: 'MEDIUM',
  content: '',
  optionsList: [
    { value: '' },
    { value: '' },
    { value: '' },
    { value: '' }
  ],
  answer: '',
  answerList: [],
  explanation: ''
})

const showOptions = computed(() => {
  return ['SINGLE_CHOICE', 'MULTIPLE_CHOICE'].includes(form.type)
})

// 自定义答案验证器
// 单选题/判断题/填空题/简答题检查 answer 字段
// 多选题检查 answerList 字段
const validateAnswer = (rule, value, callback) => {
  if (form.type === 'MULTIPLE_CHOICE') {
    // 多选题检查 answerList
    if (!form.answerList || form.answerList.length === 0) {
      callback(new Error('请设置答案'))
    } else {
      callback()
    }
  } else {
    // 其他题型检查 answer
    if (!form.answer || form.answer.trim() === '') {
      callback(new Error('请设置答案'))
    } else {
      callback()
    }
  }
}

const rules = {
  courseId: [{ required: true, message: '请选择课程', trigger: 'change' }],
  type: [{ required: true, message: '请选择题型', trigger: 'change' }],
  difficulty: [{ required: true, message: '请选择难度', trigger: 'change' }],
  content: [{ required: true, message: '请输入题干', trigger: 'blur' }],
  answer: [{ validator: validateAnswer, trigger: 'change' }]
}

// 监听题目数据变化
watch(() => props.questionData, (data) => {
  if (data) {
    form.courseId = data.course?.id || null
    form.type = data.type || 'SINGLE_CHOICE'
    form.difficulty = data.difficulty || 'MEDIUM'
    form.content = data.content || ''
    form.answer = data.answer || ''
    form.explanation = data.explanation || ''

    // 解析选项
    if (data.options) {
      try {
        const options = JSON.parse(data.options)
        form.optionsList = Object.entries(options).map(([key, value]) => ({ value }))
      } catch (e) {
        form.optionsList = [{ value: '' }, { value: '' }, { value: '' }, { value: '' }]
      }
    }

    // 解析多选题答案
    if (data.type === 'MULTIPLE_CHOICE' && data.answer) {
      form.answerList = data.answer.split(',')
    }
  }
}, { immediate: true })

// 加载课程列表
const loadCourses = async () => {
  try {
    const response = await api.get('/courses')
    if (response.data.code === 200) {
      courses.value = response.data.data
    }
  } catch (error) {
    console.error('加载课程失败:', error)
  }
}

// 题型改变
const handleTypeChange = () => {
  form.answer = ''
  form.answerList = []
  
  if (form.type === 'TRUE_FALSE') {
    form.optionsList = []
  } else if (['SINGLE_CHOICE', 'MULTIPLE_CHOICE'].includes(form.type)) {
    if (form.optionsList.length === 0) {
      form.optionsList = [{ value: '' }, { value: '' }, { value: '' }, { value: '' }]
    }
  }
}

// 添加选项
const addOption = () => {
  if (form.optionsList.length < 10) {
    form.optionsList.push({ value: '' })
  }
}

// 移除选项
const removeOption = (index) => {
  if (form.optionsList.length > 2) {
    form.optionsList.splice(index, 1)
  }
}

// 提交
const handleSubmit = async () => {
  try {
    await formRef.value.validate()

    submitting.value = true

    // 构建提交数据
    const submitData = {
      course: { id: form.courseId },
      type: form.type,
      difficulty: form.difficulty,
      content: form.content,
      explanation: form.explanation
    }

    // 处理选项
    if (showOptions.value) {
      const options = {}
      form.optionsList.forEach((option, index) => {
        if (option.value.trim()) {
          options[String.fromCharCode(65 + index)] = option.value.trim()
        }
      })
      submitData.options = JSON.stringify(options)
    } else {
      submitData.options = null
    }

    // 处理答案
    if (form.type === 'MULTIPLE_CHOICE') {
      submitData.answer = form.answerList.sort().join(',')
    } else {
      submitData.answer = form.answer
    }

    // 发送请求
    let response
    if (isEdit.value) {
      response = await api.put(`/questions/${props.questionData.id}`, submitData)
    } else {
      response = await api.post('/questions', submitData)
    }

    if (response.data.code === 200) {
      ElMessage.success(isEdit.value ? '编辑成功' : '创建成功')
      emit('success')
      handleClose()
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(isEdit.value ? '编辑失败' : '创建失败')
    }
  } finally {
    submitting.value = false
  }
}

// 关闭对话框
const handleClose = () => {
  formRef.value?.resetFields()
  form.optionsList = [{ value: '' }, { value: '' }, { value: '' }, { value: '' }]
  form.answer = ''
  form.answerList = []
  dialogVisible.value = false
}

// 初始化
watch(dialogVisible, (visible) => {
  if (visible) {
    loadCourses()
  }
})

// 多选题答案变化时触发验证
watch(() => form.answerList, () => {
  if (form.type === 'MULTIPLE_CHOICE') {
    formRef.value?.validateField('answer')
  }
}, { deep: true })
</script>

<style scoped>
.options-container {
  width: 100%;
}

.option-item {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.true-false-options {
  display: flex;
  align-items: center;
}
</style>
