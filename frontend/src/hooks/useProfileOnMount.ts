import { onMounted } from 'vue'
import { useStore } from 'vuex'

export function useProfileOnMount() {
  const store = useStore()

  onMounted(() => {
    store.dispatch('auth/fetchProfile')
  })
}
