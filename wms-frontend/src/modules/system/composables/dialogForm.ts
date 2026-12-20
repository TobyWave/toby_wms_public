export function dialogFormRules(formColumns: any[]) {
  const rules: Record<string, any> = {}
  formColumns.forEach((col: any) => {
    if (!col.field) return

    const fieldRules: any[] = []
    const validationRules = col.validationRules || {}

    // 必填验证
    if (validationRules.required) {
      fieldRules.push({
        required: true,
        message: validationRules.requiredMessage || `${col.columnName || col.field}不能为空`,
        trigger: 'blur'
      })
    }

    // 字符串长度验证
    if (validationRules.maxLength !== undefined) {
      fieldRules.push({
        max: validationRules.maxLength,
        message: validationRules.maxLengthMessage || `${col.columnName || col.field}长度不能超过${validationRules.maxLength}个字符`,
        trigger: 'blur'
      })
    }

    if (validationRules.minLength !== undefined) {
      fieldRules.push({
        min: validationRules.minLength,
        message: validationRules.minLengthMessage || `${col.columnName || col.field}长度不能少于${validationRules.minLength}个字符`,
        trigger: 'blur'
      })
    }

    if (validationRules.exactLength !== undefined) {
      fieldRules.push({
        len: validationRules.exactLength,
        message: validationRules.exactLengthMessage || `${col.columnName || col.field}长度必须为${validationRules.exactLength}个字符`,
        trigger: 'blur'
      })
    }

    // 数值范围验证
    if (validationRules.maxValue !== undefined || validationRules.minValue !== undefined) {
      const validator = (_rule: any, value: any, callback: any) => {
        if (value === '' || value === null || value === undefined) {
          callback()
          return
        }
        const numValue = Number(value)
        if (isNaN(numValue)) {
          callback(new Error(validationRules.minValueMessage || validationRules.maxValueMessage || '请输入有效的数字'))
          return
        }
        if (validationRules.minValue !== undefined && numValue < validationRules.minValue) {
          callback(new Error(validationRules.minValueMessage || `${col.columnName || col.field}不能小于${validationRules.minValue}`))
          return
        }
        if (validationRules.maxValue !== undefined && numValue > validationRules.maxValue) {
          callback(new Error(validationRules.maxValueMessage || `${col.columnName || col.field}不能大于${validationRules.maxValue}`))
          return
        }
        callback()
      }
      fieldRules.push({ validator, trigger: 'blur' })
    }

    // 正则表达式验证
    if (validationRules.pattern) {
      fieldRules.push({
        pattern: new RegExp(validationRules.pattern),
        message: validationRules.patternMessage || `${col.columnName || col.field}格式不正确`,
        trigger: 'blur'
      })
    }

    if (fieldRules.length > 0) {
      rules[col.field] = fieldRules
    }
  })

  return rules
}

export function dialogEditRow(row: Record<string, any>, formCols: any[], detail = false) {
  const converted: Record<string, any> = {}
  if (!formCols || formCols.length === 0) return row

  formCols.forEach((col: any) => {
    const value = row[col.field]

    // 主键字段：确保作为字符串处理
    if (col.isPrimaryKey === true) {
      converted[col.field] = value != null ? String(value) : value
      return
    }

    // 密码框类型：在编辑模式下清空密码值
    if (col.controlTypeCode === 'ControlType_Password') {
      converted[col.field] = ''
      return
    }

    // 布尔值类型：将 true/false 转换为 1/0
    if (col.controlTypeCode === 'ControlType_Boolean' ) {
      if (value === true || value === 'true') {
        converted[col.field] = 1
      } else if (value === false || value === 'false') {
        converted[col.field] = 0
      } else {
        converted[col.field] = value
      }
    }
    // 下拉框类型：将值转换为字符串，如果是对象则提取 value 字段
    else if ((col.controlTypeCode === 'ControlType_Select' || col.controlTypeCode === 'ControlType_TreeSelect') && col.dataSource) {
      if (value != null) {
        // 如果值是对象（来自数据源的选中项），提取 value 字段
        if (typeof value === 'object' && value !== null && !Array.isArray(value) && 'value' in value) {
          converted[col.field] = String(value.value)
        } else {
          converted[col.field] = String(value)
        }
      } else {
        converted[col.field] = value
      }
    }
    // 多选下拉框 / 树形多选类型：将值转换为数组
    else if ((col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') && col.dataSource) {
      if (value && typeof value === 'string' && value.trim() !== '') {
        converted[col.field] = value.split(',').map((v: string) => v.trim()).filter((v: string) => v !== '')
      } else if (Array.isArray(value)) {
        // 如果已经是数组，确保每个元素都是字符串
        converted[col.field] = value.map((v: any) => {
          if (typeof v === 'object' && v !== null && 'value' in v) {
            return String(v.value)
          }
          return String(v)
        })
      } else {
        converted[col.field] = []
      }
    }
    else {
      converted[col.field] = value
    }
  })


  // 从表只提交自身配置的字段，防止混入主表字段。
  return detail ? converted : { ...row, ...converted }
}
