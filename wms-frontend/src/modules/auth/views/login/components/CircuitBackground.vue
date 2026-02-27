<template>
  <div class="circuit-background">
    <!-- 电路网格层 -->
    <div class="circuit-grid"></div>

    <!-- 电路节点层 -->
    <div class="circuit-nodes"></div>

    <!-- 浮动粒子 -->
    <div class="particles-layer">
      <div
        v-for="i in particleCount"
        :key="i"
        class="particle"
        :style="getParticleStyle(i)"
      ></div>
    </div>

    <!-- 能量流线 -->
    <svg class="energy-lines" viewBox="0 0 100 100" preserveAspectRatio="none">
      <path
        d="M0 30 Q 25 20, 50 30 T 100 30"
        class="energy-line"
        stroke="url(#energyLineGradient)"
        fill="none"
      />
      <path
        d="M0 50 Q 25 60, 50 50 T 100 50"
        class="energy-line"
        stroke="url(#energyLineGradient)"
        fill="none"
        style="animation-delay: 1s"
      />
      <path
        d="M0 70 Q 25 65, 50 70 T 100 70"
        class="energy-line"
        stroke="url(#energyLineGradient)"
        fill="none"
        style="animation-delay: 2s"
      />
      <defs>
        <linearGradient id="energyLineGradient" x1="0%" y1="0%" x2="100%" y2="0%">
          <stop offset="0%" stop-color="transparent" />
          <stop offset="50%" stop-color="#00F0FF" />
          <stop offset="100%" stop-color="transparent" />
        </linearGradient>
      </defs>
    </svg>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

interface Props {
  particleCount?: number
}

const props = withDefaults(defineProps<Props>(), {
  particleCount: 20
})

// 生成随机粒子样式
const getParticleStyle = (index: number) => {
  // 使用确定性随机数，确保每次渲染一致
  const seed = index * 12345
  const random = (min: number, max: number) => {
    const x = Math.sin(seed + index) * 10000
    const n = x - Math.floor(x)
    return min + n * (max - min)
  }

  return {
    left: `${random(5, 95)}%`,
    top: `${random(5, 95)}%`,
    width: `${random(2, 6)}px`,
    height: `${random(2, 6)}px`,
    animationDelay: `${random(0, 8)}s`,
    animationDuration: `${random(6, 12)}s`
  }
}
</script>

<style scoped lang="scss">
.circuit-background {
  position: absolute;
  inset: 0;
  overflow: hidden;
  pointer-events: none;
}

// 电路网格
.circuit-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(0, 240, 255, 0.04) 1px, transparent 1px),
    linear-gradient(90deg, rgba(0, 240, 255, 0.04) 1px, transparent 1px);
  background-size: 60px 60px;
}

// 电路节点
.circuit-nodes {
  position: absolute;
  inset: 0;
  background-image: radial-gradient(circle, rgba(0, 240, 255, 0.15) 2px, transparent 2px);
  background-size: 120px 120px;
  background-position: 30px 30px;
}

// 粒子层
.particles-layer {
  position: absolute;
  inset: 0;
}

.particle {
  position: absolute;
  background: radial-gradient(circle, rgba(0, 240, 255, 0.8), transparent);
  border-radius: 50%;
  animation: float 8s ease-in-out infinite;
}

// 能量流线
.energy-lines {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  opacity: 0.4;
}

.energy-line {
  stroke-width: 0.3;
  stroke-dasharray: 10 30;
  animation: energyFlow 4s ease-in-out infinite;
}

@keyframes float {
  0%, 100% {
    transform: translateY(0) translateX(0);
    opacity: 0.2;
  }
  25% {
    transform: translateY(-25px) translateX(15px);
    opacity: 0.6;
  }
  50% {
    transform: translateY(-15px) translateX(-20px);
    opacity: 0.3;
  }
  75% {
    transform: translateY(-35px) translateX(10px);
    opacity: 0.5;
  }
}

@keyframes energyFlow {
  0% {
    stroke-dashoffset: 100;
    opacity: 0;
  }
  30% {
    opacity: 0.6;
  }
  70% {
    opacity: 0.6;
  }
  100% {
    stroke-dashoffset: 0;
    opacity: 0;
  }
}
</style>
