/** Pretends the page is shown or hidden, as jsdom never changes it. */
export function setVisibility(state: DocumentVisibilityState, notify = true) {
  Object.defineProperty(document, 'visibilityState', {
    value: state,
    configurable: true,
  })
  if (notify) {
    document.dispatchEvent(new Event('visibilitychange'))
  }
}

/** Back to jsdom's own value. */
export function resetVisibility() {
  Reflect.deleteProperty(document, 'visibilityState')
}
