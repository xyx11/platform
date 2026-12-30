import { hasPermission } from '@/utils/permission'

export default {
  mounted(el, binding) {
    const value = binding.value
    const permissions = Array.isArray(value) ? value : [value]
    if (!permissions.some(hasPermission)) {
      el.parentNode && el.parentNode.removeChild(el)
    }
  }
}
