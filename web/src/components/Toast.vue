<template>
  <div class="toast" v-if="msg">{{ msg }}</div>
</template>

<script setup>
import { ref, watch } from 'vue'
const props = defineProps({ message: String })
const msg = ref(props.message)
let timer = null
watch(() => props.message, (v) => {
  msg.value = v
  clearTimeout(timer)
  if (v) timer = setTimeout(() => (msg.value = ''), 2600)
})
</script>
