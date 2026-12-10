/** Drawn at twice the size it is shown, so it stays sharp on high-density screens. */
export const TRAIN_ICON_PIXEL_RATIO = 2
const SIZE = 28

/**
 * A train seen from the front, as MapLibre wants an image: the body with its
 * windscreen and lights cut out, on two short legs for the rails. Drawn in
 * code so there is no file to load. Null where there is no canvas (jsdom).
 */
export function trainIcon(color: string): ImageData | null {
  const canvas = document.createElement('canvas')
  canvas.width = SIZE
  canvas.height = SIZE
  const ctx = canvas.getContext('2d')
  if (!ctx) return null

  ctx.fillStyle = color
  ctx.strokeStyle = color
  ctx.lineWidth = 2.2
  ctx.lineCap = 'round'
  ctx.beginPath()
  ctx.roundRect(7, 3.5, 14, 17.5, 4.5)
  ctx.fill()
  ctx.beginPath()
  ctx.moveTo(10.5, 21.5)
  ctx.lineTo(8.5, 25)
  ctx.moveTo(17.5, 21.5)
  ctx.lineTo(19.5, 25)
  ctx.stroke()

  ctx.globalCompositeOperation = 'destination-out'
  ctx.beginPath()
  ctx.roundRect(9.5, 6.5, 9, 6, 1.5)
  ctx.fill()
  for (const x of [10.8, 17.2]) {
    ctx.beginPath()
    ctx.arc(x, 16.8, 1.5, 0, 2 * Math.PI)
    ctx.fill()
  }
  return ctx.getImageData(0, 0, SIZE, SIZE)
}
