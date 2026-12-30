<template>
  <div class="data-permission-container">
    <el-card class="breadcrumb-card">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item>系统管理</el-breadcrumb-item>
        <el-breadcrumb-item>数据权限规则</el-breadcrumb-item>
      </el-breadcrumb>
    </el-card>

    <el-card class="content-card">
      <router-view />
    </el-card>
  </div>
</template>

<script setup>
// 数据权限规则主页面
</script>

<style scoped>
.data-permission-container {
  padding: 20px;
}

.breadcrumb-card {
  margin-bottom: 20px;
}

.content-card {
  min-height: 600px;
}
</style>