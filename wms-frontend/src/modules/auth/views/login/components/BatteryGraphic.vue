<template>
  <svg viewBox="0 0 400 300" class="battery-graphic">
    <defs>
      <!-- 电池轮廓渐变 -->
      <linearGradient id="batteryGradient" x1="0%" y1="0%" x2="100%" y2="100%">
        <stop offset="0%" stop-color="#00F0FF" />
        <stop offset="100%" stop-color="#00D9A5" />
      </linearGradient>
      <!-- 闪电渐变 -->
      <linearGradient id="lightningGradient" x1="0%" y1="0%" x2="0%" y2="100%">
        <stop offset="0%" stop-color="#00F0FF" />
        <stop offset="100%" stop-color="#00D9A5" />
      </linearGradient>
      <!-- 能量格渐变 -->
      <linearGradient id="cellGradient" x1="0%" y1="0%" x2="0%" y2="100%">
        <stop offset="0%" stop-color="rgba(0, 240, 255, 0.6)" />
        <stop offset="100%" stop-color="rgba(0, 217, 165, 0.4)" />
      </linearGradient>
    </defs>

    <!-- 电池外轮廓 -->
    <rect
      x="50"
      y="80"
      width="300"
      height="140"
      rx="8"
      fill="none"
      stroke="url(#batteryGradient)"
      stroke-width="2"
      opacity="0.5"
    />

    <!-- 电池正极 -->
    <rect
      x="350"
      y="120"
      width="20"
      height="60"
      rx="4"
      fill="url(#batteryGradient)"
      opacity="0.4"
    />

    <!-- 能量格 - 带填充动画 -->
    <g class="energy-cells">
      <rect
        x="70"
        y="100"
        width="60"
        height="100"
        rx="4"
        class="cell cell-1"
        fill="url(#cellGradient)"
      />
      <rect
        x="145"
        y="100"
        width="60"
        height="100"
        rx="4"
        class="cell cell-2"
        fill="url(#cellGradient)"
      />
      <rect
        x="220"
        y="100"
        width="60"
        height="100"
        rx="4"
        class="cell cell-3"
        fill="url(#cellGradient)"
      />
      <rect
        x="295"
        y="100"
        width="60"
        height="100"
        rx="4"
        class="cell cell-4"
        fill="url(#cellGradient)"
      />
    </g>

    <!-- 闪电图标 -->
    <path
      d="M200 60 L175 145 L215 145 L195 225 L245 115 L205 115 Z"
      fill="url(#lightningGradient)"
      class="lightning-icon"
    />
  </svg>
</template>

<script setup lang="ts">
// 电池图形组件 - 用于登录页面左侧视觉区
</script>

<style scoped lang="scss">
.battery-graphic {
  width: 100%;
  height: 100%;
}

// 能量格填充动画
.cell {
  transform-origin: bottom;
}

.cell-1 {
  animation: cellFill 2.5s ease-in-out 0s infinite;
}

.cell-2 {
  animation: cellFill 2.5s ease-in-out 0.4s infinite;
}

.cell-3 {
  animation: cellFill 2.5s ease-in-out 0.8s infinite;
}

.cell-4 {
  animation: cellFill 2.5s ease-in-out 1.2s infinite;
}

// 闪电脉冲动画
.lightning-icon {
  animation: lightningPulse 2s ease-in-out infinite;
  transform-origin: center;
}

@keyframes cellFill {
  0%, 100% {
    opacity: 0.2;
    transform: scaleY(0.7);
  }
  50% {
    opacity: 0.7;
    transform: scaleY(1);
  }
}

@keyframes lightningPulse {
  0%, 100% {
    filter: drop-shadow(0 0 8px rgba(0, 240, 255, 0.6));
    transform: scale(1);
  }
  50% {
    filter: drop-shadow(0 0 25px rgba(0, 240, 255, 1));
    transform: scale(1.08);
  }
}
</style>
