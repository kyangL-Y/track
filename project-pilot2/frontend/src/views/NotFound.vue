<template>
  <div class="flex h-[100vh] flex-col items-center justify-center gap-6">
    <div class="text-9xl font-bold text-gray-300 dark:text-gray-700">404</div>
    <h1 class="text-2xl font-semibold text-gray-800 dark:text-white">页面不存在</h1>
    <p class="text-gray-600 dark:text-gray-400">抱歉，您访问的页面不存在或已被删除</p>
    <router-link to="/dashboard" class="primary-button mt-4">返回首页</router-link>
  </div>
</template>

<script setup></script>
