import request from '@/utils/request'

/**
 * 判断按钮是否配置了API
 */
export const hasButtonApi = (btn: any): boolean => {
  return !!(btn.apiUrl && btn.apiUrl.trim())
}

/**
 * 判断按钮是否配置了SQL
 */
export const hasButtonSql = (btn: any): boolean => {
  return !!(btn.sqlText && btn.sqlText.trim() || (btn.url && btn.url.trim() && !btn.url.includes('字段1')))
}

/**
 * 判断按钮是否配置了存储过程
 */
export const hasButtonStoredProcedure = (btn: any): boolean => {
  return !!(btn.procedureName && btn.procedureName.trim())
}

/**
 * 替换API参数中的模板变量
 * 支持格式:
 *   - #{fields} 替换为所有行的字段值数组（多选模式），单行时生成单元素数组
 * @param templateParams 模板参数字符串 (JSON格式)
 * @param data 数据对象 (单行或数组)
 * @returns 替换后的参数对象
 */
const replaceApiTemplateParams = (templateParams: string, data: any): any => {
  if (!templateParams || !templateParams.trim()) {
    return {}
  }

  try {
    // 解析JSON模板
    let templateStr = templateParams

    // 判断是否为数组（多选模式）
    const isArray = Array.isArray(data) && data.length > 0
    const rowData = isArray ? data[0] : data

    // 如果有有效数据，进行占位符替换
    if (rowData && typeof rowData === 'object') {
      // 先处理多选占位符 #{fields} 格式（必须在单行占位符之前处理）
      // 支持：多选时 [1,2,3]，单行时 [1]
      templateStr = templateStr.replace(/\#\{(\w+)s\}/g, (match, field) => {
        let values: any[]
        if (isArray) {
          // 多选：提取所有行的该字段值
          values = data.map((item: any) => item[field]).filter((v: any) => v !== undefined && v !== null)
        } else {
          // 单行：生成单元素数组
          const value = rowData[field]
          values = (value !== undefined && value !== null) ? [value] : []
        }
        if (values.length > 0) {
          // 返回 JSON 数组字符串
          return JSON.stringify(values)
        }
        // 无数据时保持占位符，让后续 JSON.parse 失败从而返回空对象
        return match
      })

      // 再处理单选占位符 #{field} 格式（非 #{fields} 的其他占位符）
      templateStr = templateStr.replace(/\#\{(\w+)\}/g, (match, field) => {
        const value = rowData[field]
        if (value !== undefined && value !== null) {
          return String(value)
        }
        return match
      })
    }

    return JSON.parse(templateStr)
  } catch (error) {
    return {}
  }
}

/**
 * 执行按钮API调用
 * @param btn 按钮配置对象
 * @param data 数据 (单行、多行数组或null)
 * @returns API调用结果
 */
export const executeButtonApi = async (btn: any, data: any | any[] | null, headers?: Record<string, string>) => {
  if (!btn.apiUrl) {
    throw new Error('未配置API地址')
  }

  // 准备请求参数
  let requestParams: any = {}

  // 如果配置了apiParams模板,解析并替换变量
  if (btn.apiParams && btn.apiParams.trim()) {
    requestParams = replaceApiTemplateParams(btn.apiParams, data)
  } else if (data) {
    // 没有配置模板参数时,直接使用数据
    if (Array.isArray(data)) {
      requestParams = { items: data }
    } else {
      requestParams = data
    }
  }

  // 根据请求方式发送请求
  const method = (btn.apiMethod || 'POST').toUpperCase()
  let response: any

  switch (method) {
    case 'GET':
      response = await request.get(btn.apiUrl, { params: requestParams, headers })
      break
    case 'POST':
      response = headers ? await request.post(btn.apiUrl, requestParams, { headers }) : await request.post(btn.apiUrl, requestParams)
      break
    case 'PUT':
      response = await request.put(btn.apiUrl, requestParams, { headers })
      break
    case 'DELETE':
      // DELETE请求的参数通常在URL中或body中
      if (Object.keys(requestParams).length > 0) {
        response = await request.delete(btn.apiUrl, { data: requestParams, headers })
      } else {
        response = await request.delete(btn.apiUrl, { headers })
      }
      break
    default:
      throw new Error(`不支持的请求方式: ${method}`)
  }

  return response
}
