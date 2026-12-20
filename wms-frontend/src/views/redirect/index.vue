<template>
  <div></div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

onMounted(() => {
  const { params, query } = route
  const { pathMatch } = params
  const path = Array.isArray(pathMatch) ? '/' + pathMatch.join('/') : '/' + pathMatch

  router.replace({
    path: path,
    query: query
  })
})
</script>
