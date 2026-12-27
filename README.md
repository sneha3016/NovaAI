# Nova AI Ultimate

A learning starter containing a Java 17/Spring Boot backend, React website, Expo Android starter, image analysis and generation endpoints, Word/PowerPoint export, and a multi-file ZIP download.

## Requirements
- JDK 17
- Maven 3.9+
- Node.js 20+ and npm
- Expo Go / Android Studio (optional)
- OpenAI API key for real AI, image analysis and image generation

## Backend
PowerShell terminal 1:
```powershell
cd backend
$env:OPENAI_API_KEY="YOUR_API_KEY"
mvn spring-boot:run
```
Health check: http://localhost:8080/api/health

Without a key, text chat works in demo mode. Image analysis and generation require a key. API usage may cost extra; ChatGPT subscriptions do not include API credits.

## Website
PowerShell terminal 2:
```powershell
cd frontend
npm install
npm run dev
```
Open http://localhost:5173

## Android
PowerShell terminal 3:
```powershell
cd mobile
npm install
npx expo start
```
Android emulator uses http://10.0.2.2:8080. For a physical phone, set EXPO_PUBLIC_API_BASE_URL to your computer's LAN IP in mobile/.env.

## Demo login
Use any email-shaped address and a password of at least 4 characters. This is a UI demo only, not secure authentication. Do not use a real password.

## Image limits
This starter allows up to 50 images/day per demo user and 20 MB per image. Quota is held in backend memory and resets when the backend restarts. A truly unlimited image size is not practical: servers, storage, networks and AI providers have limits. Production requires persistent quotas, object storage, malware scanning and rate limiting.

## Included features
- AI text chat through OpenAI Responses API
- Multi-image analysis (up to 50/day; 20 MB each)
- AI image generation endpoint
- Word (.docx) and PowerPoint (.pptx) export
- Download both documents in one ZIP
- Demo login screen
- React Native Android chat starter
- Optional PostgreSQL Docker Compose service

## Safety and production notes
Unrestricted whole-laptop access is intentionally not included. A web app cannot safely or silently control an entire computer. A future desktop agent should use narrow folder permissions, visible actions and explicit approval for sensitive operations. Exam tools should help with revision, explanations and mock tests, not autonomously complete real graded exams.

Before public deployment, add Spring Security, password hashing, verified accounts, database-backed sessions, persistent chat history, persistent quotas, secure secret storage, upload validation, rate limiting, monitoring, backups and privacy controls.
