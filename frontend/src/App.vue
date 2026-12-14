<!--
@author Nidhishaa
-->
<script setup lang="ts">

import { RouterView } from 'vue-router'
import { onMounted } from 'vue'
import { useStore } from 'vuex'
import { Toaster } from 'vue-sonner'
import { startRefreshTimer } from '@/lib/tokenRefreshManager'
import 'vue-sonner/style.css'

/**
 * @author Nidhishaa
 */

const store = useStore()

onMounted(() => {
  // If user is already logged in (e.g., page refresh), start the refresh timer
  const currentToken = store.state.auth.token
  if (currentToken) {
    console.log('📱 App mounted with existing token, starting refresh timer')
    startRefreshTimer(currentToken)
  }
})
import 'vue-sonner/style.css';
</script>

<template>
  <RouterView />
  <Toaster rich-colors position="top-right" />
</template>
