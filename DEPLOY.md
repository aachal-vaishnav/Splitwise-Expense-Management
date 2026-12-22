# Run and deploy

## Run on your computer (Java 17+, Maven, Node 22)
1. In the project folder: `mvn spring-boot:run`
2. In a second terminal: `cd frontend && npm install && npm run dev`
3. Open http://localhost:5173

## Deploy on Render
1. Push this folder to GitHub (Dockerfile must be at the repository root).
2. On render.com: New > Web Service > pick the repository.
3. Language: Docker. Instance type: Free. Deploy.
4. Put the live link in your GitHub README and LinkedIn.

## How a click travels
React button -> fetch('/api/...') -> ApiController -> Splitwise service -> Group -> JSON back -> React redraws

## Known limits
Data is kept in memory, so it is lost on every restart. There is no login: every visitor sees the same groups.
