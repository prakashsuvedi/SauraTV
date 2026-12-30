# sauraTV Web Companion

Companion web streaming platform sharing the **sauraTV** Firebase Authentication & Firestore backend (`project_id: gen-lang-client-0337273714`, named database `ai-studio-android-prismtv-7d1df076-f197-4e4d-b523-66244a3b82ca`).

## Quick Start

1. Register a Web app in your Firebase Console (`gen-lang-client-0337273714`) and copy `.env.example` to `.env` with `VITE_FIREBASE_API_KEY` and `VITE_FIREBASE_APP_ID`.
2. Add your web host domain to Firebase Authentication **Authorized domains**.
3. Set `GEMINI_API_KEY` in `.env` (server-side) if you want generative AI Catalog Finder ranking.
4. Run:
   ```bash
   cd web
   npm install
   npm run build
   npm start
   ```
