// Question options use several textbook formats:
// "A. text", "A、text", "A．text", "A, text", "A：text", "A) text".
// A marker is only valid at the beginning of the string or after whitespace.
export function formatOptions(str) {
  if (!str) return []

  const markerPattern = /(?:^|\s)([A-D])\s*[.．、,，:：)）]\s*/g
  const expectedLetters = ['A', 'B', 'C', 'D']
  const markers = []
  let nextLetterIndex = 0
  let match

  while (nextLetterIndex < expectedLetters.length
    && (match = markerPattern.exec(str)) !== null) {
    if (match[1] !== expectedLetters[nextLetterIndex]) continue
    const leadingWhitespace = /^\s/.test(match[0]) ? 1 : 0
    markers.push({ start: match.index + leadingWhitespace })
    nextLetterIndex += 1
  }

  if (markers.length === 0) return []
  return markers
    .map((marker, index) => {
      const end = markers[index + 1]?.start ?? str.length
      return str.slice(marker.start, end).trim()
    })
    .filter(Boolean)
}

export function getOptionLetter(opt) {
  return opt.trim().charAt(0).toUpperCase()
}
