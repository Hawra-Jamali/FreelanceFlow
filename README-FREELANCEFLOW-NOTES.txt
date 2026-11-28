FreelanceFlowUI - integration preparation

This archive preserves the existing React + Vite frontend and applies the first compatibility fixes for the updated Java API.

Changes in this revision:
- POST parameters are now sent as URL query parameters, matching ApiServer.java's parseQuery implementation.
- The unsupported /steps requests and UI have been removed.
- The existing dashboard now loads and lists projects from GET /api/projects.
- API response parsing now reports invalid server responses and useful HTTP errors.

Run instructions:
1. Keep the Java backend running on port 8081.
2. In this folder, run: npm install
3. Run: npm run dev
4. Open the local Vite URL printed in the terminal.

Note: This is an integration-preparation update, not the finished visual redesign. The approved pastel/Elevate-inspired layout and project planning wizard are the next implementation phase. The frontend build could not be run in this environment because the npm registry package was not available for installation; the Java backend compiled and its /api/projects and /api/models endpoints responded successfully.
