// Cuts a Renfe GTFS down to the trips of one service date and writes it as a zip,
// so the E2E tests can replay realtime feeds recorded that day.
//
//   node scripts/build-gtfs-fixture.mjs <unzipped GTFS dir> <YYYYMMDD> <out.zip>
//
// Lines are copied verbatim (padding included) so the importer sees real data.
import { createReadStream, readFileSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import { createInterface } from 'node:readline'
import { crc32, deflateRawSync } from 'node:zlib'

const [dir, date, out] = process.argv.slice(2)
if (!dir || !/^\d{8}$/.test(date ?? '') || !out) {
  console.error('usage: build-gtfs-fixture.mjs <gtfs dir> <YYYYMMDD> <out.zip>')
  process.exit(1)
}

const field = (line, i) => line.split(',')[i]?.trim() ?? ''
const WEEKDAYS = [
  'sunday',
  'monday',
  'tuesday',
  'wednesday',
  'thursday',
  'friday',
  'saturday',
]
const day = new Date(
  `${date.slice(0, 4)}-${date.slice(4, 6)}-${date.slice(6)}T12:00:00Z`,
)

async function filter(name, keep) {
  const lines = []
  const input = createInterface({ input: createReadStream(join(dir, name)) })
  let header
  for await (const line of input) {
    if (header === undefined) {
      header = line.split(',').map((h) => h.trim().replace(/^\uFEFF/, ''))
      lines.push(line)
    } else if (line.trim() !== '' && keep(line, header)) {
      lines.push(line)
    }
  }
  return lines.join('\n') + '\n'
}

const col = (header, name) => {
  const i = header.indexOf(name)
  if (i < 0) throw new Error(`missing column ${name}`)
  return i
}

const services = new Set()
const calendar = await filter('calendar.txt', (line, h) => {
  const active =
    field(line, col(h, 'start_date')) <= date &&
    field(line, col(h, 'end_date')) >= date &&
    field(line, col(h, WEEKDAYS[day.getUTCDay()])) === '1'
  if (active) services.add(field(line, col(h, 'service_id')))
  return active
})

const trips = new Set()
const shapes = new Set()
const tripsTxt = await filter('trips.txt', (line, h) => {
  const keep = services.has(field(line, col(h, 'service_id')))
  if (keep) {
    trips.add(field(line, col(h, 'trip_id')))
    shapes.add(field(line, col(h, 'shape_id')))
  }
  return keep
})
const stopTimes = await filter('stop_times.txt', (line, h) =>
  trips.has(field(line, col(h, 'trip_id'))),
)
const shapesTxt = await filter('shapes.txt', (line, h) =>
  shapes.has(field(line, col(h, 'shape_id'))),
)

const files = {
  'agency.txt': readFileSync(join(dir, 'agency.txt')),
  'calendar.txt': calendar,
  'routes.txt': readFileSync(join(dir, 'routes.txt')),
  'stops.txt': readFileSync(join(dir, 'stops.txt')),
  'trips.txt': tripsTxt,
  'stop_times.txt': stopTimes,
  'shapes.txt': shapesTxt,
}
writeFileSync(out, zip(files))
console.log(
  `${services.size} services, ${trips.size} trips, ${shapes.size} shapes -> ${out}`,
)

/** Minimal zip writer (deflate, no zip64), enough for a few MB of text. */
function zip(entries) {
  const local = []
  const central = []
  let offset = 0
  // Fixed timestamp, so the same input gives the same bytes: 2000-01-01 00:00.
  const time = 0
  const dosDate = (20 << 9) | (1 << 5) | 1
  for (const [name, content] of Object.entries(entries)) {
    const data = Buffer.from(content)
    const packed = deflateRawSync(data, { level: 9 })
    const nameBytes = Buffer.from(name)
    const header = Buffer.alloc(30)
    header.writeUInt32LE(0x04034b50, 0)
    header.writeUInt16LE(20, 4)
    header.writeUInt16LE(0x0800, 6) // UTF-8 names
    header.writeUInt16LE(8, 8) // deflate
    header.writeUInt16LE(time, 10)
    header.writeUInt16LE(dosDate, 12)
    header.writeUInt32LE(crc32(data), 14)
    header.writeUInt32LE(packed.length, 18)
    header.writeUInt32LE(data.length, 22)
    header.writeUInt16LE(nameBytes.length, 26)
    local.push(header, nameBytes, packed)

    const entry = Buffer.alloc(46)
    entry.writeUInt32LE(0x02014b50, 0)
    entry.writeUInt16LE(20, 4)
    header.copy(entry, 6, 4, 30)
    entry.writeUInt32LE(offset, 42)
    central.push(entry, nameBytes)
    offset += header.length + nameBytes.length + packed.length
  }
  const centralSize = central.reduce((sum, b) => sum + b.length, 0)
  const end = Buffer.alloc(22)
  end.writeUInt32LE(0x06054b50, 0)
  end.writeUInt16LE(central.length / 2, 8)
  end.writeUInt16LE(central.length / 2, 10)
  end.writeUInt32LE(centralSize, 12)
  end.writeUInt32LE(offset, 16)
  return Buffer.concat([...local, ...central, end])
}
