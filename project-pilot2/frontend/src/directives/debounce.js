let timeoutID = null

export default {
  mounted(el, binding) {
    let handler = function () {
      if (binding.value !== binding.oldValue) {
        clearTimeout(timeoutID)

        timeoutID = setTimeout(function () {
          el.dispatchEvent(new Event('change'))
        }, binding.value || 500)
      }
    }

    el.addEventListener('input', handler)
  },
}
