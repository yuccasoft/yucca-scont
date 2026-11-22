# Event Icon Standard

Event-type icons delivered by the server must use a 24 by 24 SVG coordinate system so Android and web clients can size and tint the same artwork consistently.

```svg
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"
     fill="currentColor" aria-hidden="true">
  <path d="..." />
</svg>
```

Use `docs/ui/event-icon-standard.css` for web rendering. The light icon color is black and the dark icon color is white.

Server contract:

- `viewBox`: exactly `0 0 24 24`.
- Artwork: contained within the full 24 by 24 viewBox, with no extra SVG padding.
- Color: `currentColor` only; no fixed light or dark colors in SVG elements.
- Dimensions: no fixed `width` or `height`; the client controls the rendered size.
- Accessibility: the client supplies the event-type label; decorative SVG uses `aria-hidden="true"`.
- Allowed SVG elements: `svg`, `path`, `circle`, `rect`, `line`, `polyline`, and `polygon`.
- Disallowed content: scripts, event handlers, external references, CSS, images, fonts, filters, and embedded HTML.
- API metadata should provide the SVG identifier or payload alongside the event type code, title, description, enabled state, and sort order.

Android converts this normalized SVG contract to native vector drawables for bundled icons. A future remote-icon loader must sanitize server SVG before rendering and keep the same 24 by 24 contract.
