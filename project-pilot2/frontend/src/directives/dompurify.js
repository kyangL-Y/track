import DOMPurify from 'dompurify'

const applySanitizedHtml = (el, rawHtml) => {
  const fragment = DOMPurify.sanitize(rawHtml ?? '', { RETURN_DOM_FRAGMENT: true })
  el.replaceChildren(fragment)
}

export default {
  beforeMount(el, binding) {
    applySanitizedHtml(el, binding.value)
  },
  updated(el, binding) {
    applySanitizedHtml(el, binding.value)
  },
}
