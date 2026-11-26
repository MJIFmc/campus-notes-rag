<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const router = useRouter()

async function handleLogout() {
  auth.logout()
  await router.push({ name: 'login' })
}
</script>

<template>
  <div class="home-page">
    <el-card class="home-card">
      <template #header>
        <div class="home-header">
          <h1 class="home-title">校园笔记</h1>
          <el-button type="danger" plain @click="handleLogout">退出登录</el-button>
        </div>
      </template>
      <p class="home-welcome">
        欢迎，<strong>{{ auth.user?.username }}</strong>
      </p>
      <p class="home-role">
        角色：<el-tag size="small">{{ auth.user?.role }}</el-tag>
      </p>
    </el-card>
  </div>
</template>

<style scoped>
.home-page {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  background: #f5f7fa;
}

.home-card {
  width: 420px;
  max-width: 92vw;
}

.home-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.home-title {
  margin: 0;
  font-size: 20px;
}

.home-welcome {
  margin: 0 0 8px;
}

.home-role {
  margin: 0;
}
</style>
