<template>
  <div class="dashboard">
    <div class="welcome-section">
      <el-card shadow="hover">
        <div class="welcome-content">
          <div class="welcome-info">
            <h2>欢迎回来，{{ userStore.nickname || userStore.username }}！</h2>
            <p class="welcome-desc">智能仓储管理系统助您高效管理仓库</p>
            <div class="welcome-stats">
              <div class="stat-item">
                <div class="stat-value">{{ currentDate }}</div>
                <div class="stat-label">当前日期</div>
              </div>
              <div class="stat-item">
                <div class="stat-value">{{ currentTime }}</div>
                <div class="stat-label">当前时间</div>
              </div>
              <div class="stat-item">
                <div class="stat-value">{{ weekday }}</div>
                <div class="stat-label">星期</div>
              </div>
            </div>
          </div>
          <div class="welcome-icon">
            <el-icon :size="120" color="#409EFF"><Box /></el-icon>
          </div>
        </div>
      </el-card>
    </div>

    <el-row :gutter="20" class="stats-row">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background: linear-gradient(135deg, #667eea 0%, #764ba2 100%)">
              <el-icon :size="24" color="#fff"><Box /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.totalInventory }}</div>
              <div class="stat-label">库存总量</div>
              <div class="stat-desc">SKU种类：{{ stats.skuCount }}</div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%)">
              <el-icon :size="24" color="#fff"><Download /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.todayInbound }}</div>
              <div class="stat-label">今日入库</div>
              <div class="stat-desc">订单数：{{ stats.todayInboundOrders }}</div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)">
              <el-icon :size="24" color="#fff"><Upload /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.todayOutbound }}</div>
              <div class="stat-label">今日出库</div>
              <div class="stat-desc">订单数：{{ stats.todayOutboundOrders }}</div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background: linear-gradient(135deg, #fa709a 0%, #fee140 100%)">
              <el-icon :size="24" color="#fff"><Warning /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.lowStockCount }}</div>
              <div class="stat-label">库存预警</div>
              <div class="stat-desc">需要补货</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="chart-row">
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>入库趋势</span>
              <el-tag type="success" size="small">近7天</el-tag>
            </div>
          </template>
          <div class="chart-container">
            <div class="chart-placeholder">
              <el-icon :size="48" color="#909399"><TrendCharts /></el-icon>
              <p>图表组件待集成</p>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>出库趋势</span>
              <el-tag type="warning" size="small">近7天</el-tag>
            </div>
          </template>
          <div class="chart-container">
            <div class="chart-placeholder">
              <el-icon :size="48" color="#909399"><TrendCharts /></el-icon>
              <p>图表组件待集成</p>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="table-row">
      <el-col :span="24">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>最近操作记录</span>
              <el-button type="primary" size="small" link>
                查看全部
                <el-icon class="el-icon--right"><ArrowRight /></el-icon>
              </el-button>
            </div>
          </template>
          <el-table :data="recentOperations" style="width: 100%" stripe>
            <el-table-column prop="time" label="时间" width="180" />
            <el-table-column prop="type" label="操作类型" width="100">
              <template #default="{ row }">
                <el-tag :type="getOperationTagType(row.type)" size="small">
                  {{ row.type }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="product" label="产品" />
            <el-table-column prop="quantity" label="数量" width="100" align="right" />
            <el-table-column prop="operator" label="操作人" width="120" />
            <el-table-column prop="remark" label="备注" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import { useUserStore } from '@/store/modules/user'

defineOptions({
  name: 'Dashboard'
})

const userStore = useUserStore()

const stats = reactive({
  totalInventory: 15678,
  skuCount: 1234,
  todayInbound: 856,
  todayInboundOrders: 45,
  todayOutbound: 623,
  todayOutboundOrders: 38,
  lowStockCount: 23
})

const recentOperations = ref([
  {
    time: '2024-01-20 10:30:00',
    type: '入库',
    product: 'Apple iPhone 15',
    quantity: 100,
    operator: '张三',
    remark: '正常入库'
  },
  {
    time: '2024-01-20 09:45:00',
    type: '出库',
    product: 'Samsung Galaxy S24',
    quantity: 50,
    operator: '李四',
    remark: '订单发货'
  },
  {
    time: '2024-01-20 09:15:00',
    type: '入库',
    product: 'Xiaomi 14',
    quantity: 200,
    operator: '王五',
    remark: '新品入库'
  },
  {
    time: '2024-01-20 08:30:00',
    type: '盘点',
    product: 'Huawei P60',
    quantity: 150,
    operator: '赵六',
    remark: '库存盘点'
  },
  {
    time: '2024-01-19 16:20:00',
    type: '出库',
    product: 'OPPO Find X7',
    quantity: 80,
    operator: '钱七',
    remark: '批量出库'
  }
])

const currentDate = ref('')
const currentTime = ref('')
const weekday = ref('')
let timer: number | null = null

const updateTime = () => {
  const now = new Date()
  const year = now.getFullYear()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  const hours = String(now.getHours()).padStart(2, '0')
  const minutes = String(now.getMinutes()).padStart(2, '0')
  const seconds = String(now.getSeconds()).padStart(2, '0')

  currentDate.value = `${year}-${month}-${day}`
  currentTime.value = `${hours}:${minutes}:${seconds}`

  const weekdays = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']
  weekday.value = weekdays[now.getDay()]
}

const getOperationTagType = (type: string) => {
  switch (type) {
    case '入库':
      return 'success'
    case '出库':
      return 'warning'
    case '盘点':
      return 'info'
    default:
      return ''
  }
}

onMounted(() => {
  updateTime()
  timer = setInterval(updateTime, 1000) as unknown as number
})

onUnmounted(() => {
  if (timer) {
    clearInterval(timer)
  }
})
</script>

<style scoped lang="scss">
.dashboard {
  .welcome-section {
    margin-bottom: 20px;

    .welcome-content {
      display: flex;
      justify-content: space-between;
      align-items: center;

      .welcome-info {
        flex: 1;

        h2 {
          margin: 0 0 8px 0;
          font-size: 24px;
          color: #303133;
        }

        .welcome-desc {
          margin: 0 0 24px 0;
          font-size: 14px;
          color: #909399;
        }

        .welcome-stats {
          display: flex;
          gap: 40px;

          .stat-item {
            .stat-value {
              font-size: 20px;
              font-weight: 600;
              color: #409EFF;
              margin-bottom: 4px;
            }

            .stat-label {
              font-size: 13px;
              color: #909399;
            }
          }
        }
      }

      .welcome-icon {
        flex-shrink: 0;
        margin-left: 40px;
      }
    }
  }

  .stats-row,
  .chart-row,
  .table-row {
    margin-bottom: 20px;
  }

  .stat-card {
    .stat-content {
      display: flex;
      align-items: center;
      gap: 16px;

      .stat-icon {
        width: 56px;
        height: 56px;
        border-radius: 12px;
        display: flex;
        align-items: center;
        justify-content: center;
        flex-shrink: 0;
      }

      .stat-info {
        flex: 1;

        .stat-value {
          font-size: 28px;
          font-weight: 600;
          color: #303133;
          margin-bottom: 4px;
        }

        .stat-label {
          font-size: 14px;
          color: #606266;
          margin-bottom: 4px;
        }

        .stat-desc {
          font-size: 12px;
          color: #909399;
        }
      }
    }
  }

  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .chart-container {
    height: 300px;
    display: flex;
    align-items: center;
    justify-content: center;

    .chart-placeholder {
      text-align: center;
      color: #909399;

      p {
        margin: 12px 0 0 0;
        font-size: 14px;
      }
    }
  }
}
</style>