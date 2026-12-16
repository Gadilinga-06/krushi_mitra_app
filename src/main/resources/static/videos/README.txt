Krushi Mitra Login Background Video Directory
=============================================

Place a licensed, locally hosted agricultural landscape MP4 video loop at:
  src/main/resources/static/videos/farm-background.mp4

Recommended specs:
- Codec: H.264 (MP4), 720p or 1080p, 15-25s seamless loop, muted (no audio track)
- Target size: <= 8-12 MB for fast loading on rural connections

Fallback behavior:
- When farm-background.mp4 is not present, fails to load, or the visitor enables
  `prefers-reduced-motion: reduce`, `/auth/login` automatically falls back to
  `/images/login-farm-sunrise.jpg`.
