import type { ButtonFormFieldConfig } from '../api/menu'

export function buttonFormRules(fields: ButtonFormFieldConfig[]) {
  const rules: Record<string, any> = {}
  fields.forEach(field => {
    if (field.validationRules && typeof field.validationRules === 'object') {
      const fieldRules: any[] = []
      const vRules = field.validationRules as Record<string, any>

      // 必填验证
      if (vRules.required) {
        fieldRules.push({
          required: true,
          message: vRules.requiredMessage || `请输入${field.columnName || field.field}`,
          trigger: 'blur'
        })
      }

      // 字符串长度验证
      if (vRules.maxLength !== undefined) {
        fieldRules.push({
          max: vRules.maxLength,
          message: vRules.maxLengthMessage || `${field.columnName || field.field}长度不能超过${vRules.maxLength}个字符`,
          trigger: 'blur'
        })
      }

      if (vRules.minLength !== undefined) {
        fieldRules.push({
          min: vRules.minLength,
          message: vRules.minLengthMessage || `${field.columnName || field.field}长度不能少于${vRules.minLength}个字符`,
          trigger: 'blur'
        })
      }

      if (vRules.exactLength !== undefined) {
        fieldRules.push({
          len: vRules.exactLength,
          message: vRules.exactLengthMessage || `${field.columnName || field.field}长度必须为${vRules.exactLength}个字符`,
          trigger: 'blur'
        })
      }

      // 数值范围验证
      if (vRules.maxValue !== undefined || vRules.minValue !== undefined) {
        const validator = (_rule: any, value: any, callback: any) => {
          if (value === '' || value === null || value === undefined) {
            callback()
            return
          }
          const numValue = Number(value)
          if (isNaN(numValue)) {
            callback(new Error(vRules.minValueMessage || vRules.maxValueMessage || '请输入有效的数字'))
            return
          }
          if (vRules.minValue !== undefined && numValue < vRules.minValue) {
            callback(new Error(vRules.minValueMessage || `${field.columnName || field.field}不能小于${vRules.minValue}`))
            return
          }
          if (vRules.maxValue !== undefined && numValue > vRules.maxValue) {
            callback(new Error(vRules.maxValueMessage || `${field.columnName || field.field}不能大于${vRules.maxValue}`))
            return
          }
          callback()
        }
        fieldRules.push({ validator, trigger: 'blur' })
      }

      // 正则表达式验证
      if (vRules.pattern) {
        fieldRules.push({
          pattern: new RegExp(vRules.pattern),
          message: vRules.patternMessage || `${field.columnName || field.field}格式不正确`,
          trigger: 'blur'
        })
      }

      if (fieldRules.length > 0) {
        rules[field.field] = fieldRules
      }
    }
  })
  return rules
}
